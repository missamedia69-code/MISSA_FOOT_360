package com.missa.foot360.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.missa.foot360.MainActivity
import com.missa.foot360.R
import com.missa.foot360.ui.Statut
import com.missa.foot360.ui.statutSelection
import com.missa.foot360.ui.statutTicket
import java.util.concurrent.TimeUnit

/**
 * Vérification des tickets enregistrés.
 *
 * Le moteur publie les scores finaux des matchs joués (champ « resultats » de pronostics.json).
 * L'application les compare aux sélections de chaque ticket enregistré : dès que toutes les
 * sélections sont connues (ou qu'une seule est perdue), le ticket est réglé et l'utilisateur
 * est prévenu — à l'ouverture de l'application, et par une notification grâce à une
 * vérification en arrière-plan toutes les 6 heures.
 */
object Verification {
    data class Annonce(val ticket: TicketSauve, val statut: Statut, val reussies: Int)

    /** Tickets réglés (gagnés ou perdus) qui n'ont pas encore été signalés ; ils sont marqués signalés. */
    fun nouveauxRegles(depot: Depot, resultats: Map<String, List<Int>>): List<Annonce> {
        val deja = depot.ticketsSignales
        val annonces = depot.tickets.mapNotNull { t ->
            val s = statutTicket(t, resultats)
            if ((s == Statut.GAGNE || s == Statut.PERDU) && t.id !in deja)
                Annonce(t, s, t.jambes.count { statutSelection(it.code, resultats[it.matchId]) == Statut.GAGNE })
            else null
        }
        if (annonces.isNotEmpty()) depot.ticketsSignales = deja + annonces.map { it.ticket.id }
        return annonces
    }

    /** Vrai s'il reste au moins un ticket en attente de résultat (inutile de télécharger sinon). */
    fun ticketsEnAttente(depot: Depot): Boolean {
        val res = depot.resultatsConnus
        return depot.tickets.any { statutTicket(it, res) == Statut.ATTENTE }
    }

    private fun jourMois(date: String) = date.take(10).split("-").reversed().take(2).joinToString("/")

    fun texte(a: Annonce): String {
        val n = a.ticket.jambes.size
        return if (a.statut == Statut.GAGNE) "Ticket du ${jourMois(a.ticket.date)} gagné : $n sélection(s) sur $n réussies."
        else "Ticket du ${jourMois(a.ticket.date)} perdu : ${a.reussies} sélection(s) sur $n réussies."
    }

    fun resume(annonces: List<Annonce>): String? = when (annonces.size) {
        0 -> null
        1 -> texte(annonces[0])
        else -> "${annonces.size} tickets vérifiés : ${annonces.count { it.statut == Statut.GAGNE }} gagné(s), " +
            "${annonces.count { it.statut == Statut.PERDU }} perdu(s). Détail dans « Profil »."
    }

    // ------------------------------------------------------------------ arrière-plan
    private const val CANAL = "resultats_tickets"
    private const val TRAVAIL = "verification_tickets"

    /** Programme la vérification périodique (toutes les 6 h, uniquement avec une connexion). */
    fun programmer(context: Context) {
        runCatching {
            val req = PeriodicWorkRequestBuilder<Travailleur>(6, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(TRAVAIL, ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }

    fun notifier(context: Context, annonces: List<Annonce>) {
        if (annonces.isEmpty()) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CANAL, "Résultats de vos tickets", NotificationManager.IMPORTANCE_DEFAULT))
        val ouvrir = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE)
        annonces.forEach { a ->
            val n = NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(if (a.statut == Statut.GAGNE) "Ticket gagné" else "Ticket perdu")
                .setContentText(texte(a))
                .setContentIntent(ouvrir).setAutoCancel(true).build()
            runCatching { NotificationManagerCompat.from(context).notify(a.ticket.id.hashCode(), n) }
        }
    }

    class Travailleur(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val depot = Depot(applicationContext)
            if (!ticketsEnAttente(depot)) return Result.success()
            val r = depot.pronostics()
            if (r.horsLigne) return Result.retry()
            val res = depot.fusionnerResultats(r.pronostics.resultats)
            notifier(applicationContext, nouveauxRegles(depot, res))
            return Result.success()
        }
    }
}
