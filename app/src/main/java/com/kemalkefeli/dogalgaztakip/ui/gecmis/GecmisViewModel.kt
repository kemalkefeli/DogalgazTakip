package com.kemalkefeli.dogalgaztakip.ui.gecmis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kemalkefeli.dogalgaztakip.data.AbonelikDeposu
import com.kemalkefeli.dogalgaztakip.data.db.FaturaEntity
import com.kemalkefeli.dogalgaztakip.data.db.SayacOkumasiEntity
import com.kemalkefeli.dogalgaztakip.data.tarife.TarifeDeposu
import com.kemalkefeli.dogalgaztakip.domain.hesap.FaturaGirdisi
import com.kemalkefeli.dogalgaztakip.domain.hesap.FaturaHesaplayici
import com.kemalkefeli.dogalgaztakip.domain.hesap.TuketimTahmincisi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Okuma ve bir önceki okumaya göre fark (m³). */
data class OkumaSatiri(val okuma: SayacOkumasiEntity, val farkM3: Double?)

/** Fatura ve hesap motorunun kademe sonucu; Sm³ bilinmiyorsa ikisi de null. */
data class FaturaSatiri(val fatura: FaturaEntity, val sm3: Double?, val kademe2: Boolean?)

data class GecmisDurumu(
    val okumalar: List<OkumaSatiri> = emptyList(),
    /** Yeniden eskiye. */
    val faturalar: List<FaturaSatiri> = emptyList(),
)

class GecmisViewModel(
    private val depo: AbonelikDeposu,
    tarifeDeposu: TarifeDeposu,
    hesaplayici: FaturaHesaplayici,
) : ViewModel() {

    val durum: StateFlow<GecmisDurumu> = combine(
        depo.abonelik,
        depo.okumalar,
        depo.faturalar,
        flow { emit(tarifeDeposu.tablo()) },
    ) { abonelik, okumalar, faturalar, tarife ->
        // Depo yeniden eskiye sıralı verir; fark için bir sonraki eleman öncekidir.
        val satirlar = okumalar.mapIndexed { i, o ->
            OkumaSatiri(o, okumalar.getOrNull(i + 1)?.let { o.endeksM3 - it.endeksM3 })
        }
        val faturaSatirlari = faturalar.sortedByDescending { it.donemBitis }.map { f ->
            val sm3 = f.sm3 ?: if (f.ilkEndeks != null && f.sonEndeks != null) {
                (f.sonEndeks - f.ilkEndeks) *
                    (f.duzeltmeKatsayisi ?: TuketimTahmincisi.VARSAYILAN_DUZELTME_KATSAYISI)
            } else {
                null
            }
            val kademe2 = if (abonelik != null && sm3 != null && f.donemBitis > f.donemBaslangic) {
                runCatching {
                    hesaplayici.hesapla(
                        FaturaGirdisi(
                            ilKodu = abonelik.ilKodu,
                            dagitimSirketiId = abonelik.dagitimSirketiId,
                            donemBaslangic = f.donemBaslangic,
                            donemBitis = f.donemBitis,
                            sm3 = sm3,
                            ustIsilDeger = f.ustIsilDeger,
                            kwh = f.kwh,
                        ),
                        tarife,
                    )
                }.getOrNull()?.takeIf { it.kademeBelli }?.kademe2Var
            } else {
                null
            }
            FaturaSatiri(f, sm3, kademe2)
        }
        GecmisDurumu(satirlar, faturaSatirlari)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GecmisDurumu())

    fun okumaSil(o: SayacOkumasiEntity) {
        viewModelScope.launch { depo.okumaSil(o) }
    }

    fun faturaSil(f: FaturaEntity) {
        viewModelScope.launch { depo.faturaSil(f) }
    }
}
