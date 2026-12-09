package com.kemalkefeli.dogalgaztakip.domain.hesap

import com.kemalkefeli.dogalgaztakip.domain.model.SayacOkumasi
import com.kemalkefeli.dogalgaztakip.domain.tarife.TarifeTablosu
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Dönem sonu tahmini: şu ana kadarki tüketim + kalan günler × günlük hız.
 *
 * Hız, dönem başından beri ortalama ile son [YAKIN_PENCERE_GUN] günün ortalamasının yarı yarıya
 * karışımıdır (kışa girerken son günler daha belirleyici). Aralık, iki hızın küçüğü/büyüğü
 * etrafında, veri azken geniş, gün geçtikçe daralan bir paydır.
 *
 * Kademe-1 sınırı: dönemin günlük ortalaması her ayın (limit / ay günü) değerini aşmamalı; yani
 * dönem boyunca en sıkı ayın günlük limiti × dönem günü kadar Sm³ harcanabilir.
 *
 * Saatsiz okumalar (resmi okuma dahil) öğlen alınmış sayılır.
 */
class DogrusalTuketimTahmincisi(
    private val hesaplayici: FaturaHesaplayici = KademeliFaturaHesaplayici(),
) : TuketimTahmincisi {

    override fun tahminEt(
        ilKodu: Int,
        donemBaslangic: LocalDate,
        tahminiDonemBitis: LocalDate,
        baslangicEndeksi: Double,
        okumalar: List<SayacOkumasi>,
        tarife: TarifeTablosu,
        duzeltmeKatsayisi: Double,
        dagitimSirketiId: String?,
        ustIsilDeger: Double?,
    ): Tahmin? {
        val toplamGun = Takvim.gunSayisi(donemBaslangic, tahminiDonemBitis)
        if (toplamGun <= 0 || duzeltmeKatsayisi <= 0) return null

        val baslangic = SayacOkumasi(donemBaslangic, null, baslangicEndeksi)
        val donemOkumalari = okumalar
            .filter { it.tarih >= donemBaslangic && it.endeksM3 >= baslangicEndeksi }
            .sortedWith(Tuketim.okumaSirasi)
        val son = donemOkumalari.lastOrNull() ?: return null

        val gecen = gunFarki(baslangic, son)
        if (gecen < EN_AZ_GUN) return null
        val simdiyeKadar = son.endeksM3 - baslangicEndeksi
        val kalan = max(0.0, toplamGun - gecen)

        val ortalamaHiz = simdiyeKadar / gecen
        // Son okumadan en az YAKIN_PENCERE_GUN önceki en yeni okuma (yoksa dönem başı).
        val yakinBas = (listOf(baslangic) + donemOkumalari)
            .lastOrNull { gunFarki(it, son) >= YAKIN_PENCERE_GUN } ?: baslangic
        val yakinHiz = if (yakinBas === baslangic) {
            ortalamaHiz
        } else {
            (son.endeksM3 - yakinBas.endeksM3) / gunFarki(yakinBas, son)
        }
        val hiz = (ortalamaHiz + yakinHiz) / 2
        val pay = 0.10 + 0.20 / sqrt(max(gecen, 1.0))
        val altHiz = min(ortalamaHiz, yakinHiz) * (1 - pay)
        val ustHiz = max(ortalamaHiz, yakinHiz) * (1 + pay)

        val donemSonu = simdiyeKadar + hiz * kalan
        val alt = simdiyeKadar + altHiz * kalan
        val ust = simdiyeKadar + ustHiz * kalan

        // Kademe
        val aylar = Takvim.aylaraBol(donemBaslangic, tahminiDonemBitis)
        val gunlukLimitler = aylar.map { (ay, _) ->
            tarife.limitSm3(ilKodu, ay)?.let { it / ay.lengthOfMonth() }
        }
        val enSikiLimit = gunlukLimitler.filterNotNull().minOrNull()
        val kademe1SiniriM3 = enSikiLimit?.let { it * toplamGun / duzeltmeKatsayisi }
        val gunlukButce = if (kademe1SiniriM3 != null && kalan > 0) {
            max(0.0, (kademe1SiniriM3 - simdiyeKadar) / kalan)
        } else {
            null
        }

        val ortaGunlukSm3 = donemSonu * duzeltmeKatsayisi / toplamGun
        val ustGunlukSm3 = ust * duzeltmeKatsayisi / toplamGun
        val parcalar = aylar.zip(gunlukLimitler) { (ay, gun), limit ->
            TahminParcasi(
                ay = ay,
                gun = gun,
                gunlukLimitSm3 = limit,
                kademe = limit?.let { if (ortaGunlukSm3 > it) Kademe.K2 else Kademe.K1 },
                kademe2Riski = limit != null && ustGunlukSm3 > limit,
            )
        }

        val fatura = runCatching {
            hesaplayici.hesapla(
                FaturaGirdisi(
                    ilKodu = ilKodu,
                    dagitimSirketiId = dagitimSirketiId,
                    donemBaslangic = donemBaslangic,
                    donemBitis = tahminiDonemBitis,
                    sm3 = Yuvarlama.yuvarla(donemSonu * duzeltmeKatsayisi, 3),
                    ustIsilDeger = ustIsilDeger,
                ),
                tarife,
            )
        }.getOrNull()

        return Tahmin(
            donemSonuM3 = donemSonu,
            altM3 = alt,
            ustM3 = ust,
            gunlukButceM3 = gunlukButce,
            simdiyeKadarM3 = simdiyeKadar,
            gunlukHizM3 = hiz,
            kademe1SiniriM3 = kademe1SiniriM3,
            parcalar = parcalar,
            kademe2Bekleniyor = parcalar.any { it.kademe == Kademe.K2 },
            kademe2Riski = parcalar.any { it.kademe2Riski },
            tahminiFatura = fatura,
        )
    }

    private fun an(o: SayacOkumasi): LocalDateTime = o.tarih.atTime(o.saat ?: OGLEN)

    private fun gunFarki(a: SayacOkumasi, b: SayacOkumasi): Double =
        ChronoUnit.MINUTES.between(an(a), an(b)) / (24.0 * 60)

    companion object {
        private val OGLEN: LocalTime = LocalTime.NOON
        /** Bundan kısa veriyle tahmin yapılmaz (ör. aynı gün iki okuma). */
        const val EN_AZ_GUN = 0.25
        const val YAKIN_PENCERE_GUN = 7.0
    }
}
