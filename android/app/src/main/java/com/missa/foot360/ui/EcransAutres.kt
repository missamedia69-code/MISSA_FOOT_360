package com.missa.foot360.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.missa.foot360.moteur.Jumeau
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color

/** Mode haute confiance : uniquement les sélections dont l'historique mesuré dépasse 85 %. */
@Composable
fun EcranConfiance(etat: EtatApp, vm: AppViewModel, ouvrir: (String) -> Unit) {
    val liste = etat.matchs.values.mapNotNull { m ->
        m.selection_haute_confiance?.let { c -> Triple(m, c, m.marches[c]) }
    }.sortedByDescending { it.third?.proba ?: 0.0 }
    // NB : ces sélections sont recalculées avec la modulation éventuelle de l'utilisateur
    LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            EnTeteEcran("Historiquement fiable", "Haute confiance",
                "Sélections dont le niveau de probabilité a atteint au moins 85 % de réussite réelle sur les saisons " +
                "de test (jamais vues par le moteur). Ce n'est pas une garantie : environ 1 sur 10 reste perdante, " +
                "et les cotes sont basses.")
            if (liste.isEmpty()) Text("Aucune sélection haute confiance pour les matchs disponibles.", color = Discret,
                modifier = Modifier.padding(top = 8.dp))
        }
        items(liste, key = { it.first.id }) { (m, code, mk) ->
            Carte(onClick = { ouvrir(m.id) }) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${jourMois(m.date)} · ${m.heure}", fontSize = 11.sp, color = Ambre, fontWeight = FontWeight.Bold)
                        Text("${m.domicile} – ${m.exterieur}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(mk?.libelle ?: code, fontWeight = FontWeight.Bold, color = Bleu)
                        Text("Probabilité ${pct(mk?.proba)} · historique ${pct(mk?.confiance?.taux_historique)} " +
                            "sur ${mk?.confiance?.n_historique ?: 0}", fontSize = 12.sp, color = Discret)
                    }
                    val cj = Jumeau.depuisAncien(code)
                    val dejaLa = etat.combi.any { it.matchId == m.id && it.code == cj }
                    BoutonAjouter(dejaLa) { vm.basculer(m, cj, mk?.libelle ?: cj) }
                }
            }
        }
    }
}

@Composable
fun EcranExperts(etat: EtatApp) {
    LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            EnTeteEcran("Classement par CLV", "Experts suivis",
                "Classement selon la valeur obtenue contre la cote de clôture (CLV), seul indicateur de talent qui se " +
                "confirme dans le temps. Le profit et le taux de réussite ne sont pas utilisés : ils dépendent trop du " +
                "hasard. Un expert n'influence le moteur qu'après 50 pronostics et une preuve statistique (t-score ≥ 2).")
        }
        if (etat.experts.isEmpty()) item {
            Carte { Text("Aucun expert enregistré pour le moment.", Modifier.padding(16.dp), color = Discret) }
        }
        items(etat.experts, key = { it.nom }) { e ->
            Carte {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(BleuPale), contentAlignment = Alignment.Center) {
                        Text(e.nom.take(2).uppercase(), color = Bleu, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(e.nom, fontWeight = FontWeight.Bold)
                        Text("${e.n} pronostics · CLV moyen ${signe(e.clv_moyen)} · t-score ${"%.2f".format(e.t_score)}",
                            fontSize = 12.sp, color = Discret)
                        Text("Battent la clôture : ${pct(e.pct_battu, 0)} · effet sur les probabilités : ${signe(e.ajustement)}",
                            fontSize = 12.sp, color = Discret)
                    }
                    if (e.ajustement > 0) BadgeStatut(e.statut, Succes, SuccesFond, SuccesBord)
                    else BadgeStatut(e.statut, Ambre, AmbreFond, AmbreBord)
                }
            }
        }
    }
}

@Composable
fun EcranReglages(vm: AppViewModel, etat: EtatApp) {
    var url by remember { mutableStateOf(vm.depot.urlApi) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EnTeteEcran("Application", "Réglages")
        Carte {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LibelleSection("Source des pronostics")
                OutlinedTextField(url, { url = it }, label = { Text("Adresse des pronostics (fichier .json publié ou serveur)") },
                    singleLine = true, colors = champCouleurs(), modifier = Modifier.fillMaxWidth())
                Button(onClick = { vm.depot.urlApi = url; vm.charger() }, shape = RoundedCornerShape(50)) { Text("Enregistrer et recharger") }
                if (etat.horsLigne) BadgeStatut("Hors ligne · données de démonstration", Ambre, AmbreFond, AmbreBord)
                else BadgeStatut("Connecté · calculé le ${dateGeneration(etat.pronostics.genere_le)}", Succes, SuccesFond, SuccesBord)
                etat.erreur?.takeIf { etat.horsLigne }?.let { Text(it, fontSize = 11.sp, color = Discret) }
            }
        }
        Carte {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LibelleSection("Devise et mise")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("FCFA", "€", "$", "").forEach { d ->
                        PuceFiltre(selected = devise == d, onClick = { vm.changerDevise(d) },
                            label = { Text(if (d.isEmpty()) "Sans unité" else d) })
                    }
                }
                var miseDef by remember { mutableStateOf(vm.depot.miseParDefaut?.let { "%.0f".format(it) } ?: "") }
                OutlinedTextField(miseDef, {
                    miseDef = it; vm.changerMiseParDefaut(it.replace(',', '.').toDoubleOrNull()?.takeIf { v -> v > 0 })
                }, label = { Text("Mise proposée par défaut dans le ticket") }, singleLine = true, colors = champCouleurs(),
                    suffix = { if (devise.isNotEmpty()) Text(devise) },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth())
            }
        }
        Carte {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LibelleSection("Règles du ticket")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Une seule sélection par match", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (etat.unParMatch) "Comme chez les bookmakers : une nouvelle option du même match remplace l'ancienne."
                            else "Analyse libre : plusieurs événements d'un même match (probabilité conjointe). Non jouable tel quel.",
                            fontSize = 12.sp, color = Discret)
                    }
                    Switch(checked = etat.unParMatch, onCheckedChange = { vm.changerMode(it) })
                }
            }
        }
        Encart("Jeu responsable : les pronostics sont des probabilités, jamais des certitudes. Ne misez que ce que vous " +
            "pouvez perdre. Interdit aux mineurs. Besoin d'aide : Joueurs Info Service 09 74 75 13 13.",
            Color(0xFF8A6D1A), Color(0xFFFFF8E1), Color(0xFFFBE7A1), androidx.compose.material.icons.Icons.Outlined.HealthAndSafety)
    }
}
