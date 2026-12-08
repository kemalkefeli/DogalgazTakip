package com.kemalkefeli.dogalgaztakip.ui.gecmis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kemalkefeli.dogalgaztakip.data.AbonelikDeposu
import com.kemalkefeli.dogalgaztakip.data.db.FaturaEntity
import com.kemalkefeli.dogalgaztakip.data.db.SayacOkumasiEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Okuma ve bir önceki okumaya göre fark (m³). */
data class OkumaSatiri(val okuma: SayacOkumasiEntity, val farkM3: Double?)

data class GecmisDurumu(
    val okumalar: List<OkumaSatiri> = emptyList(),
    val faturalar: List<FaturaEntity> = emptyList(),
)

class GecmisViewModel(private val depo: AbonelikDeposu) : ViewModel() {

    val durum: StateFlow<GecmisDurumu> = combine(depo.okumalar, depo.faturalar) { okumalar, faturalar ->
        // Depo yeniden eskiye sıralı verir; fark için bir sonraki eleman öncekidir.
        val satirlar = okumalar.mapIndexed { i, o ->
            OkumaSatiri(o, okumalar.getOrNull(i + 1)?.let { o.endeksM3 - it.endeksM3 })
        }
        GecmisDurumu(satirlar, faturalar)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GecmisDurumu())

    fun okumaSil(o: SayacOkumasiEntity) {
        viewModelScope.launch { depo.okumaSil(o) }
    }

    fun faturaSil(f: FaturaEntity) {
        viewModelScope.launch { depo.faturaSil(f) }
    }
}
