package com.missa.foot360.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.foundation.background
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Barre fixe en bas de l'écran : probabilité du combiné mise à jour en temps réel. */
@Composable
fun BarreCombi(etat: EtatApp, ouvrir: () -> Unit) {
    val r = etat.resultat ?: return
    // Bandeau ticket fixe (§3.7) : résumé à gauche, pilule bleue « Voir » à droite ; rebondit à chaque ajout
    val rebond = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(etat.combi.size) {
        rebond.snapTo(1.15f); rebond.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.4f))
    }
    val n = etat.combi.size
    val c = r.coteBookmaker ?: r.coteJuste
    val gain = r.coteBookmaker?.let { k -> etat.mise?.let { m -> m * k * (1 + etat.bonus) } }
    Column(Modifier.fillMaxWidth().background(Color.White).clickable(onClick = ouvrir)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Bord))
        Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Ticket : $n sélection${if (n > 1) "s" else ""} · réussite annoncée ${pct(r.proba, 1)}",
                    fontSize = 11.sp, color = Discret, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(if (r.proba == 0.0) "Sélections incompatibles"
                    else "cote ${cote(c)}" + (gain?.let { " · gain ${montant(it)}" } ?: ""),
                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (r.proba == 0.0) Rouge else Encre, maxLines = 1)
            }
            Row(Modifier.graphicsLayer { scaleX = rebond.value; scaleY = rebond.value }
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(Bleu)
                .padding(start = 16.dp, end = 10.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Voir", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun EcranCombi(etat: EtatApp, vm: AppViewModel, aller: (String) -> Unit = {}) {
    val r = etat.resultat
    LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 24.dp)) {
        item {
            EnTeteEcran("Combiné & valeur", if (etat.unParMatch) "Mon ticket" else "Mon combiné (analyse libre)")
            Spacer(Modifier.height(12.dp))
        }
        if (etat.combi.isEmpty()) item {
            Carte {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(48.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(BleuPale),
                        contentAlignment = Alignment.Center) { Icon(Icons.Outlined.ConfirmationNumber, null, tint = Bleu) }
                    Text("Votre ticket est vide", fontWeight = FontWeight.Bold)
                    Text("Touchez une sélection dans « Accueil » ou « Analyses », ou laissez le moteur en proposer un.",
                        fontSize = 12.sp, color = Discret, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Button(onClick = { aller("assistant") }, shape = androidx.compose.foundation.shape.RoundedCornerShape(50)) {
                        Text("Générer un ticket automatiquement") }
                }
            }
        }
        // --- Résumé en haut : visible immédiatement, mis à jour en temps réel ---
        if (r != null) item {
            Carte {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val (niv, coul) = risque(r.proba)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Chances de réussite", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                                Text("${etat.combi.size} sélection(s)  ", fontSize = 12.sp, color = Discret)
                                BadgeStatut("Risque ${niv.lowercase()}", coul, coul.copy(alpha = 0.08f), coul.copy(alpha = 0.3f))
                            }
                        }
                        PourcentageAnime(r.proba, dec = 1, taille = 30.sp, couleur = if (r.proba < 0.2) Rouge else Bleu)
                    }
                    BarreProgression(r.proba, hauteur = 9.dp)
                    Text("Sur 100 tickets identiques, environ ${"%.0f".format(r.proba * 100)} seraient gagnants.", fontSize = 12.sp, color = Discret)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Bord))
                    Ligne("Cote totale du ticket", cote(r.coteBookmaker))
                    Ligne("Cote juste (équitable)", cote(r.coteJuste))
                    val manquantes = etat.combi.count { it.cote == null }
                    if (manquantes > 0) Text("$manquantes cote(s) à saisir pour calculer la cote totale et les gains.",
                        fontSize = 12.sp, color = Or)
                    var mise by remember { mutableStateOf(etat.mise?.let { "%.0f".format(it) } ?: "") }
                    OutlinedTextField(
                        value = mise, singleLine = true, colors = champCouleurs(), modifier = Modifier.fillMaxWidth(),
                        label = { Text("Mise") }, suffix = { if (devise.isNotEmpty()) Text(devise) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        onValueChange = { mise = it; vm.modifierMise(it.replace(',', '.').toDoubleOrNull()) },
                    )
                    val m = etat.mise
                    if (m != null && r.coteBookmaker != null) {
                        val gain = m * r.coteBookmaker * (1 + etat.bonus)
                        Ligne("Gain potentiel (si gagné)", montant(gain), Succes)
                        Ligne("Gain moyen attendu", (if (gain * r.proba - m >= 0) "+" else "") + montant(gain * r.proba - m),
                            if (gain * r.proba - m >= 0) Succes else Rouge)
                    }
                    r.valeurAttendue?.let { Ligne("Valeur du ticket", signe(it), if (it > 0) Succes else Rouge) }
                    if (r.proba < 0.05 && r.proba > 0) Text("Ticket très improbable (moins de 1 chance sur 20).",
                        fontSize = 12.sp, color = Rouge)
                    if (r.proba == 0.0) Text("Sélections incompatibles entre elles.", fontSize = 12.sp, color = Rouge)
                    if (r.valeurAttendue != null && r.valeurAttendue < 0) Text("Valeur négative : à long terme, " +
                        "ce type de ticket fait perdre de l'argent.", fontSize = 12.sp, color = Rouge)
                    if (!r.memeMatch && etat.combi.size > 1) Text("D'un match à l'autre, les probabilités se multiplient ; " +
                        "sur un même match, les sélections sont combinées avec leurs corrélations exactes.", fontSize = 11.sp, color = Discret)
                    if (r.memeMatch) Text("Analyse libre : plusieurs sélections sur un même match (corrélation prise " +
                        "en compte). Ce ticket ne serait PAS accepté tel quel par un bookmaker.", fontSize = 12.sp, color = Rouge)
                }
            }
            Spacer(Modifier.height(12.dp))
            // Mise recommandée (Kelly fractionnaire) : nulle si le ticket a une valeur négative
            r.coteBookmaker?.let { c ->
                val k = kelly(r.proba, c)
                Carte {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surtitre("Mise recommandée (Kelly)")
                        Text(if (k > 0) "Ce ticket a une valeur positive : misez au plus ${pct(k, 1)} de votre capital de jeu" + "."
                             else "Valeur négative : le moteur ne recommande aucune mise sur ce ticket. Jouez-le seulement pour le plaisir, avec une petite somme.",
                            fontSize = 12.sp, color = if (k > 0) Succes else Discret)
                        Text("Calcul : quart de Kelly, plafonné à 5 % du capital. Ne poursuivez jamais une perte.", fontSize = 10.sp, color = Discret)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Sélections (${etat.combi.size})", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val ctx = androidx.compose.ui.platform.LocalContext.current
                Button(onClick = { vm.enregistrerTicket() }, shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                    modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Icon(Icons.Outlined.BookmarkAdd, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Enregistrer") }
                androidx.compose.material3.OutlinedButton(onClick = { partager(ctx, vm.texteTicket()) },
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(50), border = androidx.compose.foundation.BorderStroke(1.dp, Bord),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 14.dp)) {
                    Icon(Icons.Outlined.Share, "Partager", Modifier.size(18.dp)) }
                androidx.compose.material3.OutlinedButton(onClick = { vm.vider() },
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(50), border = androidx.compose.foundation.BorderStroke(1.dp, Bord),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Rouge),
                    contentPadding = PaddingValues(horizontal = 14.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, "Vider", Modifier.size(18.dp)) }
            }
            Spacer(Modifier.height(6.dp))
            Text("Cotes préremplies avec la meilleure cote du marché quand elle est connue : remplacez-les par celles de " +
                "votre bookmaker (maximum ${com.missa.foot360.moteur.RegleTicket.MAX_SELECTIONS} sélections).",
                fontSize = 11.sp, color = Discret)
        }
        itemsIndexed(etat.combi) { i, s ->
            Carte(Modifier.padding(vertical = 5.dp).apparition(i)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    val mm = etat.matchs[s.matchId]
                    if (mm != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            LogoEquipe(mm.domicile, etat.pronostics.logos[mm.domicile], 20.dp)
                            LogoEquipe(mm.exterieur, etat.pronostics.logos[mm.exterieur], 20.dp)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        if (mm != null) Text("${jourMois(mm.date)} · ${mm.heure}", fontSize = 11.sp, color = Ambre, fontWeight = FontWeight.Bold)
                        Text(s.libelleMatch, fontSize = 12.sp, color = Discret)
                        Text(s.libelle, fontWeight = FontWeight.Bold)
                        val p = vm.proba(s.matchId, s.code)
                        Text("Probabilité seule : ${pct(p)} · cote juste ${cote(p?.let { if (it > 0) 1 / it else null })}",
                            fontSize = 12.sp, color = Bleu)
                    }
                    var texte by remember(s.matchId, s.code) { mutableStateOf(s.cote?.let { cote(it) } ?: "") }
                    OutlinedTextField(
                        value = texte, singleLine = true, colors = champCouleurs(), label = { Text("Cote") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        onValueChange = {
                            texte = it
                            vm.modifierCote(i, it.replace(',', '.').toDoubleOrNull()?.takeIf { c -> c > 1.0 })
                        },
                        modifier = Modifier.width(90.dp),
                    )
                    IconButton(onClick = { vm.retirer(i) }) { Icon(Icons.Default.Close, "Retirer", tint = Discret) }
                }
            }
        }
        if (r != null) item {
            Spacer(Modifier.height(8.dp))
            var bonus by remember { mutableStateOf(if (etat.bonus > 0) "%.0f".format(etat.bonus * 100) else "") }
            OutlinedTextField(
                value = bonus, singleLine = true, colors = champCouleurs(), modifier = Modifier.fillMaxWidth(),
                label = { Text("Bonus de gains du bookmaker sur ce ticket (%)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                onValueChange = {
                    bonus = it
                    vm.modifierBonus((it.replace(',', '.').toDoubleOrNull() ?: 0.0) / 100)
                },
            )
            val hors = com.missa.foot360.moteur.RegleTicket.horsBonus(etat.combi) { j ->
                vm.proba(j.matchId, j.code)?.let { if (it > 0) 1 / it else null } }
            if (hors.isNotEmpty()) Text("${hors.size} sélection(s) à moins de 1,10 : en général non prise(s) en " +
                "compte pour le bonus de gains.", fontSize = 12.sp, color = Or)
            if (r.probaParMatch.size > 1) {
                Spacer(Modifier.height(8.dp))
                Text("Détail par match", fontWeight = FontWeight.Bold)
                r.probaParMatch.forEach { (id, p) ->
                    val mm = etat.matchs[id]
                    Ligne("${mm?.domicile ?: id} - ${mm?.exterieur ?: ""}", pct(p))
                }
            }
            Spacer(Modifier.height(12.dp))
            Carte {
                Column(Modifier.padding(16.dp)) {
                    Surtitre("Conseil du moteur")
                    val faible = etat.combi.mapNotNull { j -> vm.proba(j.matchId, j.code)?.let { j to it } }.minByOrNull { it.second }
                    Text(buildString {
                        if (faible != null && etat.combi.size > 1)
                            append("Sélection la plus fragile : ${faible.first.libelleMatch} (${pct(faible.second, 0)}). Retirez-la pour faire passer le ticket à ${pct(r.proba / faible.second, 0)}. ")
                        append("Chaque sélection ajoutée multiplie le risque. Vérifiez les dernières informations (compositions, absences) avant de jouer.")
                    }, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(onClick = { vm.enregistrerTicket() }, modifier = Modifier.fillMaxWidth()) { Text("Enregistrer le ticket") }
        }
    }
}

/** Quart de Kelly plafonné à 5 % : part du capital à miser ; 0 si la valeur est négative. */
fun kelly(p: Double, c: Double): Double =
    if (c <= 1.0) 0.0 else (((p * c - 1) / (c - 1)) / 4).coerceIn(0.0, 0.05)

@Composable
private fun Ligne(titre: String, valeur: String, couleur: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface) {
    Row { Text(titre, Modifier.weight(1f)); Text(valeur, fontWeight = FontWeight.Bold, color = couleur) }
}
