package com.kemalkefeli.dogalgaztakip.domain.hesap

import com.kemalkefeli.dogalgaztakip.domain.model.SayacOkumasi
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Okumalardan türetilen basit değerler. Tahmin ve kademe hesabı burada değil,
 * [FaturaHesaplayici] ve [TuketimTahmincisi] uygulamalarındadır.
 */
object Tuketim {

    /** Dönem başındaki endeksten bu yana tüketim (m³). Okuma yoksa null. */
    fun donemTuketimi(baslangicEndeksi: Double, okumalar: List<SayacOkumasi>): Double? {
        val son = okumalar.maxWithOrNull(okumaSirasi) ?: return null
        return son.endeksM3 - baslangicEndeksi
    }

    /** Okumalar arasında günlük ortalama (m³/gün). İlk gün dahil, son gün hariç sayılır. */
    fun gunlukOrtalama(ilk: SayacOkumasi, son: SayacOkumasi): Double? {
        val gun = ChronoUnit.DAYS.between(ilk.tarih, son.tarih)
        if (gun <= 0) return null
        return (son.endeksM3 - ilk.endeksM3) / gun
    }

    /** Yeni okuma bir öncekinden küçükse uyarı gösterilir (sayaç geri gitmez). */
    fun geriGidiyorMu(onceki: SayacOkumasi?, yeniEndeks: Double): Boolean =
        onceki != null && yeniEndeks < onceki.endeksM3

    /** Verilen tarihten önceki (veya aynı gün, daha erken saatli) son okuma. */
    fun oncekiOkuma(okumalar: List<SayacOkumasi>, tarih: LocalDate): SayacOkumasi? =
        okumalar.filter { it.tarih <= tarih }.maxWithOrNull(okumaSirasi)

    val okumaSirasi: Comparator<SayacOkumasi> =
        compareBy<SayacOkumasi> { it.tarih }.thenBy(nullsFirst()) { it.saat }
}
