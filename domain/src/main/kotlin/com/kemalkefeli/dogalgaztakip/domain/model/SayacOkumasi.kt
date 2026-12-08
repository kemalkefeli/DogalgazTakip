package com.kemalkefeli.dogalgaztakip.domain.model

import java.time.LocalDate
import java.time.LocalTime

/** Sayaçtan okunan endeks (m³, düzeltilmemiş). */
data class SayacOkumasi(
    val tarih: LocalDate,
    val saat: LocalTime?,
    val endeksM3: Double,
)

/**
 * Faturadan girilen değerler. Hesap motoru birebir test ve kalibrasyon için
 * Sm³, kWh ve birim fiyat alanlarını kullanır; çoğu isteğe bağlıdır.
 */
data class FaturaOzeti(
    val donemBaslangic: LocalDate,
    val donemBitis: LocalDate,
    val ilkEndeks: Double?,
    val sonEndeks: Double?,
    val duzeltmeKatsayisi: Double?,
    val sm3: Double?,
    val ustIsilDeger: Double?,
    val kwh: Double?,
    val gazBedeliTL: Double?,
    val faturaToplamiTL: Double?,
    val odenecekTL: Double?,
)
