package com.kemalkefeli.dogalgaztakip.domain.hesap

import com.kemalkefeli.dogalgaztakip.domain.hesap.Yuvarlama.kurus
import com.kemalkefeli.dogalgaztakip.domain.tarife.TarifeTablosu
import kotlin.math.roundToLong

/**
 * Bir fatura dönemini kademe kurallarıyla hesaplar (kurallar: HesapMotoru.kt başı).
 * Kademe yalnız tarih + Sm³ + il limitinden çıkar; TL tutarı fiyat ve kWh bilgisi kadar kesindir.
 */
class KademeliFaturaHesaplayici : FaturaHesaplayici {

    override fun hesapla(girdi: FaturaGirdisi, tarife: TarifeTablosu): FaturaHesabi {
        val gun = Takvim.gunSayisi(girdi.donemBaslangic, girdi.donemBitis)
        require(gun > 0) { "Dönem bitişi başlangıçtan sonra olmalı" }
        require(girdi.sm3 >= 0) { "Tüketim negatif olamaz" }

        val kwhBiliniyor = girdi.kwh != null || girdi.ustIsilDeger != null
        val kwh = girdi.kwh ?: Yuvarlama.yuvarla(
            girdi.sm3 * (girdi.ustIsilDeger ?: FaturaGirdisi.VARSAYILAN_UST_ISIL_DEGER) / KCAL_PER_KWH,
            3,
        )
        val gunlukOrtalama = girdi.sm3 / gun
        val sirket = tarife.sirket(girdi.ilKodu, girdi.dagitimSirketiId)

        var kademeBilinmiyor = false
        var fiyatTahmini = false
        val parcalar = Takvim.aylaraBol(girdi.donemBaslangic, girdi.donemBitis).map { (ay, n) ->
            val limit = tarife.limitSm3(girdi.ilKodu, ay)
            val gunlukLimit = limit?.let { it / ay.lengthOfMonth() }
            val kademe = when {
                gunlukLimit == null -> null.also { kademeBilinmiyor = true }
                gunlukOrtalama > gunlukLimit -> Kademe.K2
                else -> Kademe.K1
            }
            val parcaKwh = kwh * n / gun
            val k2Fark = tarife.k2FarkTLkWh(ay)
            val fiyat = girdi.uygulananFiyatTLkWh[ay] ?: sirket?.k1Fiyat(ay)?.let { k1 ->
                // Ayın fiyatı henüz açıklanmadıysa önceki ayınki kullanılır; tutar TAHMINI olur.
                if (!k1.kesin) fiyatTahmini = true
                // Limit bilinmiyorsa K1 varsayılır; tutar TAHMINI olarak işaretlenir.
                if (kademe == Kademe.K2) k2Fark?.let { k1.tlKwh + it } else k1.tlKwh
            }
            DonemParcasi(
                ay = ay,
                gun = n,
                sm3 = girdi.sm3 * n / gun,
                kwh = parcaKwh,
                limitSm3 = limit,
                gunlukLimitSm3 = gunlukLimit,
                kademe = kademe,
                birimFiyatTLkWh = fiyat,
                tutarTL = fiyat?.let { parcaKwh * it },
                kademe2FarkiTL = if (kademe == Kademe.K2) k2Fark?.let { parcaKwh * it } else 0.0,
            )
        }

        val fiyatEksik = parcalar.any { it.tutarTL == null }
        val kesinlik = when {
            fiyatEksik -> TutarKesinligi.YOK
            !kwhBiliniyor || kademeBilinmiyor || fiyatTahmini -> TutarKesinligi.TAHMINI
            else -> TutarKesinligi.KESIN
        }

        val kdvOrani = sirket?.kdvOrani ?: VARSAYILAN_KDV
        val gazBedeli = if (fiyatEksik) null else kurus(parcalar.sumOf { it.tutarTL!! })
        val kdv = gazBedeli?.let { kurus(it * kdvOrani) }
        val toplam = if (gazBedeli != null && kdv != null) kurus(gazBedeli + kdv) else null
        val odenecek = toplam?.let { (it + girdi.oncekiYuvarlamaTL).roundToLong().toDouble() }
        val yuvarlama = if (odenecek != null && toplam != null) {
            kurus(odenecek - toplam - girdi.oncekiYuvarlamaTL)
        } else {
            null
        }
        val k2FarkTL = if (parcalar.any { it.kademe2FarkiTL == null }) {
            null
        } else {
            kurus(parcalar.sumOf { it.kademe2FarkiTL!! } * (1 + kdvOrani))
        }

        return FaturaHesabi(
            gun = gun,
            sm3 = girdi.sm3,
            kwh = kwh,
            gunlukOrtalamaSm3 = gunlukOrtalama,
            parcalar = parcalar,
            gazBedeliTL = gazBedeli,
            kdvTL = kdv,
            faturaToplamiTL = toplam,
            odenecekTL = odenecek,
            yuvarlamaTL = yuvarlama,
            kademe2FarkiTL = k2FarkTL,
            tutarKesinlik = kesinlik,
        )
    }

    companion object {
        /** 1 kWh = 860,421 kcal (faturalardaki dönüşüm). */
        const val KCAL_PER_KWH = 860.421
        const val VARSAYILAN_KDV = 0.20
    }
}
