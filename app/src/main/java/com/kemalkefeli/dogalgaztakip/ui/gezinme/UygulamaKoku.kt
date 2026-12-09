package com.kemalkefeli.dogalgaztakip.ui.gezinme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kemalkefeli.dogalgaztakip.DogalgazApp
import com.kemalkefeli.dogalgaztakip.ui.ayarlar.AyarlarEkrani
import com.kemalkefeli.dogalgaztakip.ui.bilgi.BilgiEkrani
import com.kemalkefeli.dogalgaztakip.ui.buay.BuAyEkrani
import com.kemalkefeli.dogalgaztakip.ui.fatura.FaturaEkleEkrani
import com.kemalkefeli.dogalgaztakip.ui.gecmis.GecmisEkrani
import com.kemalkefeli.dogalgaztakip.ui.karsilama.KarsilamaEkrani
import com.kemalkefeli.dogalgaztakip.ui.okuma.OkumaEkleEkrani
import kotlinx.coroutines.flow.map
import kotlin.reflect.KClass

private data class Sekme(val rota: Any, val sinif: KClass<*>, val ad: String, val ikon: ImageVector)

private val sekmeler = listOf(
    Sekme(BuAyRota, BuAyRota::class, "Bu ay", Icons.Default.Home),
    Sekme(GecmisRota, GecmisRota::class, "Geçmiş", Icons.AutoMirrored.Filled.List),
    Sekme(AyarlarRota, AyarlarRota::class, "Ayarlar", Icons.Default.Settings),
)

/** Abonelik yoksa karşılama akışı, varsa alt gezinmeli üç sekme. */
@Composable
fun UygulamaKoku() {
    val depo = (LocalContext.current.applicationContext as DogalgazApp).kapsayici.abonelikDeposu
    val akis = remember(depo) { depo.abonelik.map { it != null } }
    // null = yükleniyor
    val kurulumVar: Boolean? by akis.collectAsStateWithLifecycle(initialValue = null)

    // Başlangıç ekranı yalnız ilk açılışta belirlenir; karşılama bitince gezinme kendisi geçer.
    var baslangic by remember { mutableStateOf<Any?>(null) }
    LaunchedEffect(kurulumVar) {
        val k = kurulumVar
        if (baslangic == null && k != null) baslangic = if (k) BuAyRota else KarsilamaRota
    }

    val b = baslangic
    if (b == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        AnaGezinme(baslangic = b)
    }
}

@Composable
private fun AnaGezinme(baslangic: Any) {
    val nav = rememberNavController()
    val girdi by nav.currentBackStackEntryAsState()
    val hedef = girdi?.destination
    val sekmede = sekmeler.any { s -> hedef?.hierarchy?.any { it.hasRoute(s.sinif) } == true }

    Scaffold(
        bottomBar = {
            if (sekmede) {
                NavigationBar {
                    sekmeler.forEach { s ->
                        NavigationBarItem(
                            selected = hedef?.hierarchy?.any { it.hasRoute(s.sinif) } == true,
                            onClick = {
                                nav.navigate(s.rota) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(s.ikon, contentDescription = null) },
                            label = { Text(s.ad) },
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (sekmede) {
                ExtendedFloatingActionButton(
                    onClick = { nav.navigate(OkumaEkleRota) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Okuma") },
                )
            }
        },
    ) { ic ->
        NavHost(
            navController = nav,
            startDestination = baslangic,
        ) {
            composable<KarsilamaRota> {
                KarsilamaEkrani(onTamamlandi = {
                    nav.navigate(BuAyRota) { popUpTo<KarsilamaRota> { inclusive = true } }
                })
            }
            composable<BuAyRota> {
                BuAyEkrani(
                    ic,
                    onBilgi = { nav.navigate(BilgiRota) },
                    onFaturaEkle = { nav.navigate(FaturaEkleRota) },
                )
            }
            composable<GecmisRota> { GecmisEkrani(ic, onFaturaEkle = { nav.navigate(FaturaEkleRota) }) }
            composable<AyarlarRota> { AyarlarEkrani(ic, onBilgi = { nav.navigate(BilgiRota) }) }
            composable<OkumaEkleRota> { OkumaEkleEkrani(onGeri = { nav.popBackStack() }) }
            composable<FaturaEkleRota> { FaturaEkleEkrani(onGeri = { nav.popBackStack() }) }
            composable<BilgiRota> { BilgiEkrani(onGeri = { nav.popBackStack() }) }
        }
    }
}
