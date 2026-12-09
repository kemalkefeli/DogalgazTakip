package com.kemalkefeli.dogalgaztakip.domain.hesap

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

/**
 * Sayaç okuma günü sabit değil (ör. 2, 3, 5), bu yüzden kullanıcıya sorulmaz:
 * girilen faturaların dönem tarihlerinden türetilir.
 */
object OkumaDonemi {

    /** Ortalamaya katılacak son fatura sayısı. */
    private const val PENCERE = 3

    data class Donem(val baslangic: LocalDate, val bitis: LocalDate) {
        val gun: Long get() = ChronoUnit.DAYS.between(baslangic, bitis)
    }

    /**
     * Sonraki sayaç okumasının tahmini tarihi: son faturanın bitişi + son [PENCERE] dönemin
     * ortalama gün sayısı. Tek fatura varsa onun uzunluğu kullanılır; fatura yoksa null.
     */
    fun tahminiSonrakiOkuma(donemler: List<Donem>): LocalDate? {
        val gecerli = donemler.filter { it.gun > 0 }.sortedBy { it.bitis }
        val son = gecerli.lastOrNull() ?: return null
        val ortalama = gecerli.takeLast(PENCERE).map { it.gun }.average()
        return son.bitis.plusDays(ortalama.roundToLong())
    }
}
