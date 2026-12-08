package com.kemalkefeli.dogalgaztakip.ui.okuma

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kemalkefeli.dogalgaztakip.domain.hesap.Tuketim
import com.kemalkefeli.dogalgaztakip.ui.ortak.AltEkranIskeleti
import com.kemalkefeli.dogalgaztakip.ui.ortak.Bicim
import com.kemalkefeli.dogalgaztakip.ui.ortak.SayiAlani
import com.kemalkefeli.dogalgaztakip.ui.ortak.TarihAlani
import com.kemalkefeli.dogalgaztakip.ui.ortak.uygulamaViewModel

@Composable
fun OkumaEkleEkrani(onGeri: () -> Unit) {
    val vm = uygulamaViewModel { OkumaEkleViewModel(it.abonelikDeposu) }
    val f by vm.form.collectAsStateWithLifecycle()
    val okumalar by vm.okumalar.collectAsStateWithLifecycle()
    val onceki = vm.onceki(f, okumalar)
    val geriGidiyor = f.endeksSayi?.let { Tuketim.geriGidiyorMu(onceki, it) } == true

    AltEkranIskeleti(baslik = "Sayaç okuması", onGeri = onGeri) {
        TarihAlani("Tarih", f.tarih, vm::tarih)
        OutlinedTextField(
            value = f.saat,
            onValueChange = vm::saat,
            label = { Text("Saat (SS:DD)") },
            isError = !f.saatGecerli,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        SayiAlani(
            etiket = "Sayaç endeksi (m³)",
            deger = f.endeks,
            onDegisti = vm::endeks,
            hata = geriGidiyor,
            destekMetni = onceki?.let {
                "Önceki: ${Bicim.sayi(it.endeksM3, 3)} m³ (${Bicim.tarih(it.tarih)})"
            },
        )
        if (geriGidiyor) {
            Text(
                "Bu değer önceki okumadan küçük. Sayaç geri gitmez; değeri kontrol edin.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        OutlinedTextField(
            value = f.notlar,
            onValueChange = vm::notlar,
            label = { Text("Not (isteğe bağlı)") },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { vm.kaydet(onGeri) },
            enabled = f.endeksSayi != null && f.saatGecerli && !f.kaydediliyor,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (geriGidiyor) "Yine de kaydet" else "Kaydet") }
    }
}
