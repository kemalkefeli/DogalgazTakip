package com.kemalkefeli.dogalgaztakip.domain

import com.kemalkefeli.dogalgaztakip.domain.tarife.DagitimSirketi
import com.kemalkefeli.dogalgaztakip.domain.tarife.TarifeTablosu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.YearMonth

class TarifeTablosuTest {

    /** Uygulamaya gömülü ilk tarife dosyası çözülebilmeli. */
    private val tablo = TarifeTablosu.coz(
        File("../app/src/main/assets/tariffs.json").readText(),
    )

    @Test
    fun `ankara limitleri okunur`() {
        assertEquals(420.0, tablo.limitSm3(6, YearMonth.of(2026, 12))!!, 1e-9)
        assertEquals(76.86, tablo.limitSm3(6, YearMonth.of(2026, 10))!!, 1e-9)
        assertNull(tablo.limitSm3(34, YearMonth.of(2026, 12)))
    }

    @Test
    fun `ankara dagitim sirketi baskentgaz`() {
        val sirket = tablo.sirketler(6).single()
        assertEquals("baskentgaz", sirket.id)
        assertEquals(1.37529568, sirket.k1FiyatTLkWh["2026-12"]!!, 1e-12)
    }

    @Test
    fun `aciklanmamis ay fiyati ortalama artisla tahmin edilir`() {
        val s = DagitimSirketi(
            id = "x", ad = "x", iller = listOf(6),
            k1FiyatTLkWh = mapOf("2026-09" to 1.00, "2026-10" to 1.01, "2026-11" to 1.0302),
        )
        // Ekim %1, Kasım %2 → ortalama %1,5
        assertEquals(0.015, s.ortalamaAylikArtis(YearMonth.of(2026, 11))!!, 1e-9)
        val aralik = s.k1Fiyat(YearMonth.of(2026, 12))!!
        assertFalse(aralik.kesin)
        assertEquals(1.0302 * 1.015, aralik.tlKwh, 1e-9)
        assertEquals(1.0302 * 1.015 * 1.015, s.k1Fiyat(YearMonth.of(2027, 1))!!.tlKwh, 1e-9)
        assertTrue(s.k1Fiyat(YearMonth.of(2026, 11))!!.kesin)
        // 3 aydan fazla boşluk: tahmin yok.
        assertNull(s.k1Fiyat(YearMonth.of(2027, 3)))
        // Tek ay varsa artış hesaplanamaz, fiyat aynen taşınır.
        val tek = DagitimSirketi("y", "y", listOf(6), mapOf("2026-11" to 2.0))
        assertEquals(2.0, tek.k1Fiyat(YearMonth.of(2026, 12))!!.tlKwh, 1e-12)
    }

    @Test
    fun `ankara fiyatlariyla geriye donuk tahmin devirden isabetli`() {
        val bg = tablo.distributors.first { it.id == "baskentgaz" }
        for (ay in listOf(YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12))) {
            val gercek = bg.k1FiyatTLkWh[ay.toString()]!!
            val gizli = bg.copy(k1FiyatTLkWh = bg.k1FiyatTLkWh.filterKeys { it < ay.toString() })
            val tahmin = gizli.k1Fiyat(ay)!!.tlKwh
            val devir = bg.k1FiyatTLkWh[ay.minusMonths(1).toString()]!!
            assertTrue("$ay", kotlin.math.abs(tahmin - gercek) < kotlin.math.abs(devir - gercek))
            assertEquals("$ay", gercek, tahmin, gercek * 0.003)
        }
    }
}
