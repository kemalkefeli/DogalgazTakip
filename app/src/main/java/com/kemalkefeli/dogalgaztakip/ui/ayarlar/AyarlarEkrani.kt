package com.kemalkefeli.dogalgaztakip.ui.ayarlar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kemalkefeli.dogalgaztakip.domain.model.Iller
import com.kemalkefeli.dogalgaztakip.ui.ortak.Bicim
import com.kemalkefeli.dogalgaztakip.ui.ortak.SayiAlani
import com.kemalkefeli.dogalgaztakip.ui.ortak.SecimAlani
import com.kemalkefeli.dogalgaztakip.ui.ortak.uygulamaViewModel

@Composable
fun AyarlarEkrani(ic: PaddingValues, onBilgi: () -> Unit) {
    val vm = uygulamaViewModel { AyarlarViewModel(it.abonelikDeposu, it.ayarlarDeposu, it.tarifeDeposu) }
    val d by vm.durum.collectAsStateWithLifecycle()

    val durum = d
    if (durum == null) {
        Box(Modifier.fillMaxSize().padding(ic), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val a = durum.abonelik
    val sirketler = durum.tarife.sirketler(a.ilKodu)

    Column(
        Modifier
            .fillMaxSize()
            .padding(ic)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Ayarlar", style = MaterialTheme.typography.headlineMedium)

        Text("Abonelik", style = MaterialTheme.typography.titleMedium)
        SecimAlani(
            etiket = "İl",
            secili = Iller.bul(a.ilKodu),
            secenekler = Iller.alfabetik,
            yazi = { it.ad },
            onSecildi = { vm.ilSec(it, durum.tarife.sirketler(it.kod)) },
        )
        if (sirketler.isNotEmpty()) {
            SecimAlani(
                etiket = "Dağıtım şirketi",
                secili = sirketler.find { it.id == a.dagitimSirketiId },
                secenekler = sirketler,
                yazi = { it.ad },
                onSecildi = vm::sirketSec,
            )
        }
        // Metin alanları her tuşta kaydeder; geçersiz değer yok sayılır.
        var gun by remember(a.id) { mutableStateOf(a.okumaGunu.toString()) }
        SayiAlani(
            etiket = "Sayaç okuma günü (1–31)",
            deger = gun,
            onDegisti = { yeni ->
                gun = yeni.filter(Char::isDigit).take(2)
                gun.toIntOrNull()?.takeIf { it in 1..31 }?.let(vm::okumaGunu)
            },
            ondalikli = false,
        )
        var fiyat by remember(a.id) { mutableStateOf(a.birimFiyatOverrideTLm3?.let { Bicim.sayi(it, 4) }.orEmpty()) }
        SayiAlani(
            etiket = "Birim fiyat (TL/m³, isteğe bağlı)",
            deger = fiyat,
            onDegisti = { yeni ->
                fiyat = yeni
                if (yeni.isBlank()) vm.birimFiyat(null) else Bicim.sayiCoz(yeni)?.let(vm::birimFiyat)
            },
            destekMetni = "Boş bırakılırsa dağıtım şirketinin tarifesi kullanılır.",
        )

        HorizontalDivider()
        Text("Bildirimler", style = MaterialTheme.typography.titleMedium)
        ListItem(
            headlineContent = { Text("Okuma hatırlatıcısı ve limit uyarısı") },
            supportingContent = { Text("Bildirimler sonraki bir adımda çalışmaya başlayacak.") },
            trailingContent = {
                Switch(checked = durum.ayarlar.bildirimAcik, onCheckedChange = vm::bildirimAcik)
            },
        )
        var esik by remember { mutableStateOf(durum.ayarlar.uyariEsigiYuzde.toString()) }
        SayiAlani(
            etiket = "Uyarı eşiği (limitin %'si)",
            deger = esik,
            onDegisti = { yeni ->
                esik = yeni.filter(Char::isDigit).take(3)
                esik.toIntOrNull()?.takeIf { it in 50..100 }?.let(vm::uyariEsigi)
            },
            ondalikli = false,
        )
        var aralik by remember { mutableStateOf(durum.ayarlar.hatirlatmaAraligiGun.toString()) }
        SayiAlani(
            etiket = "Hatırlatma aralığı (gün)",
            deger = aralik,
            onDegisti = { yeni ->
                aralik = yeni.filter(Char::isDigit).take(2)
                aralik.toIntOrNull()?.takeIf { it in 1..31 }?.let(vm::hatirlatmaAraligi)
            },
            ondalikli = false,
        )

        HorizontalDivider()
        Text("Tarife tablosu", style = MaterialTheme.typography.titleMedium)
        Text(
            "Sürüm ${durum.tarife.version} · yürürlük ${durum.tarife.yururlukTarihi} (uygulamaya gömülü). " +
                "Uzaktan güncelleme sonraki adımda.",
            style = MaterialTheme.typography.bodyMedium,
        )

        HorizontalDivider()
        TextButton(onClick = onBilgi) { Text("Kademeli tarife nasıl işler?") }
        Text(
            "CSV dışa aktarma sonraki adımda.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
