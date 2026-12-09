package com.kemalkefeli.dogalgaztakip.domain.hesap

import com.kemalkefeli.dogalgaztakip.domain.model.SayacOkumasi
import com.kemalkefeli.dogalgaztakip.domain.tarife.TarifeTablosu
import java.time.LocalDate
import java.time.YearMonth

/*
 * Hesap motorunun sözleşmesi. Uygulaması bir sonraki adımda yazılacak ve
 * Ankara 2026 faturalarıyla (ankara-faturalar-2026.xlsx) kuruşu kuruşuna test edilecek.
 *
 * Faturalardan kesinleşen kurallar (Başkentgaz):
 *  - Gün sayma: ilk okuma günü dahil, son okuma günü hariç.
 *  - Dönemin günlük ortalama Sm³'ü her ayın (aylık limit / ayın gün sayısı) değeriyle ayrı
 *    karşılaştırılır; aşan ayın tüm günleri Kademe-2.
 *  - Sm³ = endeks farkı × düzeltme katsayısı; kWh = Sm³ × üst ısıl değer / 860,421.
 *  - kWh gün sayısına göre aylara bölünür, her parça o ayın birim fiyatıyla çarpılır.
 *  - Perakende K2 = K1 + (toptan K2 − toptan K1) / 10,64 kWh/Sm³. ÖTV fiyatın içinde, KDV %20.
 *  - Ödenecek = (fatura toplamı + önceki yuvarlama) en yakın TL'ye; fark devreder.
 */

enum class Kademe { K1, K2 }

/** Faturanın bir takvim ayına düşen parçası. */
data class DonemParcasi(
    val ay: YearMonth,
    val gun: Int,
    val sm3: Double,
    val kwh: Double,
    val kademe: Kademe,
    val birimFiyatTLkWh: Double,
    val tutarTL: Double,
)

data class FaturaHesabi(
    val parcalar: List<DonemParcasi>,
    val gazBedeliTL: Double,
    val kdvTL: Double,
    val faturaToplamiTL: Double,
    val odenecekTL: Double,
    val yuvarlamaTL: Double,
)

data class FaturaGirdisi(
    val ilKodu: Int,
    val dagitimSirketiId: String,
    val donemBaslangic: LocalDate,
    val donemBitis: LocalDate,
    val sm3: Double,
    val ustIsilDeger: Double,
    val oncekiYuvarlamaTL: Double = 0.0,
)

interface FaturaHesaplayici {
    fun hesapla(girdi: FaturaGirdisi, tarife: TarifeTablosu): FaturaHesabi
}

data class Tahmin(
    val donemSonuM3: Double,
    val altM3: Double,
    val ustM3: Double,
    /** Kademe-1'de kalmak için kalan günlerde günde en fazla bu kadar (m³). */
    val gunlukButceM3: Double?,
)

interface TuketimTahmincisi {
    fun tahminEt(
        ilKodu: Int,
        donemBaslangic: LocalDate,
        tahminiDonemBitis: LocalDate,
        baslangicEndeksi: Double,
        okumalar: List<SayacOkumasi>,
        tarife: TarifeTablosu,
    ): Tahmin?
}
