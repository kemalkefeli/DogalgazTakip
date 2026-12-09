package com.kemalkefeli.dogalgaztakip.ui.buay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kemalkefeli.dogalgaztakip.ui.ortak.Bicim
import com.kemalkefeli.dogalgaztakip.ui.ortak.uygulamaViewModel
import com.kemalkefeli.dogalgaztakip.ui.tema.DurumRenkleri
import java.time.format.TextStyle

/**
 * Ana ekran. Şimdilik ölçülen değerleri gösterir; ay sonu tahmini, günlük bütçe ve
 * fatura tahmini hesap motoru adımında, gösterişli göstergeler stil taslağından sonra gelecek.
 */
@Composable
fun BuAyEkrani(ic: PaddingValues, onBilgi: () -> Unit, onFaturaEkle: () -> Unit) {
    val vm = uygulamaViewModel { BuAyViewModel(it.abonelikDeposu, it.tarifeDeposu) }
    val d by vm.durum.collectAsStateWithLifecycle()

    val durum = d
    if (durum == null) {
        Box(Modifier.fillMaxSize().padding(ic), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(ic)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    durum.ay.month.getDisplayName(TextStyle.FULL, Bicim.tr) + " " + durum.ay.year,
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(durum.ilAdi, style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = onBilgi) { Icon(Icons.Outlined.Info, contentDescription = "Bilgi") }
        }

        if (!durum.faturaVar) IlkFaturaKarti(onFaturaEkle)

        LimitKarti(durum)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Dönem", style = MaterialTheme.typography.titleMedium)
                Satir("Dönem başı", durum.donemBasi?.let {
                    "${Bicim.tarih(it.tarih)} · ${Bicim.sayi(it.endeksM3, 3)} m³"
                } ?: "—")
                Satir("Son okuma", durum.sonOkuma?.let {
                    Bicim.tarih(it.tarih) + (it.saat?.let { s -> " " + Bicim.saat(s) } ?: "") +
                        " · ${Bicim.sayi(it.endeksM3, 3)} m³"
                } ?: "—")
                Satir("Tüketim", durum.tuketimM3?.let { Bicim.sayi(it) + " m³" } ?: "—")
                Satir("Günlük ortalama", durum.gunlukOrtalamaM3?.let { Bicim.sayi(it) + " m³/gün" } ?: "—")
                Satir("Dönemdeki okuma", durum.okumaSayisi.toString())
                Satir("Tahmini sonraki okuma", durum.tahminiSonrakiOkuma?.let { "~" + Bicim.tarih(it) } ?: "—")
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Ay sonu tahmini ve fatura", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Hesap motoru bir sonraki adımda eklenecek: dönem sonu tahmini, " +
                        "Kademe-1'de kalmak için günlük bütçe ve TL fatura tahmini.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** İlk açılıştan sonra: dönem başı ve okuma günü ilk faturadan öğrenilir. */
@Composable
private fun IlkFaturaKarti(onFaturaEkle: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Son gelen faturanı gir", style = MaterialTheme.typography.titleMedium)
            Text(
                "Dönem başını ve okuma tarihlerini faturandan öğreniyoruz. Sonra sayacı " +
                    "\"Okuma\" düğmesiyle istediğin zaman ekleyebilirsin.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onFaturaEkle) { Text("Fatura ekle") }
        }
    }
}

@Composable
private fun LimitKarti(d: BuAyDurumu) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Kademe limiti", style = MaterialTheme.typography.titleMedium)
            val limit = d.limitSm3
            val tuketim = d.tuketimM3
            if (limit == null) {
                Text(
                    "Bu ay için ${d.ilAdi} limiti tarife tablosunda yok.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                Text(
                    "${Bicim.sayi(limit)} Sm³",
                    style = MaterialTheme.typography.displaySmall,
                )
                if (tuketim != null) {
                    // Kaba gösterim: sayaç m³'ü ile limit Sm³'ü karşılaştırılıyor (düzeltme katsayısı yok).
                    val oran = tuketim / limit
                    LinearProgressIndicator(
                        progress = { oran.toFloat().coerceIn(0f, 1f) },
                        color = DurumRenkleri.oranIcin(oran),
                        modifier = Modifier.fillMaxWidth().height(10.dp),
                    )
                    Text(
                        "Dönemde ${Bicim.sayi(tuketim)} m³ · limitin ${Bicim.yuzde(oran)}'i " +
                            "(düzeltme katsayısı ve gün bölme hesaba katılmadan)",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun Satir(ad: String, deger: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(ad, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(deger, style = MaterialTheme.typography.bodyMedium)
    }
}
