package com.kemalkefeli.dogalgaztakip.ui.okuma

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kemalkefeli.dogalgaztakip.data.AbonelikDeposu
import com.kemalkefeli.dogalgaztakip.domain.hesap.Tuketim
import com.kemalkefeli.dogalgaztakip.domain.model.SayacOkumasi
import com.kemalkefeli.dogalgaztakip.ui.ortak.Bicim
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class OkumaFormu(
    val tarih: LocalDate = LocalDate.now(),
    val saat: String = Bicim.saat(LocalTime.now()),
    val endeks: String = "",
    val notlar: String = "",
    val kaydediliyor: Boolean = false,
) {
    val endeksSayi: Double? get() = Bicim.sayiCoz(endeks)?.takeIf { it >= 0 }
    val saatGecerli: Boolean get() = saat.isBlank() || Bicim.saatCoz(saat) != null
}

class OkumaEkleViewModel(private val depo: AbonelikDeposu) : ViewModel() {
    private val _form = MutableStateFlow(OkumaFormu())
    val form: StateFlow<OkumaFormu> = _form.asStateFlow()

    val okumalar: StateFlow<List<SayacOkumasi>> = depo.okumalar
        .map { liste -> liste.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun tarih(d: LocalDate) = _form.update { it.copy(tarih = d) }
    fun saat(s: String) = _form.update { it.copy(saat = s) }
    fun endeks(s: String) = _form.update { it.copy(endeks = s) }
    fun notlar(s: String) = _form.update { it.copy(notlar = s) }

    /** Seçilen tarihten önceki son okuma; yeni endeks ondan küçükse uyarı gösterilir. */
    fun onceki(f: OkumaFormu, liste: List<SayacOkumasi>): SayacOkumasi? =
        Tuketim.oncekiOkuma(liste, f.tarih)

    fun kaydet(sonra: () -> Unit) {
        val f = _form.value
        val endeks = f.endeksSayi ?: return
        if (!f.saatGecerli) return
        _form.update { it.copy(kaydediliyor = true) }
        viewModelScope.launch {
            depo.okumaEkle(
                tarih = f.tarih,
                saat = Bicim.saatCoz(f.saat),
                endeksM3 = endeks,
                notlar = f.notlar.ifBlank { null },
            )
            sonra()
        }
    }
}
