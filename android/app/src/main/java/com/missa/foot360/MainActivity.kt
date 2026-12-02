package com.missa.foot360

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.BadgedBox
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.missa.foot360.ui.EcranAccueil
import com.missa.foot360.ui.EcranStats
import com.missa.foot360.ui.EcranProfil
import com.missa.foot360.ui.EcranTicketsSpeciaux
import com.missa.foot360.ui.EcranContact
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.missa.foot360.ui.AppViewModel
import com.missa.foot360.ui.BandeauJeuResponsable
import com.missa.foot360.ui.BarreCombi
import com.missa.foot360.ui.EcranAssistant
import com.missa.foot360.ui.EcranCombi
import com.missa.foot360.ui.EcranConseils
import com.missa.foot360.ui.EcranDetail
import com.missa.foot360.ui.EcranExperts
import com.missa.foot360.ui.EcranMatchs
import com.missa.foot360.ui.EcranReglages
import com.missa.foot360.ui.MissaTheme
import com.missa.foot360.ui.Bleu
import com.missa.foot360.ui.Discret

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.missa.foot360.data.Verification.programmer(applicationContext)
        setContent { MissaTheme { Application(vm) } }
    }
}

private val ONGLETS = listOf(
    Triple("accueil", "Accueil", Icons.Outlined.Home),
    Triple("matchs", "Analyses", Icons.Outlined.SportsSoccer),
    Triple("combi", "Ticket", Icons.Outlined.ConfirmationNumber),
    Triple("stats", "Stats", Icons.Outlined.BarChart),
    Triple("profil", "Profil", Icons.Outlined.Person),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Application(vm: AppViewModel) {
    val etat by vm.etat.collectAsState()
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    var majeur by remember { mutableStateOf(vm.depot.majeurConfirme) }

    // Notifications « ticket gagné / perdu » : autorisation demandée dès le premier ticket enregistré.
    val demandeNotif = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(etat.tickets.size) {
        if (etat.tickets.isNotEmpty() && android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED && !vm.depot.notifDemandee) {
            vm.depot.notifDemandee = true
            demandeNotif.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (!majeur) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Réservé aux majeurs") },
            text = { Text("MISSA FOOT 360 fournit des probabilités statistiques, pas des certitudes. " +
                "Les paris sportifs comportent des risques (endettement, dépendance). " +
                "Confirmez-vous avoir 18 ans ou plus ?") },
            confirmButton = { TextButton({ vm.depot.majeurConfirme = true; majeur = true }) { Text("J'ai 18 ans ou plus") } },
        )
    }

    val snack = remember { SnackbarHostState() }
    // Retour tactile à chaque ajout ou retrait d'une sélection
    val haptique = androidx.compose.ui.platform.LocalHapticFeedback.current
    var tailleTicket by remember { mutableStateOf(etat.combi.size) }
    LaunchedEffect(etat.combi.size) {
        if (etat.combi.size != tailleTicket) haptique.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
        tailleTicket = etat.combi.size
    }
    LaunchedEffect(etat.message) {
        etat.message?.let { m -> vm.messageVu(); kotlinx.coroutines.withTimeoutOrNull(if (m.length < 60) 1800L else 3500L) { snack.showSnackbar(m, duration = SnackbarDuration.Indefinite) } }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(snack) { d ->
                androidx.compose.material3.Snackbar(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                    containerColor = com.missa.foot360.ui.Encre, contentColor = androidx.compose.ui.graphics.Color.White,
                ) {
                    androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, null, tint = com.missa.foot360.ui.Succes, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(d.visuals.message, fontSize = 13.sp, maxLines = 2)
                    }
                }
            }
        },
        topBar = {
            // App bar (§3.1) : blanche, filet bas, logo + wordmark + sous-titre, boutons carrés bleu pâle
            val bouton = Modifier.padding(start = 6.dp).size(38.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(11.dp)).background(com.missa.foot360.ui.BleuPale)
            Column(Modifier.background(androidx.compose.ui.graphics.Color.White).statusBarsPadding()) {
                androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    if (route != null && ONGLETS.none { it.first == route }) {
                        Box(bouton.padding(start = 0.dp).clickable { nav.popBackStack() }, contentAlignment = androidx.compose.ui.Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Retour", tint = Bleu)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    androidx.compose.foundation.Image(
                        androidx.compose.ui.res.painterResource(R.drawable.logo), "MISSA FOOT 360",
                        modifier = Modifier.height(38.dp).padding(end = 8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(androidx.compose.ui.text.buildAnnotatedString {
                            append("MISSA FOOT ")
                            pushStyle(androidx.compose.ui.text.SpanStyle(color = Bleu)); append("360"); pop()
                        }, fontWeight = FontWeight.ExtraBold, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            fontSize = 18.sp, color = com.missa.foot360.ui.Encre, maxLines = 1)
                        Text("ANALYSE FOOTBALL INTELLIGENTE", fontSize = 8.sp, color = Discret, letterSpacing = 2.sp, maxLines = 1)
                    }
                    // Bouton « Actualiser » : l'icône tourne pendant le téléchargement
                    val rotation = rememberInfiniteTransition(label = "rotation")
                    val angle by rotation.animateFloat(0f, 360f,
                        infiniteRepeatable(tween(900, easing = LinearEasing)), label = "angle")
                    Box(bouton.clickable { vm.actualiser() }, contentAlignment = androidx.compose.ui.Alignment.Center) {
                        Icon(Icons.Default.Refresh, "Actualiser", tint = Bleu, modifier = Modifier.size(20.dp)
                            .let { if (etat.actualisation) it.graphicsLayer { rotationZ = angle } else it })
                    }
                    Box(bouton.clickable { if (route != "reglages") nav.navigate("reglages") }, contentAlignment = androidx.compose.ui.Alignment.Center) {
                        Icon(Icons.Outlined.Settings, "Réglages", tint = Bleu, modifier = Modifier.size(20.dp))
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(com.missa.foot360.ui.Bord))
            }
        },
        bottomBar = {
            Column {
                AnimatedVisibility(
                    visible = route != "combi" && etat.resultat != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) { BarreCombi(etat) { nav.navigate("combi") } }
                BandeauJeuResponsable("Probabilités, pas certitudes. 18+. Jouez avec modération.")
                Box(Modifier.fillMaxWidth().height(1.dp).background(com.missa.foot360.ui.Bord))
                NavigationBar(containerColor = androidx.compose.ui.graphics.Color.White, tonalElevation = 0.dp) {
                    ONGLETS.forEach { (r, titre, icone) ->
                        NavigationBarItem(
                            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                selectedIconColor = Bleu, selectedTextColor = Bleu, indicatorColor = com.missa.foot360.ui.BleuPale,
                                unselectedIconColor = Discret, unselectedTextColor = Discret),
                            selected = route == r,
                            onClick = { allerA(nav, r) },
                            icon = {
                                if (r == "combi" && etat.combi.isNotEmpty()) {
                                    // la pastille rebondit à chaque ajout ou retrait
                                    val rebond = remember { androidx.compose.animation.core.Animatable(1f) }
                                    LaunchedEffect(etat.combi.size) {
                                        rebond.snapTo(1.5f); rebond.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.35f))
                                    }
                                    BadgedBox(badge = { androidx.compose.material3.Badge(containerColor = com.missa.foot360.ui.Rouge, modifier = Modifier.graphicsLayer { scaleX = rebond.value; scaleY = rebond.value }) {
                                        Text("${etat.combi.size}") } }) { Icon(icone, titre) }
                                }
                                else Icon(icone, titre)
                            },
                            label = { Text(titre, fontSize = 11.sp, fontWeight = if (route == r) FontWeight.Bold else FontWeight.Normal) },
                        )
                    }
                }
            }
        },
    ) { marges ->
        val aller: (String) -> Unit = { r -> if (ONGLETS.any { it.first == r }) allerA(nav, r) else nav.navigate(r) }
        NavHost(nav, startDestination = "accueil", modifier = Modifier.padding(marges),
            enterTransition = { fadeIn(tween(260)) + androidx.compose.animation.slideInHorizontally(tween(260)) { it / 14 } },
            exitTransition = { fadeOut(tween(180)) },
            popEnterTransition = { fadeIn(tween(260)) },
            popExitTransition = { fadeOut(tween(180)) + androidx.compose.animation.slideOutHorizontally(tween(220)) { it / 14 } }) {
            composable("accueil") { EcranAccueil(etat, vm, { nav.navigate("match/$it") }, aller) }
            composable("matchs") { EcranMatchs(etat, vm) { nav.navigate("match/$it") } }
            composable("assistant") { EcranAssistant(etat, vm) { allerA(nav, "combi") } }
            composable("conseils") { EcranConseils(etat, vm) { nav.navigate("match/$it") } }
            composable("stats") { EcranStats(etat, aller) }
            composable("profil") { EcranProfil(etat, vm, aller) }
            composable("experts") { EcranExperts(etat) }
            composable("reglages") { EcranReglages(vm, etat) }
            composable("speciaux") { EcranTicketsSpeciaux(etat, vm) }
            composable("contact") { EcranContact(etat) }
            composable("combi") { EcranCombi(etat, vm, aller) }
            composable("match/{id}") { e -> EcranDetail(etat.matchs[e.arguments?.getString("id")], etat, vm) }
        }
    }
}

private fun allerA(nav: NavHostController, route: String) {
    if (route == "accueil") {
        nav.popBackStack("accueil", inclusive = false)  // retour direct à l'accueil
    } else {
        nav.navigate(route) {
            popUpTo("accueil")
            launchSingleTop = true
        }
    }
}
