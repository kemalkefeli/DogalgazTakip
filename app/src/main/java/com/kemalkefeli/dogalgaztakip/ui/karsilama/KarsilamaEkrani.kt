package com.kemalkefeli.dogalgaztakip.ui.karsilama

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kemalkefeli.dogalgaztakip.domain.model.Iller
import com.kemalkefeli.dogalgaztakip.ui.ortak.SecimAlani
import com.kemalkefeli.dogalgaztakip.ui.ortak.uygulamaViewModel

/**
 * İlk açılış: yalnız il. Okuma günü faturalardan türetilir, ilk sayaç değeri istenmez;
 * kurulumdan sonra ana ekran "son gelen faturanı gir" diye yönlendirir.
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
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Doğalgaz Takip", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Kademe limiti il ve aya göre değişir. Hangi ildesiniz?",
                style = MaterialTheme.typography.bodyLarge,
            )
            SecimAlani(
                etiket = "İl",
                secili = d.il,
                secenekler = Iller.alfabetik,
                yazi = { it.ad },
                onSecildi = vm::ilSec,
            )
            if (d.il != null && !d.tarifeVar) {
                Text(
                    "Bu il için tarife verisi henüz yok; limit ve fiyatlar tarife dosyası güncellenince gelecek.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { vm.tamamla(onTamamlandi) },
                enabled = d.il != null && !d.kaydediliyor,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Başla") }
        }
    }
}
