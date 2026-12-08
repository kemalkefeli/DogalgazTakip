package com.kemalkefeli.dogalgaztakip.domain

import com.kemalkefeli.dogalgaztakip.domain.tarife.TarifeTablosu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
