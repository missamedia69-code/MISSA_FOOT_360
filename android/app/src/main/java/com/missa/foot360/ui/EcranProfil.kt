package com.missa.foot360.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.missa.foot360.BuildConfig

/** Profil (spécification §4.1) : héro, chiffres clés, accès rapide en vignettes, historique des tickets. */
@Composable
fun EcranProfil(etat: EtatApp, vm: AppViewModel, aller: (String) -> Unit) {
    val res = etat.pronostics.resultats
    val statuts = etat.tickets.map { statutTicket(it, res) }
    val joues = statuts.count { it == Statut.GAGNE || it == Statut.PERDU }
    val gagnes = statuts.count { it == Statut.GAGNE }
    val enCours = etat.tickets.zip(statuts).filter { it.second == Statut.ATTENTE }.map { it.first }
    val gainPotentiel = enCours.sumOf { t -> (t.mise ?: 0.0) * (t.cote ?: 0.0) }
    val contexte = LocalContext.current
    val lien = etat.pronostics.config.lien_telechargement
    val membre = runCatching { java.time.LocalDate.parse(vm.depot.membreDepuis)
        .format(java.time.format.DateTimeFormatter.ofPattern("MMM yyyy", java.util.Locale.FRANCE)) }.getOrDefault("")
    LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Héro
        item {
            Carte(Modifier.apparition(), hero = true) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(58.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))
                        .border(2.dp, Color.White.copy(alpha = 0.55f), CircleShape), contentAlignment = Alignment.Center) {
                        Text("PM", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Parieur MISSA", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                        if (membre.isNotEmpty()) Text("Membre depuis $membre", fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                        Row(Modifier.padding(top = 3.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.2f))
                            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
                            Text(" MAJEUR CONFIRMÉ (18+)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = 0.8.sp)
                        }
                    }
                }
            }
        }
        // 2. Chiffres clés
        item {
            Row(Modifier.apparition(1), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniCarte("${enCours.size}", if (enCours.size > 1) "Tickets en cours" else "Ticket en cours", Modifier.weight(1f))
                val nSpec = etat.pronostics.tickets_speciaux.size
                MiniCarte("$nSpec", if (nSpec > 1) "Tickets spéciaux" else "Ticket spécial", Modifier.weight(1f))
                MiniCarte(if (gainPotentiel > 0) montant(gainPotentiel).removeSuffix(" $devise") else "—",
                    "$devise gain potentiel", Modifier.weight(1f))
            }
        }
        // 3. Accès rapide
        item { LibelleSection("Accès rapide", Modifier.padding(top = 6.dp)) }
        item {
            val nSpec = etat.pronostics.tickets_speciaux.size
            val nValue = etat.pronostics.championnats.sumOf { c -> c.matchs.count { it.selections_value.isNotEmpty() } }
            val vignettes = listOf(
                Vignette(Icons.Outlined.WorkspacePremium, "Tickets spéciaux", "Publiés par l'équipe", nSpec.takeIf { it > 0 }?.let { "$it dispo" }, "speciaux"),
                Vignette(Icons.Outlined.Lightbulb, "Conseils & paris value", if (nValue > 0) "$nValue match(s) avec value" else "Sélection du jour", null, "conseils"),
                Vignette(Icons.Outlined.Groups, "Experts suivis", if (etat.experts.isNotEmpty()) "${etat.experts.size} analyste(s)" else "Classement par CLV", null, "experts"),
                Vignette(Icons.Outlined.Share, "Partager l'application", "Envoyer le lien", null, "partager"),
                Vignette(Icons.Outlined.SupportAgent, "Nous contacter", "WhatsApp, Telegram, e-mail", null, "contact"),
                Vignette(Icons.Outlined.Settings, "Réglages", "Devise, mise, ticket", null, "reglages"),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                vignettes.chunked(2).forEachIndexed { i, ligne ->
                    Row(Modifier.apparition(2 + i), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ligne.forEach { v ->
                            CarteVignette(v, Modifier.weight(1f)) {
                                if (v.cible == "partager") partager(contexte, "Découvre MISSA FOOT 360, l'analyse football intelligente" +
                                    (if (lien.isNotBlank()) " : $lien" else " !"))
                                else aller(v.cible)
                            }
                        }
                    }
                }
            }
        }
        // 4. Historique
        item {
            LibelleSection("Historique des tickets", Modifier.padding(top = 6.dp))
            if (joues > 0) {
                val annonce = etat.tickets.zip(statuts).filter { it.second == Statut.GAGNE || it.second == Statut.PERDU }
                    .map { it.first.proba }.average()
                Text("$gagnes réussi(s) sur $joues vérifié(s) · attendu d'après les probabilités : ${pct(annonce, 0)}",
                    fontSize = 12.sp, color = Discret, modifier = Modifier.padding(top = 4.dp))
            }
        }
        if (etat.tickets.isEmpty()) item {
            Carte {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(BleuPale), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.ConfirmationNumber, null, tint = Bleu)
                    }
                    Text("Aucun ticket enregistré", fontWeight = FontWeight.Bold)
                    Text("Composez un ticket puis touchez « Enregistrer » : il sera vérifié automatiquement après les matchs.",
                        fontSize = 12.sp, color = Discret, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    androidx.compose.material3.Button({ aller("matchs") }, shape = RoundedCornerShape(50)) { Text("Voir les analyses") }
                }
            }
        }
        itemsIndexed(etat.tickets.zip(statuts), key = { _, it -> it.first.id }) { rang, (t, s) ->
            CarteTicket(t, s, res, Modifier.apparition(rang + 5), { vm.supprimerTicket(t.id) })
        }
        item {
            Text("MISSA FOOT 360 · version ${BuildConfig.VERSION_NAME}", fontSize = 10.sp, color = Discret,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

private data class Vignette(val icone: ImageVector, val titre: String, val sousTitre: String, val badge: String?, val cible: String)

@Composable
private fun MiniCarte(valeur: String, libelle: String, modifier: Modifier) {
    Column(modifier.ombreCarte(16.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
        .padding(horizontal = 6.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valeur, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(libelle.uppercase(), fontSize = 9.sp, color = Discret, letterSpacing = 0.6.sp, maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center, lineHeight = 12.sp)
    }
}

@Composable
private fun CarteVignette(v: Vignette, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.ombreCarte(16.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).clickable(onClick = onClick)
        .padding(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(BleuPale), contentAlignment = Alignment.Center) {
                Icon(v.icone, null, tint = Bleu, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(v.titre, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(v.sousTitre, fontSize = 11.sp, color = Discret, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (v.badge != null) Box(Modifier.align(Alignment.TopEnd)) { BadgeStatut(v.badge, Ambre, AmbreFond, AmbreBord) }
    }
}

@Composable
private fun CarteTicket(t: com.missa.foot360.data.TicketSauve, s: Statut, res: Map<String, List<Int>>, modifier: Modifier, supprimer: () -> Unit) {
    var ouvert by remember { mutableStateOf(false) }
    val gain = t.mise?.let { m -> t.cote?.let { m * it } }
    val date = runCatching { java.time.LocalDateTime.parse(t.date.take(19))
        .format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", java.util.Locale.FRANCE)) }.getOrDefault(t.date.take(16))
    Carte(modifier, onClick = { ouvert = !ouvert }) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("$date · " + t.jambes.joinToString(", ") { it.libelleMatch.replace(" - ", " – ") }, fontSize = 12.sp,
                color = Discret, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(buildAnnotatedString {
                    append("${t.jambes.size} sélection${if (t.jambes.size > 1) "s" else ""}")
                    t.cote?.let { append(" · cote "); withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Encre)) { append(cote(it)) } }
                }, fontSize = 13.sp, color = Discret, modifier = Modifier.weight(1f))
                when (s) {
                    Statut.GAGNE -> BadgeStatut("Réussi", Succes, SuccesFond, SuccesBord, Icons.Default.Check)
                    Statut.PERDU -> BadgeStatut("Perdu", Rouge, Rouge.copy(alpha = 0.08f), Rouge.copy(alpha = 0.3f), Icons.Default.Close)
                    Statut.ATTENTE -> BadgeStatut("En attente de vérification", Ambre, AmbreFond, AmbreBord, Icons.Outlined.Schedule)
                    else -> BadgeStatut(s.libelle, Discret, Fond, Bord)
                }
            }
            if (s == Statut.ATTENTE) BarreProgression(t.proba, hauteur = 7.dp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(buildAnnotatedString {
                    if (s == Statut.ATTENTE) {
                        append("Réussite annoncée ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = if (t.proba < 0.2) Rouge else Bleu)) { append(pct(t.proba, 1)) }
                    } else append("Vérifié automatiquement après match")
                    if (gain != null) append(" · gain ${montant(gain)}")
                }, fontSize = 12.sp, color = Discret, modifier = Modifier.weight(1f), maxLines = 2)
                Text(if (ouvert) "Masquer" else "Voir ›", color = Bleu, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            androidx.compose.animation.AnimatedVisibility(ouvert) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Bord))
                    t.jambes.forEach { j ->
                        val sj = statutSelection(j.code, res[j.matchId])
                        val score = res[j.matchId]?.joinToString("-")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(when (sj) { Statut.GAGNE -> Icons.Default.Check; Statut.PERDU -> Icons.Default.Close; else -> Icons.Outlined.Schedule },
                                null, tint = when (sj) { Statut.GAGNE -> Succes; Statut.PERDU -> Rouge; else -> Discret }, modifier = Modifier.size(14.dp))
                            Text("  ${j.libelleMatch}${score?.let { " ($it)" } ?: ""} : ${j.libelle}", fontSize = 12.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Text("Supprimer ce ticket", color = Rouge, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp).clickable(onClick = supprimer))
                }
            }
        }
    }
}
