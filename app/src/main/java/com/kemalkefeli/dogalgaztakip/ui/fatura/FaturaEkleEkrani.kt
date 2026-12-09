package com.kemalkefeli.dogalgaztakip.ui.fatura

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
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
            "Kademe-2'ye geçip geçmediğinizi hesaplamak için bu alanlar yeterli.",
            style = MaterialTheme.typography.bodyMedium,
        )
        if (f.oncekidenDolduruldu) {
            Text(
                "İlk okuma tarihi ve endeksi önceki faturanızdan dolduruldu.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        TarihAlani("İlk okuma tarihi", f.baslangic, vm::baslangic)
        TarihAlani("Son okuma tarihi", f.bitis, vm::bitis)
        if (f.baslangic != null && f.bitis != null && !f.tarihlerGecerli) {
            Hata("Son okuma tarihi ilk okumadan sonra olmalı.")
        }
        FaturaAlani.zorunlular.forEach { Alan(it, f, vm) }
        if (f.endekslerTers) Hata("Son endeks ilk endeksten küçük olamaz.")
        if (f.katsayiGecersiz) Hata("Düzeltme katsayısı genelde 0,85–1,00 arasıdır; faturadaki değeri yazın.")

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Detay bilgi gir", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Switch(checked = f.detayAcik, onCheckedChange = vm::detay)
        }
        Text(
            "İsteğe bağlı. Detay girişi yaparsanız tahmini fatura tutarı gerçeğe daha yakın olur.",
            style = MaterialTheme.typography.bodySmall,
        )
        if (f.detayAcik) {
            FaturaAlani.detaylar.forEach { Alan(it, f, vm) }
        }

        Button(
            onClick = { vm.kaydet(onGeri) },
            enabled = f.kaydedilebilir,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Kaydet") }
    }
}

@Composable
private fun Alan(a: FaturaAlani, f: FaturaFormu, vm: FaturaEkleViewModel) {
    SayiAlani(
        etiket = a.etiket,
        deger = f.degerler[a].orEmpty(),
        onDegisti = { vm.deger(a, it) },
        hata = a in f.hataliAlanlar,
        destekMetni = a.destek,
    )
}

@Composable
private fun Hata(metin: String) {
    Text(metin, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
}
