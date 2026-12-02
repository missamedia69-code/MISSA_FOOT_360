package com.missa.foot360.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.missa.foot360.data.Match
import com.missa.foot360.moteur.Jumeau

@OptIn(ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun EcranMatchs(etat: EtatApp, vm: AppViewModel, ouvrir: (String) -> Unit) {
    if (etat.chargement) { ListeSquelette(); return }
    val dates = etat.pronostics.championnats.flatMap { c -> c.matchs.map { it.date } }.distinct().sorted()
    // Jour affiché par défaut : aujourd'hui ou le prochain jour de match, sinon le plus chargé
    val parDefaut = remember(dates) {
        val aujourdhui = java.time.LocalDate.now().toString()
        val tous = etat.pronostics.championnats.flatMap { c -> c.matchs.map { it.date } }
        dates.firstOrNull { it >= aujourdhui } ?: dates.maxByOrNull { d -> tous.count { it == d } }
    }
    var date by remember(dates) { mutableStateOf(parDefaut) }
    var recherche by remember { mutableStateOf("") }
    var hauteConfiance by remember { mutableStateOf(false) }
    val replies = remember { mutableStateMapOf<String, Boolean>() }
    val q = recherche.trim().lowercase()
    // Filtre commun : date (ignorée pendant une recherche), texte, mode haute confiance
    fun garder(champ: String, m: Match) =
        (q.isNotEmpty() || date == null || m.date == date) &&
        (q.isEmpty() || "${m.domicile} ${m.exterieur} $champ".lowercase().contains(q)) &&
        (!hauteConfiance || m.selection_haute_confiance != null)
    val nbFiables = etat.pronostics.championnats.sumOf { c -> c.matchs.count { garder(c.nom, it) } }

    PullToRefreshBox(isRefreshing = etat.actualisation, onRefresh = { vm.actualiser() }) {
    LazyColumn(contentPadding = PaddingValues(bottom = 90.dp)) {
        if (!etat.horsLigne && etat.pronostics.genere_le.isNotEmpty()) item {
            Text("Calculés le ${dateGeneration(etat.pronostics.genere_le)} · tirez vers le bas pour actualiser",
                fontSize = 12.sp, color = Discret, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
        }
        if (!etat.horsLigne && dates.isEmpty()) item {
            Text("Aucun match à venir n'est publié pour le moment. Les calendriers et les cotes sont " +
                "mis à jour le mardi et le vendredi après-midi ; les pronostics sont recalculés " +
                "automatiquement toutes les 3 heures.", fontSize = 13.sp, modifier = Modifier.padding(16.dp))
        }
        if (etat.horsLigne) item {
            Encart("Hors ligne : les pronostics sont injoignables (pas de connexion ?). Données d'exemple affichées.",
                Ambre, AmbreFond, AmbreBord, Icons.Outlined.CloudOff, Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp))
        }
        item {
            OutlinedTextField(recherche, { recherche = it }, singleLine = true, colors = champCouleurs(),
                placeholder = { Text("Équipe ou championnat…", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = { if (recherche.isNotEmpty()) IconButton(onClick = { recherche = "" }) { Icon(Icons.Default.Close, "Effacer") } },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp))
        }
        if (q.isEmpty()) item {
            LazyRow(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { PuceFiltre(selected = date == null, onClick = { date = null }, label = { Text("Toutes les dates") }) }
                items(dates) { d ->
                    PuceFiltre(selected = d == date, onClick = { date = d }, label = { Text(jourLisible(d)) })
                }
            }
        }
        item {
            Row(Modifier.padding(horizontal = 14.dp).fillMaxWidth().ombreCarte(16.dp).clip(RoundedCornerShape(16.dp))
                .background(androidx.compose.ui.graphics.Color.White).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(BleuPale), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.VerifiedUser, null, tint = Bleu, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Mode haute confiance", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(if (hauteConfiance) "$nbFiables match(s) avec une sélection historiquement fiable"
                         else "N'afficher que les matchs avec une sélection très fiable", fontSize = 11.sp, color = Discret)
                }
                Switch(checked = hauteConfiance, onCheckedChange = { hauteConfiance = it })
            }
        }
        if (q.isNotEmpty() && nbFiables == 0) item {
            Text("Aucun match ne correspond à « $recherche ».", fontSize = 13.sp, color = Discret, modifier = Modifier.padding(16.dp))
        }
        etat.pronostics.championnats.forEach { champ ->
            val matchs = champ.matchs.filter { garder(champ.nom, it) }
            if (matchs.isEmpty()) return@forEach
            val replie = replies[champ.code] == true
            stickyHeader(key = champ.code) {
                Row(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)
                        .clickable { replies[champ.code] = !replie }.padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) {
                        Text(champ.nom.replace(" - ", " · ").uppercase(), fontWeight = FontWeight.Bold, color = Ambre, fontSize = 11.sp,
                            letterSpacing = 0.6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(AmbreFond)
                                .border(1.dp, AmbreBord, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("${matchs.size} match${if (matchs.size > 1) "s" else ""}", fontSize = 12.sp, color = Discret)
                    Icon(if (replie) Icons.Default.ExpandMore else Icons.Default.ExpandLess, null, tint = Discret)
                }
            }
            if (!replie) itemsIndexed(matchs, key = { _, m -> m.id }) { rang, m ->
                Box(Modifier.animateItem().apparition(rang)) { CarteMatch(m, vm, etat) { ouvrir(m.id) } }
            }
        }
    }
    }
}

/** « 2026-11-22 » -> « dim. 22 nov. » */
fun jourLisible(iso: String): String = runCatching {
    java.time.LocalDate.parse(iso).format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.FRANCE))
}.getOrDefault(iso)

/** Options rapides proposées sur chaque carte (code du jumeau, libellé court). */
private val OPTIONS_RAPIDES = listOf(
    "DC:1N" to "1N", "DC:12" to "12", "DC:N2" to "N2",
    "OU:1.5:plus" to "+1,5", "OU:2.5:plus" to "+2,5", "OU:2.5:moins" to "−2,5", "OU:3.5:moins" to "−3,5",
    "BTTS:oui" to "2 marquent", "BTTS:non" to "Pas les 2",
    "HCP2:-1.5:1" to "Dom. −1,5", "HCP2:1.5:1" to "Dom. +1,5",
    "HCP3:-1:1" to "H(−1) 1", "1X2@MT1:1" to "MT 1", "1X2@MT1:N" to "MT N",
)

@Composable
fun CarteMatch(m: Match, vm: AppViewModel, etat: EtatApp, ouvrir: () -> Unit) {
    val prono = m.pronostic_principal
    val pProno = vm.proba(m.id, "1X2:$prono") ?: m.marches[prono]?.proba
    val texteProno = when (prono) { "1" -> "Victoire ${m.domicile}"; "2" -> "Victoire ${m.exterieur}"; else -> "Match nul" }
    fun dans(code: String) = etat.combi.any { it.matchId == m.id && it.code == code }
    Carte(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), onClick = ouvrir) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // En-tête : heure | équipes | étiquette value
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.width(52.dp)) {
                    Text(m.heure, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(jourLisible(m.date).substringBefore(' '), fontSize = 11.sp, color = Discret)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(m.domicile, m.exterieur).forEach { eq ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LogoEquipe(eq, etat.pronostics.logos[eq], 22.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(eq, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (m.selections_value.isNotEmpty()) Pastille("VALUE", Succes, taille = 10.sp)
            }
            // Pronostic du moteur : une ligne, sans décor
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(texteProno, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(6.dp))
                PourcentageAnime(pProno, taille = 13.sp, couleur = Bleu)
                Spacer(Modifier.weight(1f))
                Text("score ${m.score_probable}", fontSize = 12.sp, color = Discret)
            }
            Segments(listOf("1", "N", "2").map { c -> Triple(c, vm.proba(m.id, "1X2:$c") ?: m.marches[c]?.proba, dans("1X2:$c")) }) { i ->
                val code = "1X2:${listOf("1", "N", "2")[i]}"; vm.basculer(m, code, vm.libelleComplet(code))
            }
            // Autres paris : pilules fines, faites glisser
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(OPTIONS_RAPIDES, key = { it.first }) { (code, court) ->
                    PuceOption(court, vm.proba(m.id, code), dans(code)) { vm.basculer(m, code, vm.libelleComplet(code)) }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Bord))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val sure = m.selection_haute_confiance
                if (sure != null) {
                    val c = m.marches[sure]?.confiance
                    Icon(Icons.Default.Verified, null, tint = Or, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("${pct(c?.taux_historique, 0)} réel · ${m.marches[sure]?.libelle ?: sure}", fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                }
                if (m.pronostiqueurs.isNotEmpty()) Text("  ·  ${m.pronostiqueurs.size} expert(s)", fontSize = 12.sp, color = Discret, maxLines = 1)
                Spacer(Modifier.weight(1f))
                Text("Détails ›", fontSize = 12.sp, color = Bleu, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    modifier = Modifier.padding(start = 8.dp).clickable(onClick = ouvrir))
            }
        }
    }
}
