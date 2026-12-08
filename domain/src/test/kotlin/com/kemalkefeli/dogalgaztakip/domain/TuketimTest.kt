package com.kemalkefeli.dogalgaztakip.domain

import com.kemalkefeli.dogalgaztakip.domain.hesap.Tuketim
import com.kemalkefeli.dogalgaztakip.domain.model.Iller
import com.kemalkefeli.dogalgaztakip.domain.model.SayacOkumasi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class TuketimTest {

    private val donemBasi = SayacOkumasi(LocalDate.of(2026, 12, 5), null, 6062.0)
    private val ilkOkuma = SayacOkumasi(LocalDate.of(2026, 12, 6), LocalTime.of(22, 45), 6074.0)

    @Test
    fun `donem tuketimi son okumadan hesaplanir`() {
        assertEquals(12.0, Tuketim.donemTuketimi(6062.0, listOf(donemBasi, ilkOkuma))!!, 1e-9)
        assertNull(Tuketim.donemTuketimi(6062.0, emptyList()))
    }

    @Test
    fun `gunluk ortalama ilk gun dahil son gun haric`() {
        val a = SayacOkumasi(LocalDate.of(2026, 11, 3), null, 0.0)
        val b = SayacOkumasi(LocalDate.of(2026, 12, 5), null, 32.0)
        assertEquals(1.0, Tuketim.gunlukOrtalama(a, b)!!, 1e-9)
        assertNull(Tuketim.gunlukOrtalama(b, b))
    }

    @Test
    fun `geri giden endeks yakalanir`() {
        assertTrue(Tuketim.geriGidiyorMu(ilkOkuma, 6070.0))
        assertFalse(Tuketim.geriGidiyorMu(ilkOkuma, 6074.0))
        assertFalse(Tuketim.geriGidiyorMu(null, 1.0))
    }

    @Test
    fun `iller listesi 81 il ve plaka kodlari dogru`() {
        assertEquals(81, Iller.tumu.size)
        assertEquals("Ankara", Iller.bul(6)!!.ad)
        assertEquals("İstanbul", Iller.bul(34)!!.ad)
        assertEquals("Karabük", Iller.bul(78)!!.ad)
        assertEquals("Düzce", Iller.bul(81)!!.ad)
        assertEquals("Adana", Iller.alfabetik.first().ad)
    }
}
