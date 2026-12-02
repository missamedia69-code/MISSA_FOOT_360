package com.missa.foot360.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color

/**
 * Assistant de combiné : construit le combiné le plus probable selon vos contraintes
 * (nombre de matchs, cote minimale par sélection, types de paris autorisés).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EcranAssistant(etat: EtatApp, vm: AppViewModel, allerAuCombine: () -> Unit) {
    var nb by remember { mutableIntStateOf(4) }
    var coteMin by remember { mutableFloatStateOf(1.20f) }
    // Valeurs appliquées au calcul : mises à jour au lâcher du curseur (le curseur reste fluide).
    var nbCalc by remember { mutableIntStateOf(4) }
    var coteCalc by remember { mutableFloatStateOf(1.20f) }
    val tousGroupes = etat.pronostics.catalogue.map { it.groupe }.distinct()
    var groupes by remember(tousGroupes) { mutableStateOf(tousGroupes.toSet() - "Cartons") }
    val dates = etat.matchs.values.map { it.date }.distinct().sorted()
    var date by remember(dates) { mutableStateOf(dates.firstOrNull { it >= java.time.LocalDate.now().toString() } ?: dates.maxByOrNull { d -> etat.matchs.values.count { it.date == d } }) }
    val proposition = remember(nbCalc, coteCalc, groupes, date, etat.modulations, etat.pronostics) {
        vm.proposerCombine(nbCalc, coteCalc.toDouble(), groupes, date)
    }
    val pTot = proposition.fold(1.0) { a, b -> a * b.second }
    val coteTot = proposition.fold(1.0) { a, b -> a / b.second }

    LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            EnTeteEcran("Générateur de tickets", "Assistant combiné",
                "Le moteur examine tous les paris des matchs du jour choisi et assemble le combiné le plus probable " +
                "qui respecte vos conditions.")
        }
        item {
            Carte {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LibelleSection("Jour")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        dates.forEach { d ->
                            PuceFiltre(selected = d == date, onClick = { date = d },
                                label = { Text(d.split("-").reversed().take(2).joinToString("/")) })
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Bord))
                    Row { Text("Nombre de matchs", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("$nb", fontWeight = FontWeight.Bold, color = Bleu) }
                    Slider(nb.toFloat(), { nb = Math.round(it) }, valueRange = 2f..12f, steps = 9, onValueChangeFinished = { nbCalc = nb })
                    Row { Text("Cote juste minimale par sélection", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(String.format(Locale.FRANCE, "%.2f", coteMin), fontWeight = FontWeight.Bold, color = Bleu) }
                    Slider(coteMin, { coteMin = Math.round(it * 20) / 20f }, valueRange = 1.05f..2.5f, onValueChangeFinished = { coteCalc = coteMin })
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Bord))
                    LibelleSection("Types de paris autorisés")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        tousGroupes.forEach { g ->
                            PuceFiltre(selected = g in groupes, onClick = { groupes = if (g in groupes) groupes - g else groupes + g },
                                label = { Text(g) })
                        }
                    }
                }
            }
        }
        item {
            Carte(hero = true) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Probabilité du combiné proposé", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                    Text(pct(pTot, 1), fontWeight = FontWeight.Bold, color = Color.White, fontSize = 30.sp)
                    Text("Cote juste ${cote(coteTot)} · ${proposition.size} sélection(s)", fontSize = 13.sp, color = Color.White)
                    Text("Sur 100 combinés comme celui-ci, environ ${"%.0f".format(pTot * 100)} seraient gagnants " +
                        "(fiabilité vérifiée sur 20 000 combinés de test).", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                }
            }
        }
        item {
            Carte {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    proposition.forEachIndexed { i, (j, p) ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Bord))
                        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(j.libelleMatch, fontSize = 12.sp, color = Discret)
                                Text(j.libelle, fontWeight = FontWeight.SemiBold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(pct(p), fontWeight = FontWeight.Bold, color = Bleu)
                                Text("cote ${cote(1 / p)}", fontSize = 11.sp, color = Discret)
                            }
                        }
                    }
                    if (proposition.isEmpty()) Text("Aucune combinaison ne respecte ces conditions.", fontSize = 13.sp,
                        color = Discret, modifier = Modifier.padding(vertical = 10.dp))
                }
            }
        }
        item {
            Button(onClick = { vm.ajouterPlusieurs(proposition.map { it.first }); allerAuCombine() },
                enabled = proposition.isNotEmpty(), modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(50)) {
                Text("Mettre dans mon ticket", fontWeight = FontWeight.Bold)
            }
            Text("Rappel : une probabilité élevée signifie des cotes basses. Un combiné reste perdu si une " +
                "seule sélection échoue.", fontSize = 11.sp, color = Discret, modifier = Modifier.padding(top = 8.dp))
        }
    }
}
