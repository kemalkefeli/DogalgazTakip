package com.kemalkefeli.dogalgaztakip.ui.karsilama

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kemalkefeli.dogalgaztakip.domain.model.Iller
import com.kemalkefeli.dogalgaztakip.ui.ortak.SayiAlani
import com.kemalkefeli.dogalgaztakip.ui.ortak.SecimAlani
import com.kemalkefeli.dogalgaztakip.ui.ortak.TarihAlani
import com.kemalkefeli.dogalgaztakip.ui.ortak.uygulamaViewModel

private const val ADIM_SAYISI = 2

/**
 * İlk açılış: 1) il, dağıtım şirketi, okuma günü 2) ilk sayaç okuması.
 * Geçmiş faturalar sonradan Geçmiş sekmesinden eklenir.
 */
@Composable
fun KarsilamaEkrani(onTamamlandi: () -> Unit) {
    val vm = uygulamaViewModel { KarsilamaViewModel(it.abonelikDeposu, it.tarifeDeposu) }
    val d by vm.durum.collectAsStateWithLifecycle()

    Scaffold { ic ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(ic)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Doğalgaz Takip", style = MaterialTheme.typography.headlineMedium)
            LinearProgressIndicator(
                progress = { (d.adim + 1f) / ADIM_SAYISI },
                modifier = Modifier.fillMaxWidth(),
            )
            when (d.adim) {
                0 -> {
                    Text(
                        "Kademe limiti il ve aya göre değişir. Önce aboneliğinizi tanıyalım.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    SecimAlani(
                        etiket = "İl",
                        secili = d.il,
                        secenekler = Iller.alfabetik,
                        yazi = { it.ad },
                        onSecildi = vm::ilSec,
                    )
                    if (d.il != null) {
                        if (d.sirketler.isEmpty()) {
                            Text(
                                "Bu il için tarife verisi henüz yok; limit ve fiyatlar tarife dosyası güncellenince gelecek.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        } else {
                            SecimAlani(
                                etiket = "Dağıtım şirketi",
                                secili = d.sirket,
                                secenekler = d.sirketler,
                                yazi = { it.ad },
                                onSecildi = vm::sirketSec,
                            )
                        }
                    }
                    SayiAlani(
                        etiket = "Sayaç okuma günü (1–31)",
                        deger = d.okumaGunu,
                        onDegisti = vm::okumaGunu,
                        ondalikli = false,
                        destekMetni = "Faturadaki son okuma tarihinin günü, ör. 5",
                    )
                }
                else -> {
                    Text(
                        "İlk sayaç okumanızı girin. Siyah hanelerdeki m³ değeri yeterli; kırmızı ondalıkları da yazabilirsiniz.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    TarihAlani("Tarih", d.okumaTarihi, vm::okumaTarihi)
                    OutlinedTextField(
                        value = d.okumaSaati,
                        onValueChange = vm::okumaSaati,
                        label = { Text("Saat (SS:DD, isteğe bağlı)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SayiAlani(etiket = "Sayaç endeksi (m³)", deger = d.endeks, onDegisti = vm::endeks)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (d.adim > 0) OutlinedButton(onClick = vm::geri) { Text("Geri") }
                if (d.adim < ADIM_SAYISI - 1) {
                    Button(onClick = vm::ileri, enabled = d.ileriOlur) { Text("İleri") }
                } else {
                    Button(
                        onClick = { vm.tamamla(onTamamlandi) },
                        enabled = d.ileriOlur && !d.kaydediliyor,
                    ) { Text("Başla") }
                }
            }
        }
    }
}
