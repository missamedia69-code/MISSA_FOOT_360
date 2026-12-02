package com.missa.foot360.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.missa.foot360.data.Depot
import com.missa.foot360.data.Match
import com.missa.foot360.data.NotePronostiqueur
import com.missa.foot360.data.Pronostics
import com.missa.foot360.data.TrancheFiabilite
import com.missa.foot360.moteur.JambeCombine
import com.missa.foot360.moteur.Jumeau
import com.missa.foot360.moteur.Modulation
import com.missa.foot360.moteur.ParamsJumeau
import com.missa.foot360.moteur.RegleTicket
import com.missa.foot360.moteur.ResultatCombine
import com.missa.foot360.moteur.calculerCombine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EtatApp(
    val chargement: Boolean = true,
    val pronostics: Pronostics = Pronostics(),
    val horsLigne: Boolean = false,
    val erreur: String? = null,
    val experts: List<NotePronostiqueur> = emptyList(),
    val combi: List<JambeCombine> = emptyList(),
    val resultat: ResultatCombine? = null,
    val modulations: Map<String, Modulation> = emptyMap(),
    val bonus: Double = 0.0,
    val unParMatch: Boolean = true,
    val mise: Double? = null,
    val actualisation: Boolean = false,
    val tickets: List<com.missa.foot360.data.TicketSauve> = emptyList(),
    val message: String? = null,
) {
    val matchs: Map<String, Match> by lazy {
        pronostics.championnats.flatMap { it.matchs }.associateBy { it.id }
    }
}

/** Niveau de risque d'une probabilité (sélection ou ticket). */
fun risque(p: Double): Pair<String, androidx.compose.ui.graphics.Color> = when {
    p >= 0.75 -> "Faible" to Succes
    p >= 0.55 -> "Modéré" to Or
    p >= 0.35 -> "Élevé" to Orange
    else -> "Très élevé" to Rouge
}

/** Statut d'un ticket enregistré d'après les scores finaux publiés. */
enum class Statut(val libelle: String) { GAGNE("Gagné"), PERDU("Perdu"), ATTENTE("En attente"), INVERIFIABLE("Non vérifiable") }

/**
 * score = [buts dom, buts ext] puis, si la publication les fournit, [mi-temps dom, mi-temps ext,
 * corners dom, corners ext, jaunes dom, jaunes ext] (-1 = inconnu).
 */
fun statutSelection(code: String, score: List<Int>?): Statut {
    if (score == null || score.size < 2) return Statut.ATTENTE
    fun paire(k: Int) = if (score.size > k + 1 && score[k] >= 0 && score[k + 1] >= 0) score[k] to score[k + 1] else null
    val (i, j) = score[0] to score[1]
    val mt = paire(2)
    val corners = paire(4)
    val jaunes = paire(6)
    val besoinMt = listOf("@MT", "MTFT", "MT_PLUS", "_2MT", "_1MT")
    val ok = code.split("&").all { d ->
        d.split("|").any { brut ->
            val t = brut.trim()
            when (Jumeau.composante(t)) {
                "corners" -> Jumeau.termeComptage(t, (corners ?: return Statut.INVERIFIABLE).first, corners.second)
                "cartons" -> Jumeau.termeComptage(t, (jaunes ?: return Statut.INVERIFIABLE).first, jaunes.second)
                else -> if (besoinMt.any { it in t }) {
                    val (a, b) = mt ?: return Statut.INVERIFIABLE
                    Jumeau.termeButs(t, a, b, i, j)
                } else Jumeau.termeButs(t, 0, 0, i, j)
            }
        }
    }
    return if (ok) Statut.GAGNE else Statut.PERDU
}

fun statutTicket(t: com.missa.foot360.data.TicketSauve, resultats: Map<String, List<Int>>): Statut {
    val s = t.jambes.map { statutSelection(it.code, resultats[it.matchId]) }
    return when {
        Statut.PERDU in s -> Statut.PERDU
        Statut.ATTENTE in s -> Statut.ATTENTE
        Statut.INVERIFIABLE in s -> Statut.INVERIFIABLE
        else -> Statut.GAGNE
    }
}

/** « 2026-11-22T10:36:21 » -> « 22/11 à 10:36 UTC ». */
fun dateGeneration(iso: String): String =
    if (iso.length < 16) iso else "${iso.substring(8, 10)}/${iso.substring(5, 7)} à ${iso.substring(11, 16)} UTC"

/** Famille de fiabilité d'un code (même règle que scripts/valider_jumeau.py). */
fun familleFiabilite(code: String): String = when {
    code.startsWith("CORNERS_") -> "corners"
    code.startsWith("CARTONS_") -> "cartons"
    "&" in code -> "combines_officiels"
    listOf("@MT", "MTFT", "MT_PLUS", "_2MT", "_1MT").any { it in code } -> "mi_temps"
    code.startsWith("CS") -> "score_exact"
    else -> "buts_match"
}

/** Taux de réussite réellement observé pour cette famille à ce niveau de probabilité. */
fun tauxHistorique(fiab: Map<String, List<TrancheFiabilite>>, famille: String, p: Double): TrancheFiabilite? =
    fiab[famille]?.firstOrNull { p >= it.de && p < it.a }

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val depot = Depot(app)
    private val _etat = MutableStateFlow(EtatApp())
    val etat: StateFlow<EtatApp> = _etat.asStateFlow()
    private val cacheJumeaux = java.util.concurrent.ConcurrentHashMap<Pair<String, Modulation>, Jumeau>()

    init {
        devise = depot.devise
        _etat.update { it.copy(unParMatch = !depot.plusieursParMatch, tickets = depot.tickets, mise = depot.miseParDefaut) }
        charger()
    }

    fun messageVu() = _etat.update { it.copy(message = null) }

    /** Mode ticket (une sélection par match, comme chez le bookmaker) ou analyse libre. */
    fun changerMode(unParMatch: Boolean) {
        depot.plusieursParMatch = !unParMatch
        _etat.update { e ->
            val t = if (unParMatch) RegleTicket.normaliser(e.combi) else e.combi
            e.copy(unParMatch = unParMatch, combi = t,
                message = if (unParMatch && t.size < e.combi.size) "Ticket corrigé : une seule sélection gardée par match." else null)
        }
        recalculer()
    }

    fun charger() = viewModelScope.launch {
        _etat.update { it.copy(chargement = true) }
        val r = depot.pronostics()
        val experts = depot.pronostiqueurs()
        cacheJumeaux.clear()
        val (p, annonce) = verifierTickets(r)
        _etat.update {
            it.copy(chargement = false, pronostics = p, horsLigne = r.horsLigne,
                erreur = r.erreur, experts = experts, message = annonce ?: it.message)
        }
        recalculer()
    }

    /** Bouton « Actualiser » : télécharge la dernière publication sans vider l'écran ni le ticket.
     *  Les sélections de matchs qui ne sont plus publiés (déjà joués) sont retirées du ticket. */
    fun actualiser() {
        if (_etat.value.actualisation) return
        viewModelScope.launch {
            _etat.update { it.copy(actualisation = true) }
            val r = depot.pronostics()
            val experts = depot.pronostiqueurs()
            cacheJumeaux.clear()
            val (p, annonce) = verifierTickets(r)
            _etat.update { e ->
                val ids = r.pronostics.championnats.flatMap { c -> c.matchs.map { it.id } }.toSet()
                val gardees = e.combi.filter { it.matchId in ids }
                val retirees = e.combi.size - gardees.size
                e.copy(actualisation = false, pronostics = p, horsLigne = r.horsLigne, erreur = r.erreur,
                    experts = experts, combi = gardees,
                    message = when {
                        annonce != null -> annonce
                        r.horsLigne -> "Pas de connexion : données de démonstration affichées."
                        retirees > 0 -> "Pronostics à jour. $retirees sélection(s) retirée(s) : match(s) déjà commencé(s)."
                        else -> "Pronostics à jour (calculés le ${dateGeneration(r.pronostics.genere_le)})."
                    })
            }
            recalculer()
        }
    }

    /** Ajoute aux scores publiés ceux déjà connus du téléphone et annonce les tickets nouvellement réglés. */
    private fun verifierTickets(r: Depot.Chargement): Pair<Pronostics, String?> {
        if (r.horsLigne) return r.pronostics.copy(resultats = depot.resultatsConnus) to null
        val res = depot.fusionnerResultats(r.pronostics.resultats)
        return r.pronostics.copy(resultats = res) to
            com.missa.foot360.data.Verification.resume(com.missa.foot360.data.Verification.nouveauxRegles(depot, res))
    }

    /** Jumeau du match (avec la modulation choisie par l'utilisateur). */
    fun jumeau(matchId: String): Jumeau? {
        val e = _etat.value
        val m = e.matchs[matchId] ?: return null
        val j = m.jumeau ?: return null
        val mod = e.modulations[matchId] ?: Modulation()
        return cacheJumeaux.getOrPut(matchId to mod) {
            Jumeau(ParamsJumeau(j.matrice, j.part_1mt, j.corners, j.cartons), mod)
        }
    }

    fun proba(matchId: String, code: String): Double? = runCatching { jumeau(matchId)?.proba(code) }.getOrNull()

    /** Calcul en cours après un changement de modulation (indicateur discret à l'écran). */
    val recalculEnCours = MutableStateFlow(false)
    private var tacheModulation: kotlinx.coroutines.Job? = null

    /** Le jumeau modulé est construit hors du fil d'affichage : l'écran reste fluide. */
    fun moduler(matchId: String, mod: Modulation) {
        tacheModulation?.cancel()
        tacheModulation = viewModelScope.launch {
            recalculEnCours.value = true
            val j = _etat.value.matchs[matchId]?.jumeau
            val codes = _etat.value.pronostics.catalogue.flatMap { g -> g.options.map { it.code } }
            if (j != null) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                val jm = cacheJumeaux.getOrPut(matchId to mod) {
                    Jumeau(ParamsJumeau(j.matrice, j.part_1mt, j.corners, j.cartons), mod)
                }
                codes.forEach { runCatching { jm.proba(it) } }   // calcule d'avance les tables internes
            }
            _etat.update { it.copy(modulations = it.modulations + (matchId to mod)) }
            recalculer()
            recalculEnCours.value = false
        }
    }

    fun estSelectionne(matchId: String, code: String) =
        _etat.value.combi.any { it.matchId == matchId && it.code == code }

    /** Ajoute ou retire une sélection en respectant les règles du ticket ; recalcul immédiat. */
    /** Meilleure cote du marché connue pour ce code (1X2 et plus/moins 2,5), sinon null. */
    private fun coteMarche(match: Match, code: String): Double? {
        val ancien = when {
            code.startsWith("1X2:") && "@" !in code -> code.removePrefix("1X2:")
            code == "OU:2.5:plus" -> "plus_2.5"
            code == "OU:2.5:moins" -> "moins_2.5"
            else -> return null
        }
        return match.marches[ancien]?.meilleure_cote
    }

    /** Libellé complet d'un code (« Titre du marché : option ») d'après le catalogue publié. */
    fun libelleComplet(code: String): String {
        for (g in _etat.value.pronostics.catalogue) for (o in g.options) if (o.code == code) return "${g.titre} : ${o.libelle}"
        return code
    }

    /** Enregistre le ticket en cours dans l'historique du téléphone. */
    fun enregistrerTicket() {
        val e = _etat.value
        val r = e.resultat ?: return
        val t = com.missa.foot360.data.TicketSauve(
            id = System.currentTimeMillis(),
            date = java.time.LocalDateTime.now().withNano(0).toString(),
            jambes = e.combi.map { j -> com.missa.foot360.data.JambeSauvee(j.matchId, j.code, j.libelleMatch, j.libelle, j.cote, proba(j.matchId, j.code)) },
            proba = r.proba, cote = r.coteBookmaker, mise = e.mise,
        )
        val liste = listOf(t) + e.tickets
        depot.tickets = liste
        _etat.update { it.copy(tickets = liste, message = "Ticket enregistré dans « Profil » : il sera vérifié automatiquement après les matchs.") }
    }

    fun supprimerTicket(id: Long) {
        val liste = _etat.value.tickets.filterNot { it.id == id }
        depot.tickets = liste
        _etat.update { it.copy(tickets = liste) }
    }

    fun changerDevise(d: String) { depot.devise = d; devise = d }

    fun changerMiseParDefaut(m: Double?) {
        depot.miseParDefaut = m
        if (_etat.value.mise == null) _etat.update { it.copy(mise = m) }
    }

    fun modifierMise(m: Double?) = _etat.update { it.copy(mise = m?.takeIf { v -> v > 0 }) }

    fun basculer(match: Match, code: String, libelle: String, cote: Double? = null) {
        _etat.update { e ->
            val r = RegleTicket.basculer(e.combi,
                JambeCombine(match.id, code, "${match.domicile} - ${match.exterieur}", libelle,
                    cote ?: coteMarche(match, code)), e.unParMatch)
            val ajoute = r.ticket.any { it.matchId == match.id && it.code == code } &&
                e.combi.none { it.matchId == match.id && it.code == code }
            e.copy(combi = r.ticket, message = r.message ?: if (ajoute) "Ajouté au ticket : ${libelle.substringAfter(" : ")}" else null)
        }
        recalculer()
    }

    /** Sélections d'un ticket spécial dont le match est publié (les autres sont ignorées). */
    fun jambesSpeciales(t: com.missa.foot360.data.TicketSpecial): List<JambeCombine> = t.selections.mapNotNull { s ->
        val m = _etat.value.matchs[s.match_id ?: return@mapNotNull null] ?: return@mapNotNull null
        JambeCombine(m.id, s.code, "${m.domicile} - ${m.exterieur}", s.libelle.ifBlank { libelleComplet(s.code) }, s.cote)
    }

    /** Probabilité du ticket spécial d'après le moteur (null si un match n'est plus publié). */
    fun probaSpeciale(t: com.missa.foot360.data.TicketSpecial): Double? {
        val j = jambesSpeciales(t)
        if (j.isEmpty() || j.size < t.selections.size) return null
        val jumeaux = j.map { it.matchId }.distinct().mapNotNull { id -> jumeau(id)?.let { id to it } }.toMap()
        return runCatching { calculerCombine(j, jumeaux, 0.0).proba }.getOrNull()
    }

    fun copierSpecial(t: com.missa.foot360.data.TicketSpecial) = ajouterPlusieurs(jambesSpeciales(t))

    /** Texte du ticket en cours, à partager (WhatsApp, SMS…). */
    fun texteTicket(): String {
        val e = _etat.value
        val r = e.resultat
        return buildString {
            appendLine("🎟️ Mon ticket MISSA FOOT 360")
            e.combi.forEach { j ->
                append("• ${j.libelleMatch} : ${j.libelle}")
                j.cote?.let { append(" @ ${cote(it)}") }
                appendLine()
            }
            if (r != null) {
                append("Chances estimées : ${pct(r.proba, 1)}")
                r.coteBookmaker?.let { append(" · cote ${cote(it)}") }
                appendLine()
            }
            e.pronostics.config.lien_telechargement.takeIf { it.isNotBlank() }?.let { appendLine("Application : $it") }
            append("Probabilités, pas certitudes. 18+.")
        }
    }

    fun ajouterPlusieurs(jambes: List<JambeCombine>) {
        _etat.update { e ->
            val r = RegleTicket.ajouterPlusieurs(e.combi, jambes, e.unParMatch)
            e.copy(combi = r.ticket, message = r.message)
        }
        recalculer()
    }

    fun modifierCote(index: Int, cote: Double?) {
        _etat.update { e -> e.copy(combi = e.combi.mapIndexed { i, s -> if (i == index) s.copy(cote = cote) else s }) }
        recalculer()
    }

    fun modifierBonus(b: Double) {
        _etat.update { it.copy(bonus = b) }
        recalculer()
    }

    fun retirer(index: Int) {
        _etat.update { e -> e.copy(combi = e.combi.filterIndexed { i, _ -> i != index }) }
        recalculer()
    }

    fun vider() = _etat.update { it.copy(combi = emptyList(), resultat = null) }

    private fun recalculer() {
        val e = _etat.value
        if (e.combi.isEmpty()) { _etat.update { it.copy(resultat = null) }; return }
        val jumeaux = e.combi.map { it.matchId }.distinct().mapNotNull { id -> jumeau(id)?.let { id to it } }.toMap()
        val r = runCatching { calculerCombine(e.combi, jumeaux, e.bonus) }.getOrNull()
        _etat.update { it.copy(resultat = r) }
    }

    /**
     * Assistant : pour chaque match, la sélection la plus probable dont la cote juste reste
     * au moins égale à coteMin (ex. 1,10 exigée par certains bookmakers pour le bonus),
     * puis les nbMatchs matchs les plus sûrs.
     */
    fun proposerCombine(nbMatchs: Int, coteMin: Double, groupes: Set<String>, date: String?): List<Pair<JambeCombine, Double>> {
        val e = _etat.value
        val options = e.pronostics.catalogue.filter { it.groupe in groupes }
            .flatMap { g -> g.options.map { o -> o.code to "${g.titre} : ${o.libelle}" } }
        val candidats = e.matchs.values.filter { it.jumeau != null && (date == null || it.date == date) }.mapNotNull { m ->
            options.mapNotNull { (code, lib) ->
                proba(m.id, code)?.takeIf { it > 0 && 1 / it >= coteMin }?.let { p ->
                    JambeCombine(m.id, code, "${m.domicile} - ${m.exterieur}", lib) to p
                }
            }.maxByOrNull { it.second }
        }
        return candidats.sortedByDescending { it.second }.take(nbMatchs)
    }
}
