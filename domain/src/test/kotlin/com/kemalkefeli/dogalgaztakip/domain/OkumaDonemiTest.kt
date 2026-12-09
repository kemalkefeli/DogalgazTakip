package com.kemalkefeli.dogalgaztakip.domain

import com.kemalkefeli.dogalgaztakip.domain.hesap.OkumaDonemi
import com.kemalkefeli.dogalgaztakip.domain.hesap.OkumaDonemi.Donem
import java.time.LocalDate
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

class OkumaDonemiTest {
    private fun d(s: String) = LocalDate.parse(s)

    @Test
    fun `fatura yoksa tahmin yok`() {
        assertNull(OkumaDonemi.tahminiSonrakiOkuma(emptyList()))
    }

    @Test
    fun `tek fatura kendi uzunlugunu kullanir`() {
        val t = OkumaDonemi.tahminiSonrakiOkuma(listOf(Donem(d("2026-11-03"), d("2026-12-05"))))
        assertEquals(d("2027-01-06"), t) // 32 gün
    }

    @Test
    fun `ankara faturalari son uc donemin ortalamasi`() {
        val donemler = listOf(
            Donem(d("2026-07-04"), d("2026-08-04")),
            Donem(d("2026-08-04"), d("2026-09-05")),
            Donem(d("2026-09-05"), d("2026-10-03")), // 28
            Donem(d("2026-10-03"), d("2026-11-03")), // 31
            Donem(d("2026-11-03"), d("2026-12-05")), // 32
        ).shuffled()
        // (28 + 31 + 32) / 3 = 30,33 → 30 gün
        assertEquals(d("2027-01-04"), OkumaDonemi.tahminiSonrakiOkuma(donemler))
    }
}
