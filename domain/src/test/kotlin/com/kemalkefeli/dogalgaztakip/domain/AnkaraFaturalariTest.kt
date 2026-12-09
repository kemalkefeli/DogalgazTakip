package com.kemalkefeli.dogalgaztakip.domain

import com.kemalkefeli.dogalgaztakip.domain.hesap.FaturaGirdisi
import com.kemalkefeli.dogalgaztakip.domain.hesap.Kademe
import com.kemalkefeli.dogalgaztakip.domain.hesap.KademeliFaturaHesaplayici
import com.kemalkefeli.dogalgaztakip.domain.hesap.TutarKesinligi
import com.kemalkefeli.dogalgaztakip.domain.tarife.TarifeTablosu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/**
 * Kemal'in 5 Başkentgaz faturası (ankara-faturalar-2026.xlsx). Kademe birebir, TL ±1 kuruş,
 * ödenecek tutar birebir tutmalı.
 */
class AnkaraFaturalariTest {

    private val tarife = TarifeTablosu.coz(File("../app/src/main/assets/tariffs.json").readText())
    private val motor = KademeliFaturaHesaplayici()

    private class Fatura(
        val ad: String,
        val bas: String,
        val bit: String,
        val ilkEndeks: Double,
        val sonEndeks: Double,
        val katsayi: Double,
        val sm3: Double,
        val uid: Double,
        val kwh: Double,
        val fiyatlar: List<Double>,
        val kademeler: List<Kademe>,
        val gazBedeli: Double,
        val kdv: Double,
        val toplam: Double,
        val oncekiYuvarlama: Double,
        val yuvarlama: Double,
        val odenecek: Double,
    )

    private val faturalar = listOf(
        Fatura("2026-08", "2026-07-04", "2026-08-04", 5732.0, 5744.0, 0.888096, 10.657, 9334.8798, 115.622,
            listOf(1.34424869, 1.34753412), listOf(Kademe.K1, Kademe.K1),
            155.47, 31.09, 186.56, 0.22, 0.22, 187.0),
        Fatura("2026-09", "2026-08-04", "2026-09-05", 5744.0, 5763.0, 0.883625, 16.789, 9331.6254, 182.083,
            listOf(1.34753412, 1.35349972), listOf(Kademe.K1, Kademe.K1),
            245.51, 49.10, 294.61, -0.22, -0.39, 294.0),
        Fatura("2026-10", "2026-09-05", "2026-10-03", 5763.0, 5780.0, 0.890984, 15.147, 9423.1921, 165.885,
            listOf(1.35349972, 1.35977622), listOf(Kademe.K1, Kademe.K1),
            224.60, 44.92, 269.52, 0.39, 0.09, 270.0),
        // Ekim günleri Kademe-2: günlük 2,694 Sm³ > 76,86/31 = 2,479.
        Fatura("2026-11", "2026-10-03", "2026-11-03", 5780.0, 5872.0, 0.907763, 83.514, 9432.4009, 915.529,
            listOf(2.05291532, 1.36616814), listOf(Kademe.K2, Kademe.K1),
            1838.94, 367.79, 2206.73, -0.09, 0.36, 2207.0),
        Fatura("2026-12", "2026-11-03", "2026-12-05", 5872.0, 6062.0, 0.925918, 175.924, 9436.1038, 1929.338,
            listOf(1.36616814, 1.37529568), listOf(Kademe.K1, Kademe.K1),
            2638.00, 527.60, 3165.60, -0.36, -0.24, 3165.0),
    )

    private fun girdi(f: Fatura) = FaturaGirdisi(
        ilKodu = 6,
        dagitimSirketiId = null,
        donemBaslangic = LocalDate.parse(f.bas),
        donemBitis = LocalDate.parse(f.bit),
        sm3 = f.sm3,
        ustIsilDeger = f.uid,
        kwh = f.kwh,
        oncekiYuvarlamaTL = f.oncekiYuvarlama,
    )

    @Test
    fun `tum faturalar kademe ve tutar olarak tutar`() {
        for (f in faturalar) {
            val h = motor.hesapla(girdi(f), tarife)
            assertEquals(f.ad, f.kademeler, h.parcalar.map { it.kademe })
            assertEquals(f.ad, f.fiyatlar, h.parcalar.map { it.birimFiyatTLkWh!! }.map { Math.round(it * 1e8) / 1e8 })
            assertEquals(f.ad, f.gazBedeli, h.gazBedeliTL!!, KURUS)
            assertEquals(f.ad, f.kdv, h.kdvTL!!, KURUS)
            assertEquals(f.ad, f.toplam, h.faturaToplamiTL!!, KURUS)
            assertEquals(f.ad, f.odenecek, h.odenecekTL!!, 1e-9)
            assertEquals(f.ad, f.yuvarlama, h.yuvarlamaTL!!, KURUS)
            assertEquals(f.ad, TutarKesinligi.KESIN, h.tutarKesinlik)
        }
    }

    @Test
    fun `kasim faturasinda ekim gunleri kademe 2 ve fark yaklasik 712 TL`() {
        val h = motor.hesapla(girdi(faturalar[3]), tarife)
        assertTrue(h.kademe2Var)
        val ekim = h.parcalar.first()
        assertEquals(YearMonth.of(2026, 10), ekim.ay)
        assertEquals(29, ekim.gun)
        assertEquals(2.694, h.gunlukOrtalamaSm3, 0.001)
        assertEquals(2.479, ekim.gunlukLimitSm3!!, 0.001)
        assertEquals(712.38, h.kademe2FarkiTL!!, 0.05)
    }

    @Test
    fun `diger faturalarda kademe 2 yok`() {
        for (f in faturalar.filter { it.ad != "2026-11" }) {
            val h = motor.hesapla(girdi(f), tarife)
            assertFalse(f.ad, h.kademe2Var)
            assertEquals(f.ad, 0.0, h.kademe2FarkiTL!!, 1e-9)
        }
    }

    @Test
    fun `yalniz zorunlu alanlarla kademe ayni, tutar tahmini`() {
        for (f in faturalar) {
            val g = FaturaGirdisi.endekslerden(
                6, null, LocalDate.parse(f.bas), LocalDate.parse(f.bit), f.ilkEndeks, f.sonEndeks, f.katsayi,
            )
            assertEquals(f.ad, f.sm3, g.sm3, 1e-9)
            val h = motor.hesapla(g, tarife)
            assertEquals(f.ad, f.kademeler, h.parcalar.map { it.kademe })
            assertEquals(f.ad, TutarKesinligi.TAHMINI, h.tutarKesinlik)
            // Varsayılan ÜID 9400 ile Ankara'da %1'den az sapma.
            assertEquals(f.ad, f.toplam, h.faturaToplamiTL!!, f.toplam * 0.01)
        }
    }

    @Test
    fun `uid girilince kwh hesaplanir ve tutar 1 kurus icinde kalir`() {
        for (f in faturalar) {
            val h = motor.hesapla(girdi(f).copy(kwh = null), tarife)
            assertEquals(f.ad, f.kwh, h.kwh, 0.01)
            assertEquals(f.ad, f.toplam, h.faturaToplamiTL!!, 0.02)
            assertEquals(f.ad, TutarKesinligi.KESIN, h.tutarKesinlik)
        }
    }

    @Test
    fun `faturadaki uygulanan fiyat tablo olmasa da tutari kesinlestirir`() {
        val f = faturalar[3]
        val bosTarife = tarife.copy(distributors = emptyList())
        val fiyatsiz = motor.hesapla(girdi(f), bosTarife)
        assertEquals(listOf(Kademe.K2, Kademe.K1), fiyatsiz.parcalar.map { it.kademe })
        assertEquals(TutarKesinligi.YOK, fiyatsiz.tutarKesinlik)
        assertEquals(null, fiyatsiz.faturaToplamiTL)

        val fiyatli = motor.hesapla(
            girdi(f).copy(
                uygulananFiyatTLkWh = mapOf(
                    YearMonth.of(2026, 10) to f.fiyatlar[0],
                    YearMonth.of(2026, 11) to f.fiyatlar[1],
                ),
            ),
            bosTarife,
        )
        assertEquals(f.toplam, fiyatli.faturaToplamiTL!!, KURUS)
        assertEquals(f.odenecek, fiyatli.odenecekTL!!, 1e-9)
    }

    @Test
    fun `limiti olmayan ilde kademe bilinmiyor`() {
        val h = motor.hesapla(girdi(faturalar[0]).copy(ilKodu = 34), tarife)
        assertFalse(h.kademeBelli)
        assertEquals(TutarKesinligi.YOK, h.tutarKesinlik)
    }

    private companion object {
        const val KURUS = 0.0101
    }
}
