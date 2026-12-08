package com.kemalkefeli.dogalgaztakip.ui.fatura

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kemalkefeli.dogalgaztakip.ui.ortak.AltEkranIskeleti
import com.kemalkefeli.dogalgaztakip.ui.ortak.SayiAlani
import com.kemalkefeli.dogalgaztakip.ui.ortak.TarihAlani
import com.kemalkefeli.dogalgaztakip.ui.ortak.uygulamaViewModel

@Composable
fun FaturaEkleEkrani(onGeri: () -> Unit) {
    val vm = uygulamaViewModel { FaturaEkleViewModel(it.abonelikDeposu) }
    val f by vm.form.collectAsStateWithLifecycle()

    AltEkranIskeleti(baslik = "Fatura ekle", onGeri = onGeri) {
        Text(
            "Yalnız dönem tarihleri zorunlu. Ne kadar çok alan girerseniz tahmin o kadar iyi ayarlanır.",
            style = MaterialTheme.typography.bodyMedium,
        )
        TarihAlani("İlk okuma tarihi", f.baslangic, vm::baslangic)
        TarihAlani("Son okuma tarihi", f.bitis, vm::bitis)
        if (f.baslangic != null && f.bitis != null && !f.tarihlerGecerli) {
            Text(
                "Son okuma tarihi ilk okumadan sonra olmalı.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        FaturaAlani.entries.forEach { a ->
            SayiAlani(
                etiket = a.etiket,
                deger = f.degerler[a].orEmpty(),
                onDegisti = { vm.deger(a, it) },
                hata = a in f.hataliAlanlar,
            )
        }
        Button(
            onClick = { vm.kaydet(onGeri) },
            enabled = f.tarihlerGecerli && f.hataliAlanlar.isEmpty() && !f.kaydediliyor,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Kaydet") }
    }
}
