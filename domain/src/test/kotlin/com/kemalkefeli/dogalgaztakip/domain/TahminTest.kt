package com.kemalkefeli.dogalgaztakip.domain

import com.kemalkefeli.dogalgaztakip.domain.hesap.DogrusalTuketimTahmincisi
import com.kemalkefeli.dogalgaztakip.domain.hesap.Kademe
import com.kemalkefeli.dogalgaztakip.domain.hesap.Takvim
import com.kemalkefeli.dogalgaztakip.domain.hesap.TutarKesinligi
import com.kemalkefeli.dogalgaztakip.domain.model.SayacOkumasi
import com.kemalkefeli.dogalgaztakip.domain.tarife.TarifeTablosu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

class TahminTest {

    private val tarife = TarifeTablosu.coz(File("../app/src/main/assets/tariffs.json").readText())
    private val tahminci = DogrusalTuketimTahmincisi()
    private fun d(s: String) = LocalDate.parse(s)

    private val bas = d("2026-12-05")
    private val bit = d("2027-01-04")

    @Test
    fun `takvim bolme ilk gun dahil son gun haric`() {
        val p = Takvim.aylaraBol(d("2026-10-03"), d("2026-11-03"))
        assertEquals(listOf(YearMonth.of(2026, 10) to 29, YearMonth.of(2026, 11) to 2), p.map { it.ay to it.gun })
        assertEquals(3, Takvim.aylaraBol(d("2026-11-20"), d("2027-01-02")).size)
        assertTrue(Takvim.aylaraBol(bas, bas).isEmpty())
    }

    @Test
    fun `okuma yoksa tahmin yok`() {
        assertNull(tahminci.tahminEt(6, bas, bit, 6062.0, emptyList(), tarife))
        // Dönem başıyla aynı an: süre yok.
        assertNull(tahminci.tahminEt(6, bas, bit, 6062.0, listOf(SayacOkumasi(bas, null, 6062.0)), tarife))
    }

    @Test
    fun `kemalin aralik okumasi kademe 1`() {
        val t = tahminci.tahminEt(
            6, bas, bit, 6062.0,
            listOf(SayacOkumasi(d("2026-12-06"), LocalTime.of(22, 45), 6074.0)),
            tarife,
            duzeltmeKatsayisi = 0.925918,
        )
        assertNotNull(t); t!!
        assertEquals(12.0, t.simdiyeKadarM3, 1e-9)
        // 12 m³ / 1,4479 gün
        assertEquals(8.288, t.gunlukHizM3, 0.01)
        assertEquals(12.0 + 8.288 * 28.552, t.donemSonuM3, 0.5)
        assertTrue(t.altM3 < t.donemSonuM3 && t.donemSonuM3 < t.ustM3)
        // En sıkı ay Ocak: 344,73/31 Sm³/gün × 30 gün / katsayı
        assertEquals(344.73 / 31 * 30 / 0.925918, t.kademe1SiniriM3!!, 1e-6)
        assertEquals((t.kademe1SiniriM3!! - 12.0) / 28.552, t.gunlukButceM3!!, 0.01)
        assertEquals(listOf(Kademe.K1, Kademe.K1), t.parcalar.map { it.kademe })
        assertFalse(t.kademe2Bekleniyor)
        val fatura = t.tahminiFatura!!
        assertFalse(fatura.kademe2Var)
        // Ocak fiyatı tabloda yok → Aralık fiyatı + son aylık artışların ortalaması, tutar TAHMINI.
        assertNotNull(fatura.odenecekTL)
        assertEquals(TutarKesinligi.TAHMINI, fatura.tutarKesinlik)
        assertTrue(fatura.parcalar[1].birimFiyatTLkWh!! > fatura.parcalar[0].birimFiyatTLkWh!!)
    }

    @Test
    fun `yuksek tuketim kademe 2 bekler ve butce sifirlanir`() {
        val t = tahminci.tahminEt(
            6, bas, bit, 6062.0,
            listOf(
                SayacOkumasi(d("2026-12-10"), null, 6062.0 + 70),
                SayacOkumasi(d("2026-12-20"), null, 6062.0 + 260),
            ),
            tarife,
        )!!
        // Ortalama 17,3; son 10 gün 19 m³/gün → orta hız ~18,2
        assertEquals((260.0 / 15 + 19.0) / 2, t.gunlukHizM3, 1e-9)
        assertTrue(t.kademe2Bekleniyor)
        assertEquals(Kademe.K2, t.parcalar.last().kademe)
        assertTrue(t.gunlukButceM3!! < 7.0)
    }

    @Test
    fun `sinira yakin tuketim risk olarak isaretlenir`() {
        // Sınır ~362 m³ (katsayı 0,92); ~11,5 m³/gün → ~345 m³ orta, üst bant sınırı geçer.
        val t = tahminci.tahminEt(
            6, bas, bit, 6062.0,
            listOf(SayacOkumasi(d("2026-12-15"), null, 6062.0 + 115)),
            tarife,
        )!!
        assertFalse(t.kademe2Bekleniyor)
        assertTrue(t.kademe2Riski)
    }
}
