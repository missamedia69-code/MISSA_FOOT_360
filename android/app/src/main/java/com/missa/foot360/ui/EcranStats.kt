package com.missa.foot360.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.missa.foot360.data.LigneStat

/** Statistiques : la preuve que le moteur fait ce qu'il annonce. */
@Composable
fun EcranStats(etat: EtatApp, aller: (String) -> Unit) {
    val st = etat.pronostics.stats_moteur
    val sp = etat.pronostics.suivi_pronostics
    LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (st == null) item {
            Carte { Text("Statistiques indisponibles pour le moment.", Modifier.padding(16.dp), color = Discret) }
        }
        if (st != null) {
            // 1. Performance du moteur
            item {
                Carte(Modifier.apparition()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surtitre("Validation sur saisons jamais vues", Bleu)
                        Text("Performance du moteur", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Mesurée sur ${st.periode}.", fontSize = 13.sp, color = Discret)
                        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Réussite globale", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            PourcentageAnime(st.reussite_globale, dec = 1, taille = 32.sp, couleur = Bleu)
                        }
                        BarreProgression(st.reussite_globale, hauteur = 9.dp)
                        val ecart = kotlin.math.abs(st.reussite_globale - st.annonce_moyenne) * 100
                        val bien = ecart < 2
                        Row(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (bien) SuccesFond else AmbreFond)
                            .border(1.dp, if (bien) SuccesBord else AmbreBord, RoundedCornerShape(14.dp)).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.VerifiedUser, null, tint = if (bien) Succes else Ambre, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(if (bien) "Bien calibré. " else "À surveiller. ") }
                                append("Probabilité annoncée en moyenne ${pct(st.annonce_moyenne)} → réussite réelle ${pct(st.reussite_globale)}. " +
                                    "L'écart de ${"%.1f".format(java.util.Locale.FRANCE, ecart)} pt " +
                                    (if (bien) "confirme la fiabilité des pourcentages." else "mérite une vérification."))
                            }, fontSize = 12.sp, color = if (bien) Color(0xFF14532D) else Ambre, lineHeight = 17.sp)
                        }
                    }
                }
            }
            // 2. Trois chiffres
            item {
                Row(Modifier.apparition(1), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Kpi(milliers(st.pronostics_evalues), "Évalués", Encre, Modifier.weight(1f))
                    Kpi(milliers(st.reussis), "Corrects", Succes, Modifier.weight(1f))
                    Kpi(milliers(st.pronostics_evalues - st.reussis), "Incorrects", Rouge, Modifier.weight(1f))
                }
            }
            // 3. Courbe de fiabilité
            item {
                Carte(Modifier.apparition(2)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Courbe de fiabilité", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("Chaque point compare la probabilité annoncée (horizontal) à la réussite réelle (vertical). " +
                            "Plus les points collent à la diagonale, plus l'application est fiable.",
                            fontSize = 12.sp, color = Discret, lineHeight = 17.sp, modifier = Modifier.padding(top = 4.dp))
                        CourbeCalibration(
                            (etat.pronostics.fiabilite["buts_match"] ?: emptyList()).filter { it.n >= 200 }.map { it.annonce to it.reel },
                            st.combines.filter { it.n >= 100 }.map { it.annonce to it.reel },
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Legende(Bleu, "Paris simples"); Legende(Orange, "Tickets combinés"); Legende(Gris, "Parfait (diagonale)")
                        }
                    }
                }
            }
        }
        // 4. Forme récente (pronostics publiés et réglés)
        val derniers = sp?.derniers?.take(10).orEmpty()
        if (derniers.isNotEmpty()) item {
            Carte(Modifier.apparition(3)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Forme récente — ${derniers.size} derniers pronostics", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("${derniers.count { it.gagne }} réussites sur les ${derniers.size} derniers pronostics publiés et vérifiés.",
                        fontSize = 12.sp, color = Discret)
                    Row(Modifier.height(64.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                        derniers.reversed().forEach { d ->
                            Box(Modifier.weight(1f).height(if (d.gagne) (34 + 30 * d.proba).dp else 24.dp)
                                .clip(RoundedCornerShape(10.dp)).background(if (d.gagne) Succes else Rouge),
                                contentAlignment = Alignment.Center) {
                                Icon(if (d.gagne) Icons.Default.Check else Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }
        // 5. Lecture
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(BleuPale)
                .border(1.dp, Color(0xFFCFE0FB), RoundedCornerShape(18.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.VerifiedUser, null, tint = Bleu, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Text("Quand les deux pourcentages restent proches, les probabilités affichées dans l'application sont fiables. " +
                    "Une probabilité n'est jamais une garantie : même à 90 %, une sélection sur dix est perdante.",
                    fontSize = 13.sp, color = BleuNuit, lineHeight = 19.sp)
            }
        }
        if (st != null) {
            item { EnTete("Réussite par type de pari") }
            items(st.par_type) { Ligne(it.type, it) }
            item { EnTete("Réussite par niveau de confiance") }
            items(st.par_niveau) { Ligne(it.niveau, it) }
            item { EnTete("Résultat 1X2 par championnat") }
            items(st.par_championnat) { l ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(l.championnat, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${pct(l.reussite_1x2, 1)} sur ${l.n}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (st.combines.isNotEmpty()) {
                item {
                    EnTete("Tickets combinés (2 à 6 matchs)")
                    Text("Une réussite de 62 % par sélection ne veut pas dire 62 % des tickets gagnants : " +
                        "voici la réussite réelle des tickets selon la probabilité annoncée.", fontSize = 11.sp)
                }
                items(st.combines) { t ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text("Annoncés ${pct(t.de, 0)}–${pct(minOf(t.a, 1.0), 0)}", fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text("réels ${pct(t.reel, 1)} (${t.n})", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            color = if (kotlin.math.abs(t.reel - t.annonce) < 0.03) Succes else Or)
                    }
                }
            }
        }
        if (sp != null) item {
            EnTete("En conditions réelles (pronostics publiés)")
            Carte {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Pronostic principal : ${sp.principal.regles} joués / ${sp.principal.publies} publiés" +
                        (sp.principal.reussite?.let { " · réussite ${pct(it, 0)} (annoncé ${pct(sp.principal.annonce, 0)})" } ?: ""), fontSize = 12.sp)
                    Text("Haute confiance : ${sp.confiance.regles} joués / ${sp.confiance.publies} publiés" +
                        (sp.confiance.reussite?.let { " · réussite ${pct(it, 0)} (annoncé ${pct(sp.confiance.annonce, 0)})" } ?: ""), fontSize = 12.sp)
                    if (sp.derniers.isEmpty()) Text("Les résultats s'afficheront ici après les matchs.", fontSize = 11.sp)
                    sp.derniers.take(10).forEach { d ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (d.gagne) Icons.Default.Check else Icons.Default.Close, null,
                                tint = if (d.gagne) Succes else Rouge, modifier = Modifier.size(16.dp))
                            Text("  ${d.domicile} ${d.score} ${d.exterieur} · ${d.libelle} (${pct(d.proba, 0)})", fontSize = 11.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        etat.pronostics.suivi_value?.let { v ->
            item {
                EnTete("Paris value", "Voir →") { aller("conseils") }
                Text("${v.publies} publiés · ${v.regles} joués" + (v.clv_moyen?.let { " · CLV moyen ${signe(it)}" } ?: "") +
                    (v.rendement?.let { " · rendement ${signe(it)}" } ?: ""), fontSize = 12.sp)
            }
        }
    }
}

/** Courbe de calibration : diagonale idéale + points mesurés (deux séries). */
@Composable
private fun CourbeCalibration(simples: List<Pair<Double, Double>>, combines: List<Pair<Double, Double>>) {
    val grille = Bord
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(220.dp).padding(vertical = 8.dp)) {
        val g = 28f
        val w = size.width - g; val h = size.height - g
        fun pt(x: Double, y: Double) = androidx.compose.ui.geometry.Offset(g + (x * w).toFloat(), h - (y * h).toFloat())
        for (i in 0..4) {
            val v = i / 4.0
            drawLine(grille, pt(0.0, v), pt(1.0, v), 1f)
            drawLine(grille, pt(v, 0.0), pt(v, 1.0), 1f)
        }
        drawLine(Gris, pt(0.0, 0.0), pt(1.0, 1.0), 2.5f,
            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
        listOf(simples to Bleu, combines to Orange).forEach { (pts, c) ->
            val tries = pts.sortedBy { it.first }
            tries.zipWithNext().forEach { (a, b) -> drawLine(c, pt(a.first, a.second), pt(b.first, b.second), 5f, cap = androidx.compose.ui.graphics.StrokeCap.Round) }
            tries.forEach { drawCircle(c, 9f, pt(it.first, it.second)) }
        }
        val txt = android.graphics.Paint().apply { color = android.graphics.Color.rgb(107, 122, 144); textSize = 24f; isAntiAlias = true }
        listOf(0, 50, 100).forEach { v ->
            drawContext.canvas.nativeCanvas.drawText("$v", g + (v / 100f) * w - 12f, size.height - 2f, txt)
            drawContext.canvas.nativeCanvas.drawText("$v", 0f, h - (v / 100f) * h + 8f, txt)
        }
    }
}

private fun milliers(n: Int) = "%,d".format(n).replace(',', ' ')

@Composable
private fun Kpi(valeur: String, libelle: String, couleur: Color, modifier: Modifier) {
    Column(modifier.ombreCarte(16.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valeur, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = couleur, maxLines = 1)
        Text(libelle.uppercase(), fontSize = 10.sp, color = Discret, letterSpacing = 0.8.sp)
    }
}

@Composable
private fun Legende(c: Color, t: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c))
        Text(" $t", fontSize = 11.sp, color = Discret, maxLines = 1)
    }
}

@Composable
private fun Chiffre(v: String, t: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(v, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(t, fontSize = 10.sp)
    }
}

@Composable
private fun Ligne(titre: String, l: LigneStat) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(titre, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("annoncé ${pct(l.annonce, 0)} → ", fontSize = 11.sp)
            Text(pct(l.reussite, 1), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = couleurProba(l.reussite ?: 0.0),
                modifier = Modifier.width(56.dp))
        }
        BarreProba(l.reussite ?: 0.0, couleur = couleurProba(l.reussite ?: 0.0), hauteur = 3.dp)
    }
}
