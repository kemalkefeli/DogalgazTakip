package com.kemalkefeli.dogalgaztakip.domain.hesap

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Dönemi takvim aylarına böler: ilk gün dahil, son gün hariç. */
object Takvim {

    data class AyParcasi(val ay: YearMonth, val gun: Int)

    fun gunSayisi(baslangic: LocalDate, bitis: LocalDate): Int =
        ChronoUnit.DAYS.between(baslangic, bitis).toInt()

    fun aylaraBol(baslangic: LocalDate, bitis: LocalDate): List<AyParcasi> {
        val sonuc = mutableListOf<AyParcasi>()
        var gun = baslangic
        while (gun < bitis) {
            val ay = YearMonth.from(gun)
            val ayBitti = ay.plusMonths(1).atDay(1)
            val parcaSonu = if (ayBitti < bitis) ayBitti else bitis
            sonuc += AyParcasi(ay, gunSayisi(gun, parcaSonu))
            gun = parcaSonu
        }
        return sonuc
    }
}

/** Faturalardaki gibi yarım yukarı yuvarlama (ondalık hatasız). */
object Yuvarlama {
    fun yuvarla(deger: Double, hane: Int): Double =
        BigDecimal(deger.toString()).setScale(hane, RoundingMode.HALF_UP).toDouble()

    fun kurus(deger: Double): Double = yuvarla(deger, 2)
}
