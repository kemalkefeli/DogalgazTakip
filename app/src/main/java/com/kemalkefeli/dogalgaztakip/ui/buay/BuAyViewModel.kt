package com.kemalkefeli.dogalgaztakip.ui.buay

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kemalkefeli.dogalgaztakip.data.AbonelikDeposu
import com.kemalkefeli.dogalgaztakip.data.tarife.TarifeDeposu
import com.kemalkefeli.dogalgaztakip.domain.hesap.OkumaDonemi
import com.kemalkefeli.dogalgaztakip.domain.hesap.Tahmin
import com.kemalkefeli.dogalgaztakip.domain.hesap.Takvim
import com.kemalkefeli.dogalgaztakip.domain.hesap.Tuketim
import com.kemalkefeli.dogalgaztakip.domain.hesap.TuketimTahmincisi
import com.kemalkefeli.dogalgaztakip.domain.model.Iller
import com.kemalkefeli.dogalgaztakip.domain.model.SayacOkumasi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Grafikte bir nokta: iki okuma arasındaki günlük ortalama (m³/gün), aralığın bittiği gün. */
data class GunlukNokta(val tarih: LocalDate, val m3Gun: Double)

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
    /** Dönem sonu tahmini; en az iki okuma (dönem başı dahil) yoksa null. */
    val tahmin: Tahmin? = null,
    /** Tahminde kullanılan dönem sonu (sonraki okuma ya da başlangıç + 1 ay). */
    val donemBitisi: LocalDate? = null,
    val gecenGun: Int = 0,
    val toplamGun: Int = 0,
    val gunlukSeri: List<GunlukNokta> = emptyList(),
)

class BuAyViewModel(
    abonelikDeposu: AbonelikDeposu,
    tarifeDeposu: TarifeDeposu,
    tahminci: TuketimTahmincisi,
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

        val sonrakiOkuma = OkumaDonemi.tahminiSonrakiOkuma(
            faturalar.map { OkumaDonemi.Donem(it.donemBaslangic, it.donemBitis) },
        )
        val donemBitisi = donemBasi?.let { b ->
            sonrakiOkuma?.takeIf { it > b.tarih } ?: b.tarih.plusMonths(1)
        }

        val tahmin = if (donemBasi != null && donemBitisi != null) {
            tahminci.tahminEt(
                ilKodu = abonelik.ilKodu,
                donemBaslangic = donemBasi.tarih,
                tahminiDonemBitis = donemBitisi,
                baslangicEndeksi = donemBasi.endeksM3,
                okumalar = donemOkumalari,
                tarife = tarife,
                duzeltmeKatsayisi = sonFatura?.duzeltmeKatsayisi
                    ?: TuketimTahmincisi.VARSAYILAN_DUZELTME_KATSAYISI,
                dagitimSirketiId = abonelik.dagitimSirketiId,
                ustIsilDeger = sonFatura?.ustIsilDeger,
            )
        } else {
            null
        }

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
            tahminiSonrakiOkuma = sonrakiOkuma,
            tahmin = tahmin,
            donemBitisi = donemBitisi,
            gecenGun = if (donemBasi != null) {
                ChronoUnit.DAYS.between(donemBasi.tarih, LocalDate.now()).toInt().coerceAtLeast(0)
            } else {
                0
            },
            toplamGun = if (donemBasi != null && donemBitisi != null) {
                Takvim.gunSayisi(donemBasi.tarih, donemBitisi)
            } else {
                0
            },
            gunlukSeri = donemBasi?.let { gunlukSeri(listOf(it) + donemOkumalari) }.orEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Ardışık okumalar arasındaki günlük ortalamalar; 6 saatten kısa aralıklar birleştirilir. */
    private fun gunlukSeri(okumalar: List<SayacOkumasi>): List<GunlukNokta> {
        val sirali = okumalar.sortedWith(Tuketim.okumaSirasi)
        val sonuc = mutableListOf<GunlukNokta>()
        var onceki = sirali.firstOrNull() ?: return emptyList()
        for (o in sirali.drop(1)) {
            val gun = ChronoUnit.MINUTES.between(an(onceki), an(o)) / (24.0 * 60)
            if (gun < 0.25 || o.endeksM3 < onceki.endeksM3) continue
            sonuc += GunlukNokta(o.tarih, (o.endeksM3 - onceki.endeksM3) / gun)
            onceki = o
        }
        return sonuc
    }

    private fun an(o: SayacOkumasi) = o.tarih.atTime(o.saat ?: LocalTime.NOON)
}
