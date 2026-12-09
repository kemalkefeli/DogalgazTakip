package com.kemalkefeli.dogalgaztakip.ui.buay

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kemalkefeli.dogalgaztakip.data.AbonelikDeposu
import com.kemalkefeli.dogalgaztakip.data.tarife.TarifeDeposu
import com.kemalkefeli.dogalgaztakip.domain.hesap.OkumaDonemi
import com.kemalkefeli.dogalgaztakip.domain.hesap.Tuketim
import com.kemalkefeli.dogalgaztakip.domain.model.Iller
import com.kemalkefeli.dogalgaztakip.domain.model.SayacOkumasi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

data class BuAyDurumu(
    val ilAdi: String,
    val ay: YearMonth,
    val donemBasi: SayacOkumasi?,
    val sonOkuma: SayacOkumasi?,
    /** Dönem başından bu yana sayaç farkı (m³, düzeltilmemiş). */
    val tuketimM3: Double?,
    val gunlukOrtalamaM3: Double?,
    /** Bu takvim ayının il limiti (Sm³); tablo yoksa null. */
    val limitSm3: Double?,
    val okumaSayisi: Int,
    /** Hiç fatura girilmemişse ana ekran "son gelen faturanı gir" diye yönlendirir. */
    val faturaVar: Boolean,
    /** Faturaların dönem uzunluklarından tahmin edilen sonraki sayaç okuma tarihi. */
    val tahminiSonrakiOkuma: LocalDate?,
)

class BuAyViewModel(
    abonelikDeposu: AbonelikDeposu,
    tarifeDeposu: TarifeDeposu,
) : ViewModel() {

    val durum: StateFlow<BuAyDurumu?> = combine(
        abonelikDeposu.abonelik,
        abonelikDeposu.okumalar,
        abonelikDeposu.faturalar,
        flow { emit(tarifeDeposu.tablo()) },
    ) { abonelik, okumalarE, faturalar, tarife ->
        if (abonelik == null) return@combine null
        val okumalar = okumalarE.map { it.toDomain() }.sortedWith(Tuketim.okumaSirasi)
        val ay = YearMonth.now()

        // Dönem başı: son faturanın bitiş endeksi; fatura yoksa ilk okuma.
        val sonFatura = faturalar.maxByOrNull { it.donemBitis }
        val donemBasi = sonFatura?.sonEndeks?.let { SayacOkumasi(sonFatura.donemBitis, null, it) }
            ?: okumalar.firstOrNull()
        val sonOkuma = okumalar.lastOrNull()
        val donemOkumalari = if (donemBasi == null) emptyList()
        else okumalar.filter { it.tarih >= donemBasi.tarih }

        BuAyDurumu(
            ilAdi = Iller.bul(abonelik.ilKodu)?.ad ?: "İl ${abonelik.ilKodu}",
            ay = ay,
            donemBasi = donemBasi,
            sonOkuma = sonOkuma,
            tuketimM3 = donemBasi?.let { Tuketim.donemTuketimi(it.endeksM3, donemOkumalari) },
            gunlukOrtalamaM3 = if (donemBasi != null && sonOkuma != null) {
                Tuketim.gunlukOrtalama(donemBasi, sonOkuma)
            } else {
                null
            },
            limitSm3 = tarife.limitSm3(abonelik.ilKodu, ay),
            okumaSayisi = donemOkumalari.size,
            faturaVar = faturalar.isNotEmpty(),
            tahminiSonrakiOkuma = OkumaDonemi.tahminiSonrakiOkuma(
                faturalar.map { OkumaDonemi.Donem(it.donemBaslangic, it.donemBitis) },
            ),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
