package com.missa.foot360.data

import android.content.Context
import com.missa.foot360.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** Accès aux données : API du moteur, avec repli sur des données de démonstration hors ligne. */
class Depot(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    private val prefs = context.getSharedPreferences("missa", Context.MODE_PRIVATE)

    var urlApi: String
        get() = prefs.getString("url_api", BuildConfig.API_PAR_DEFAUT) ?: BuildConfig.API_PAR_DEFAUT
        set(v) = prefs.edit().putString("url_api", v.trim().trimEnd('/')).apply()

    /** Mode « analyse libre » : plusieurs sélections par match (non jouable chez un bookmaker). */
    var plusieursParMatch: Boolean
        get() = prefs.getBoolean("plusieurs_par_match", false)
        set(v) = prefs.edit().putBoolean("plusieurs_par_match", v).apply()

    /** Devise affichée (FCFA par défaut) et mise proposée à l'ouverture du ticket. */
    var devise: String
        get() = prefs.getString("devise", "FCFA") ?: "FCFA"
        set(v) = prefs.edit().putString("devise", v).apply()

    var miseParDefaut: Double?
        get() = prefs.getFloat("mise_defaut", 0f).toDouble().takeIf { it > 0 }
        set(v) = prefs.edit().putFloat("mise_defaut", (v ?: 0.0).toFloat()).apply()

    var majeurConfirme: Boolean
        get() = prefs.getBoolean("majeur", false)
        set(v) = prefs.edit().putBoolean("majeur", v).apply()

    /** Date de première ouverture de l'application (« Membre depuis … »), enregistrée une fois. */
    val membreDepuis: String
        get() = prefs.getString("membre_depuis", null) ?: java.time.LocalDate.now().toString()
            .also { prefs.edit().putString("membre_depuis", it).apply() }

    /** Historique des tickets, stocké sur le téléphone. */
    var tickets: List<TicketSauve>
        get() = runCatching { json.decodeFromString<List<TicketSauve>>(prefs.getString("tickets", "[]") ?: "[]") }
            .getOrDefault(emptyList())
        set(v) = prefs.edit().putString("tickets", json.encodeToString(kotlinx.serialization.builtins.ListSerializer(TicketSauve.serializer()), v.take(100))).apply()

    /** Scores finaux déjà reçus pour les matchs des tickets enregistrés : un ticket reste vérifié
     *  même quand son match sort de la liste publiée (la publication ne garde que les ~300 derniers). */
    var resultatsConnus: Map<String, List<Int>>
        get() = runCatching { json.decodeFromString<Map<String, List<Int>>>(prefs.getString("resultats_connus", "{}") ?: "{}") }
            .getOrDefault(emptyMap())
        set(v) = prefs.edit().putString("resultats_connus", json.encodeToString(v)).apply()

    /** Ajoute les scores publiés à ceux déjà connus (seuls ceux utiles aux tickets sont gardés). */
    fun fusionnerResultats(publies: Map<String, List<Int>>): Map<String, List<Int>> {
        val utiles = tickets.flatMap { t -> t.jambes.map { it.matchId } }.toSet()
        val garde = (resultatsConnus + publies.filterKeys { it in utiles }).filterKeys { it in utiles }
        resultatsConnus = garde
        return publies + garde
    }

    var notifDemandee: Boolean
        get() = prefs.getBoolean("notif_demandee", false)
        set(v) = prefs.edit().putBoolean("notif_demandee", v).apply()

    /** Tickets dont le résultat (gagné / perdu) a déjà été signalé à l'utilisateur. */
    var ticketsSignales: Set<Long>
        get() = prefs.getStringSet("tickets_signales", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
        set(v) = prefs.edit().putStringSet("tickets_signales", v.map { it.toString() }.toSet()).apply()

    data class Chargement(val pronostics: Pronostics, val horsLigne: Boolean, val erreur: String?)

    /** Mode « fichier » : l'adresse pointe vers un pronostics.json publié (GitHub Actions). */
    private val modeFichier get() = urlApi.endsWith(".json")

    private fun get(chemin: String): String {
        val url = if (modeFichier) urlApi.substringBeforeLast('/') + "/" + chemin else urlApi + chemin
        val req = Request.Builder().url(url).header("Cache-Control", "no-cache").build()
        client.newCall(req).execute().use { r ->
            if (!r.isSuccessful) error("HTTP ${r.code}")
            return r.body?.string() ?: error("Réponse vide")
        }
    }

    suspend fun pronostics(): Chargement = withContext(Dispatchers.IO) {
        try {
            Chargement(json.decodeFromString<Pronostics>(get(if (modeFichier) "pronostics.json" else "/matchs?avec_matrice=true")), false, null)
        } catch (e: Exception) {
            val demo = context.assets.open("demo.json").bufferedReader().use { it.readText() }
            Chargement(json.decodeFromString<Pronostics>(demo), true, e.message)
        }
    }

    suspend fun pronostiqueurs(): List<NotePronostiqueur> = withContext(Dispatchers.IO) {
        try {
            json.decodeFromString<List<NotePronostiqueur>>(get(if (modeFichier) "pronostiqueurs.json" else "/pronostiqueurs"))
        } catch (e: Exception) {
            emptyList()
        }
    }
}
