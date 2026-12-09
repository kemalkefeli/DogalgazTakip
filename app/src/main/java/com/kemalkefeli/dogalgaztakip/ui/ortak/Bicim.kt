package com.kemalkefeli.dogalgaztakip.ui.ortak

import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Türkçe sayı/tarih biçimleri: ondalık ayırıcı virgül, tarih GG.AA.YYYY. */
object Bicim {
    val tr: Locale = Locale.forLanguageTag("tr-TR")
    private val tarihBicimi = DateTimeFormatter.ofPattern("dd.MM.yyyy", tr)
    private val uzunTarih = DateTimeFormatter.ofPattern("d MMMM yyyy", tr)
    private val kisaTarihBicimi = DateTimeFormatter.ofPattern("d MMM", tr)
    private val saatBicimi = DateTimeFormatter.ofPattern("HH:mm", tr)

    fun tarih(d: LocalDate): String = d.format(tarihBicimi)
    /** "5 Ara" gibi; grafik ve başlık için. */
    fun kisaTarih(d: LocalDate): String = d.format(kisaTarihBicimi)
    fun uzunTarih(d: LocalDate): String = d.format(uzunTarih)
    fun saat(t: LocalTime): String = t.format(saatBicimi)

    fun sayi(x: Double, ondalik: Int = 2): String =
        NumberFormat.getNumberInstance(tr).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = ondalik
        }.format(x)

    fun tl(x: Double): String =
        NumberFormat.getNumberInstance(tr).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(x) + " TL"

    fun yuzde(oran: Double): String = "%" + sayi(oran * 100, 0)

    /**
     * "0,888096", "6074.5" veya "1.234,56" gibi girişleri çözer; boş ise null.
     * Virgül varsa ondalık ayırıcıdır ve noktalar binlik sayılır; yoksa nokta ondalıktır.
     */
    fun sayiCoz(metin: String): Double? {
        val t = metin.trim().replace(" ", "")
        if (t.isEmpty()) return null
        val normal = if (t.contains(',')) t.replace(".", "").replace(',', '.') else t
        return normal.toDoubleOrNull()
    }

    fun saatCoz(metin: String): LocalTime? =
        runCatching { LocalTime.parse(metin.trim(), saatBicimi) }.getOrNull()
}
