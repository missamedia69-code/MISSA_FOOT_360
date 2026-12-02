package com.missa.foot360.ui

import androidx.compose.foundation.background
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.composed
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

// Charte « MISSA FOOT 360 » (spécification de design v1.0, §2) : fond bleu très clair, cartes blanches,
// bleu pour l'action, bleu nuit pour le texte. Les valeurs reprennent les tokens CSS des maquettes.
val Bleu = Color(0xFF1667E6)        // --blue : actions, liens, onglet actif
val BleuFonce = Color(0xFF0B4FC0)   // --blue-dark : départ du dégradé
val BleuClair = Color(0xFF3E8CFF)   // --blue-light : fin du dégradé
val BleuVif = BleuClair
val BleuNuit = Color(0xFF123C7C)
val BleuPale = Color(0xFFEAF1FD)    // --soft : fonds d'icônes, onglet actif
val Encre = Color(0xFF0B1B33)       // --navy : texte principal
val Discret = Color(0xFF6B7A90)     // --muted : texte secondaire
val Fond = Color(0xFFF2F6FC)        // --bg
val Bord = Color(0xFFE3EAF4)        // --line : séparateurs, pistes de barres
val Gris = Color(0xFFB9C6D8)
val Succes = Color(0xFF16A34A)      // --green
val SuccesFond = Color(0xFFE8F7EE)
val SuccesBord = Color(0xFFBBE7CB)
val Ambre = Color(0xFFB45309)       // --amber-text
val AmbreFond = Color(0xFFFFF4DE)
val AmbreBord = Color(0xFFFBD38D)
val Or = Ambre
val Rouge = Color(0xFFE5484D)       // --red
val Orange = Color(0xFFF59E0B)
val DegradeHero = androidx.compose.ui.graphics.Brush.linearGradient(listOf(BleuFonce, Bleu, BleuClair))
val DegradeBarre = androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(BleuFonce, BleuClair))

val couleurs = lightColorScheme(
    primary = Bleu, onPrimary = Color.White, primaryContainer = BleuPale, onPrimaryContainer = BleuNuit,
    secondary = Encre, onSecondary = Color.White, secondaryContainer = BleuPale, onSecondaryContainer = Bleu,
    background = Fond, onBackground = Encre,
    surface = Color.White, onSurface = Encre,
    surfaceVariant = Color(0xFFF5F8FD), onSurfaceVariant = Discret,
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFF5F8FD),
    surfaceContainerHighest = Color(0xFFEEF3FB), surfaceTint = Color.White,
    outline = Color(0xFFCBD7E8), outlineVariant = Bord, error = Rouge,
)

/** Ombre douce des cartes (§2.3 : 0 6px 18px rgba(15,40,90,.07)). */
fun Modifier.ombreCarte(rayon: Dp = 18.dp): Modifier = this.shadow(8.dp, RoundedCornerShape(rayon),
    ambientColor = Color(0x120F285A), spotColor = Color(0x260F285A))

/** Devise affichée pour les mises et les gains (réglable dans Profil → Réglages). */
var devise by androidx.compose.runtime.mutableStateOf("FCFA")

/** Petit titre de section en capitales bleues (« TABLEAU DE BORD »). */
@Composable
fun Surtitre(texte: String, couleur: Color = Bleu) {
    Text(texte.uppercase(), fontSize = 11.sp, color = couleur, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
}

/** Étiquette discrète : texte coloré sur fond très atténué, sans bordure (risque, statut). */
@Composable
fun Pastille(texte: String, couleur: Color = Discret, modifier: Modifier = Modifier, taille: TextUnit = 11.sp) {
    Text(texte, color = couleur, fontSize = taille, fontWeight = FontWeight.SemiBold, maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(6.dp)).background(couleur.copy(alpha = 0.10f))
            .padding(horizontal = 7.dp, vertical = 2.dp))
}

/** Grille de chiffres clés : libellé gris au-dessus, valeur en gras ; séparateurs fins, sans pastilles. */
@Composable
fun GrilleChiffres(chiffres: List<Pair<String, String>>, modifier: Modifier = Modifier, colonnes: Int = 2) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(couleurs.surface)
        .border(1.dp, Bord, RoundedCornerShape(14.dp))) {
        chiffres.chunked(colonnes).forEachIndexed { i, ligne ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Bord))
            Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
                (0 until colonnes).forEach { k ->
                    if (k > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(Bord))
                    val c = ligne.getOrNull(k)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 10.dp)) {
                        if (c != null) {
                            Text(c.first, fontSize = 11.sp, color = Discret, maxLines = 1)
                            Text(c.second, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** Sélecteur segmenté (1 / N / 2) : un seul bloc, cases séparées par un filet ; la case choisie se remplit de bleu. */
@Composable
fun Segments(options: List<Triple<String, Double?, Boolean>>, modifier: Modifier = Modifier, onClick: (Int) -> Unit) {
    val forme = RoundedCornerShape(12.dp)
    Row(modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min).clip(forme)
        .background(couleurs.surfaceVariant).border(1.dp, Bord, forme)) {
        options.forEachIndexed { i, (titre, p, sel) ->
            if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 8.dp).background(couleurs.outline.copy(alpha = 0.5f)))
            val fond by animateColorAsState(if (sel) Bleu else Color.Transparent, tween(220), label = "seg")
            val texte by animateColorAsState(if (sel) Color.White else couleurs.onSurface, tween(220), label = "segT")
            Column(Modifier.weight(1f).padding(3.dp).clip(RoundedCornerShape(9.dp)).background(fond)
                .clickable { onClick(i) }.padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(titre, fontSize = 11.sp, color = if (sel) texte.copy(alpha = 0.85f) else Discret, maxLines = 1)
                PourcentageAnime(p, taille = 15.sp, couleur = texte)
            }
        }
    }
}

/** Option compacte sur une ligne (« 1N  89 % ») : pilule fine, remplie de bleu quand elle est au ticket. */
@Composable
fun PuceOption(titre: String, proba: Double?, selectionne: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val fond by animateColorAsState(if (selectionne) Bleu else couleurs.surface, tween(220), label = "opt")
    val texte by animateColorAsState(if (selectionne) Color.White else couleurs.onSurface, tween(220), label = "optT")
    Row(modifier.height(34.dp).clip(RoundedCornerShape(50)).background(fond)
        .border(1.dp, if (selectionne) Bleu else Bord, RoundedCornerShape(50)).clickable(onClick = onClick)
        .padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(titre, fontSize = 12.sp, color = if (selectionne) texte else Discret, maxLines = 1)
        Spacer(Modifier.width(6.dp))
        PourcentageAnime(proba, taille = 12.sp, couleur = texte)
    }
}

/** Puce d'information « Libellé valeur » (en-tête de la fiche match). */
@Composable
fun PuceInfo(titre: String, valeur: String) {
    Row(Modifier.clip(RoundedCornerShape(8.dp)).background(couleurs.surfaceContainerHighest)
        .border(1.dp, Bord, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
        Text("$titre ", fontSize = 11.sp, color = Discret)
        Text(valeur, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

/** Carte blanche (§3.3) : rayon 18, ombre douce ; « accent » ajoute un filet bleu, « hero » le dégradé bleu (texte blanc). */
@Composable
fun Carte(modifier: Modifier = Modifier, accent: Boolean = false, hero: Boolean = false, onClick: (() -> Unit)? = null,
          content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val forme = RoundedCornerShape(18.dp)
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val presse by interaction.collectIsPressedAsState()
    val echelle by animateFloatAsState(if (presse) 0.98f else 1f, spring(dampingRatio = 0.6f, stiffness = 600f), label = "presse")
    Column(modifier.graphicsLayer { scaleX = echelle; scaleY = echelle }.fillMaxWidth().ombreCarte().clip(forme)
        .background(if (hero) DegradeHero else androidx.compose.ui.graphics.SolidColor(Color.White))
        .let { if (accent && !hero) it.border(1.dp, Bleu.copy(alpha = 0.18f), forme) else it }
        .let { if (onClick != null) it.clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onClick) else it },
        content = content)
}

/** Libellé de section en capitales espacées (« ACCÈS RAPIDE »). */
@Composable
fun LibelleSection(texte: String, modifier: Modifier = Modifier) {
    Text(texte.uppercase(), modifier, fontSize = 12.sp, color = Discret, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
}

/** Badge pilule de statut (§3.4) : icône + texte, fond et bordure assortis. */
@Composable
fun BadgeStatut(texte: String, couleur: Color, fond: Color, bord: Color, icone: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    Row(Modifier.clip(RoundedCornerShape(50)).background(fond).border(1.dp, bord, RoundedCornerShape(50))
        .padding(horizontal = 9.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icone != null) { androidx.compose.material3.Icon(icone, null, tint = couleur, modifier = Modifier.size(13.dp)); Spacer(Modifier.width(4.dp)) }
        Text(texte, color = couleur, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Barre de progression (§3.5) : piste claire, remplissage en dégradé bleu, rouge sous 20 %. */
@Composable
fun BarreProgression(p: Double, modifier: Modifier = Modifier, hauteur: Dp = 8.dp) {
    val v by animateFloatAsState(p.toFloat().coerceIn(0f, 1f), tween(600, easing = FastOutSlowInEasing), label = "prog")
    Box(modifier.fillMaxWidth().height(hauteur).clip(RoundedCornerShape(50)).background(Bord)) {
        Box(Modifier.fillMaxWidth(v).height(hauteur).clip(RoundedCornerShape(50))
            .background(if (p < 0.2) androidx.compose.ui.graphics.SolidColor(Rouge) else DegradeBarre))
    }
}

/** Apparition animée (fondu + légère montée), décalée selon la position dans la liste. */
fun Modifier.apparition(rang: Int = 0): Modifier = composed {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay((rang.coerceIn(0, 8) * 45).toLong())
        a.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
    }
    graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 36f }
}

/** Nombre qui défile de 0 jusqu'à sa valeur (indicateurs). */
@Composable
fun NombreAnime(cible: Int, suffixe: String = "", taille: TextUnit = 20.sp, couleur: Color = Bleu) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(cible) { a.animateTo(cible.toFloat(), tween(900, easing = FastOutSlowInEasing)) }
    Text("${a.value.toInt()}$suffixe", fontSize = taille, fontWeight = FontWeight.Bold, color = couleur, maxLines = 1)
}

/** Point lumineux qui pulse (« en ligne »). */
@Composable
fun PointPulse(couleur: Color = Bleu) {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "pulse")
    val a by t.animateFloat(0.35f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(900),
        androidx.compose.animation.core.RepeatMode.Reverse), label = "pulseA")
    Box(Modifier.size(8.dp).graphicsLayer { alpha = a }.clip(androidx.compose.foundation.shape.CircleShape).background(couleur))
}

/** Bloc gris animé (effet « chargement ») pour les écrans pendant le téléchargement. */
@Composable
fun Squelette(modifier: Modifier) {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "squelette")
    val x by t.animateFloat(-1f, 2f, androidx.compose.animation.core.infiniteRepeatable(tween(1300)), label = "x")
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(
        androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(couleurs.surfaceContainer, couleurs.surfaceContainerHighest, couleurs.surfaceContainer),
            start = androidx.compose.ui.geometry.Offset(x * 600f, 0f), end = androidx.compose.ui.geometry.Offset(x * 600f + 600f, 0f))))
}

@Composable
fun ListeSquelette() {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Squelette(Modifier.fillMaxWidth().height(150.dp))
        repeat(5) { Squelette(Modifier.fillMaxWidth().height(88.dp)) }
    }
}

private val TEINTES = listOf(0xFF1556E0, 0xFF15A34A, 0xFFC08400, 0xFFDC2626, 0xFF7C3AED, 0xFF0E9AA7, 0xFFE8710F, 0xFFDB2777)

/** Logo de l'équipe ; à défaut, écusson aux initiales dans une couleur propre à l'équipe. */
@Composable
fun LogoEquipe(nom: String, url: String?, taille: Dp = 22.dp) {
    val couleur = Color(TEINTES[(nom.hashCode() and 0x7fffffff) % TEINTES.size])
    val initiales = nom.split(' ', '-', '.').filter { it.isNotBlank() && it.first().isLetter() }
        .let { m -> if (m.size >= 2) "${m[0][0]}${m[1][0]}" else nom.take(2) }.uppercase()
    Box(Modifier.size(taille), contentAlignment = Alignment.Center) {
        var echec by remember(url) { mutableStateOf(url.isNullOrBlank()) }
        if (echec) {
            Box(Modifier.size(taille).clip(androidx.compose.foundation.shape.CircleShape)
                .background(couleur.copy(alpha = 0.18f)).border(1.dp, couleur.copy(alpha = 0.6f), androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center) {
                Text(initiales, color = couleur, fontWeight = FontWeight.Bold, fontSize = (taille.value * 0.38f).sp, maxLines = 1)
            }
        } else {
            coil3.compose.AsyncImage(model = url, contentDescription = nom, modifier = Modifier.size(taille),
                onState = { if (it is coil3.compose.AsyncImagePainter.State.Error) echec = true })
        }
    }
}

@Composable
fun MissaTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = couleurs,
    shapes = androidx.compose.material3.Shapes(extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(13.dp),
        medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(18.dp), extraLarge = RoundedCornerShape(24.dp)),
    content = content)

/** Puce de filtre (dates, types de paris, devise) : pilule blanche bordée ; active = fond bleu pâle, texte bleu gras. */
@Composable
fun PuceFiltre(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit, modifier: Modifier = Modifier) {
    val fond by animateColorAsState(if (selected) BleuPale else Color.White, tween(200), label = "puce")
    Box(modifier.height(38.dp).clip(RoundedCornerShape(50)).background(fond)
        .border(1.dp, if (selected) Bleu.copy(alpha = 0.35f) else Bord, RoundedCornerShape(50))
        .clickable(onClick = onClick).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides if (selected) Bleu else Encre,
            androidx.compose.material3.LocalTextStyle provides androidx.compose.ui.text.TextStyle(
                fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)) { label() }
    }
}

/** Onglets en pilules dans une carte blanche (§4.3) ; défilent si besoin. */
@Composable
fun OngletsPilules(titres: List<String>, actif: Int, modifier: Modifier = Modifier, onClick: (Int) -> Unit) {
    Row(modifier.fillMaxWidth().ombreCarte(16.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
        .horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        titres.forEachIndexed { i, titre ->
            val a = actif == i
            Text(titre, fontSize = 14.sp, fontWeight = if (a) FontWeight.Bold else FontWeight.Normal,
                color = if (a) Bleu else Discret, maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (a) BleuPale else Color.Transparent)
                    .clickable { onClick(i) }.padding(horizontal = 14.dp, vertical = 10.dp))
        }
    }
}

/** En-tête d'écran : sur-titre bleu, titre 21 gras, texte d'introduction gris. */
@Composable
fun EnTeteEcran(surtitre: String?, titre: String, intro: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (surtitre != null) Surtitre(surtitre, Bleu)
        Text(titre, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Encre)
        if (intro != null) Text(intro, fontSize = 13.sp, color = Discret, lineHeight = 19.sp)
    }
}

/** Encart d'information coloré (calibration, avertissement, hors ligne). */
@Composable
fun Encart(texte: String, couleur: Color, fond: Color, bord: Color, icone: androidx.compose.ui.graphics.vector.ImageVector? = null,
           modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(fond).border(1.dp, bord, RoundedCornerShape(14.dp))
        .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icone != null) { androidx.compose.material3.Icon(icone, null, tint = couleur, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)) }
        Text(texte, fontSize = 12.sp, color = couleur, lineHeight = 17.sp)
    }
}

fun pct(p: Double?, dec: Int = 1): String =
    if (p == null) "—" else String.format(Locale.FRANCE, "%.${dec}f %%", p * 100)

fun cote(c: Double?): String = if (c == null) "—" else String.format(Locale.FRANCE, "%.2f", c)

fun montant(v: Double): String = String.format(Locale.FRANCE, "%,.0f", v).replace('\u202F', ' ').replace('\u00A0', ' ') +
    (if (devise.isNotEmpty()) " $devise" else "")

fun signe(v: Double?): String = if (v == null) "—" else String.format(Locale.FRANCE, "%+.1f %%", v * 100)

@Composable
fun Badge(texte: String, fond: Color, couleurTexte: Color = Color.White) {
    Text(
        texte, color = couleurTexte, fontSize = 11.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(fond)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/** Pourcentage animé : la valeur « défile » jusqu'à la nouvelle valeur quand elle change. */
@Composable
fun PourcentageAnime(
    p: Double?, modifier: Modifier = Modifier, dec: Int = 0, taille: TextUnit = 14.sp,
    couleur: Color = MaterialTheme.colorScheme.onSurface, gras: Boolean = true,
    alignement: TextAlign? = null,
) {
    if (p == null) { Text("—", modifier, fontSize = taille, color = couleur, textAlign = alignement); return }
    val v by animateFloatAsState(p.toFloat(), tween(450, easing = FastOutSlowInEasing), label = "pct")
    Text(pct(v.toDouble(), dec), modifier, fontSize = taille, color = couleur,
        fontWeight = if (gras) FontWeight.Bold else FontWeight.Normal, textAlign = alignement)
}

/** Couleur selon la probabilité : vert (Succes) ≥ 50 %, or ≥ 20 %, rouge en dessous. */
fun couleurProba(p: Double): Color = if (p >= 0.5) Succes else if (p >= 0.2) Or else Rouge

/** Tuile de sélection compacte (libellé + probabilité) ; surlignée si elle est dans le ticket. */
@Composable
fun BoutonSelection(
    titre: String, proba: Double?, selectionne: Boolean, modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val fond by animateColorAsState(if (selectionne) Bleu else Color.White, tween(250), label = "fond")
    val texte by animateColorAsState(if (selectionne) Color.White else MaterialTheme.colorScheme.onSurface,
        tween(250), label = "texte")
    val echelle by animateFloatAsState(if (selectionne) 1.04f else 1f, spring(dampingRatio = 0.5f), label = "echelle")
    Column(
        modifier.graphicsLayer { scaleX = echelle; scaleY = echelle }
            .clip(RoundedCornerShape(12.dp)).background(fond)
            .border(1.dp, if (selectionne) Bleu else Bord, RoundedCornerShape(12.dp)).clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(titre, color = texte, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        PourcentageAnime(proba, taille = 13.sp, couleur = texte)
    }
}

/** Petit bouton « + Ajouter » / « ✓ Ajouté » (bleu bordé, plein quand la sélection est au ticket). */
@Composable
fun BoutonAjouter(dans: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val fond by animateColorAsState(if (dans) Bleu else BleuPale, tween(250), label = "fondAjout")
    val forme = RoundedCornerShape(50)
    val c = if (dans) Color.White else Bleu
    Row(modifier.clip(forme).background(fond).clickable(onClick = onClick).padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        androidx.compose.material3.Icon(if (dans) androidx.compose.material.icons.Icons.Default.Check else androidx.compose.material.icons.Icons.Default.Add, null, tint = c, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(if (dans) "Ajouté" else "Ajouter", color = c, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

/** Grande tuile de sélection (fiche match) : bordure, « + » et état sélectionné bien visibles. */
@Composable
fun TuileChoix(titre: String, proba: Double?, selectionne: Boolean, modifier: Modifier = Modifier,
               sousTitre: String? = null, onClick: () -> Unit) {
    val fond by animateColorAsState(if (selectionne) Bleu else Color.White, tween(250), label = "tFond")
    val texte by animateColorAsState(if (selectionne) Color.White else couleurs.onSurface, tween(250), label = "tTexte")
    val echelle by animateFloatAsState(if (selectionne) 1.03f else 1f, spring(dampingRatio = 0.5f), label = "tEch")
    Box(modifier.graphicsLayer { scaleX = echelle; scaleY = echelle }.ombreCarte(14.dp).clip(RoundedCornerShape(14.dp)).background(fond)
        .border(1.dp, if (selectionne) Bleu else Bord, RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            PourcentageAnime(proba, taille = 22.sp, couleur = if (selectionne) texte else couleurProba(proba ?: 0.0))
            Text(titre, color = texte, fontSize = 11.sp, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
            if (sousTitre != null) Text(sousTitre, color = texte.copy(alpha = 0.7f), fontSize = 10.sp, maxLines = 1)
        }
        androidx.compose.material3.Icon(if (selectionne) androidx.compose.material.icons.Icons.Default.Check else androidx.compose.material.icons.Icons.Default.Add, null, tint = if (selectionne) texte else Bleu,
            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(16.dp))
    }
}

/** Petit carré « + » / « ✓ » en bout de ligne : signale qu'une ligne s'ajoute au ticket. */
@Composable
fun SigneAjout(selectionne: Boolean) {
    Box(Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(if (selectionne) Bleu else BleuPale),
        contentAlignment = Alignment.Center) {
        androidx.compose.material3.Icon(if (selectionne) androidx.compose.material.icons.Icons.Default.Check else androidx.compose.material.icons.Icons.Default.Add, null,
            tint = if (selectionne) Color.White else Bleu, modifier = Modifier.size(17.dp))
    }
}

/** Barre de probabilité animée. */
@Composable
fun BarreProba(p: Double, modifier: Modifier = Modifier, couleur: Color = Bleu, hauteur: Dp = 4.dp) {
    val v by animateFloatAsState(p.toFloat().coerceIn(0f, 1f), tween(450, easing = FastOutSlowInEasing), label = "barre")
    val c by animateColorAsState(couleur, tween(300), label = "couleur")
    Box(modifier.fillMaxWidth().height(hauteur).clip(RoundedCornerShape(hauteur / 2))
        .background(Bord)) {
        Box(Modifier.fillMaxWidth(v).height(hauteur).clip(RoundedCornerShape(hauteur / 2)).background(c))
    }
}

/** Avertissement permanent (§3.6), au-dessus de la navigation sur chaque écran. */
@Composable
fun BandeauJeuResponsable(texte: String) {
    Row(Modifier.fillMaxWidth().background(Fond).padding(horizontal = 14.dp, vertical = 6.dp)
        .clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF8E1))
        .border(1.dp, Color(0xFFFBE7A1), RoundedCornerShape(12.dp)).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.WarningAmber, null,
            tint = Color(0xFF8A6D1A), modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(texte, color = Color(0xFF8A6D1A), fontSize = 11.sp, maxLines = 1)
    }
}

/** Champs de saisie : fond blanc, filet clair, bleu au focus. */
@Composable
fun champCouleurs() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
    unfocusedBorderColor = Bord, focusedBorderColor = Bleu, unfocusedPlaceholderColor = Discret, focusedPlaceholderColor = Discret)
