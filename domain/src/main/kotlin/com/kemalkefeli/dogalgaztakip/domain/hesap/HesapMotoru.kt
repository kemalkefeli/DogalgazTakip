package com.kemalkefeli.dogalgaztakip.domain.hesap

import com.kemalkefeli.dogalgaztakip.domain.model.SayacOkumasi
import com.kemalkefeli.dogalgaztakip.domain.tarife.TarifeTablosu
import java.time.LocalDate
import java.time.YearMonth

/*
 * Hesap motorunun sözleşmesi. Uygulamaları: [KademeliFaturaHesaplayici], [DogrusalTuketimTahmincisi].
 * Ankara 2026 faturalarıyla (ankara-faturalar-2026.xlsx) test edilir: KademeHesabiTest.
 *
 * Faturalardan kesinleşen kurallar (Başkentgaz):
 *  - Gün sayma: ilk okuma günü dahil, son okuma günü hariç.
 *  - Dönemin günlük ortalama Sm³'ü her ayın (aylık limit / ayın gün sayısı) değeriyle ayrı
 *    karşılaştırılır; aşan ayın tüm günleri Kademe-2.
 *  - Sm³ = endeks farkı × düzeltme katsayısı; kWh = Sm³ × üst ısıl değer / 860,421.
 *  - kWh gün sayısına göre aylara bölünür, her parça o ayın birim fiyatıyla çarpılır.
 *  - Perakende K2 = K1 + (toptan K2 − toptan K1) / 10,64 kWh/Sm³. ÖTV fiyatın içinde, KDV %20.
 *  - Ödenecek = (fatura toplamı + önceki yuvarlama) en yakın TL'ye; fark devreder.
 *
 * Öncelik kademe tespitidir: bunun için yalnız tarihler ve Sm³ (endeksler + düzeltme katsayısı)
 * yeter. TL tutarı ikincildir; üst ısıl değer, kWh ve faturadaki birim fiyatlar girildikçe
 * kesinleşir, girilmezse tahmini değerlerle hesaplanır ve [FaturaHesabi.tutarKesinlik] bunu söyler.
 */

enum class Kademe { K1, K2 }

/** TL tutarının ne kadar güvenilir olduğu. */
enum class TutarKesinligi {
    /** Faturadaki kWh (veya üst ısıl değer) ve fiyat tablosu var: ±1 kuruş beklenir. */
    KESIN,

    /** Üst ısıl değer bilinmiyor, varsayılanla kWh tahmin edildi: birkaç yüzde sapabilir. */
    TAHMINI,

    /** Bir ayın birim fiyatı bilinmiyor: TL hesaplanamadı (kademe yine de hesaplanır). */
    YOK,
}

/** Faturanın bir takvim ayına düşen parçası. */
data class DonemParcasi(
    val ay: YearMonth,
    val gun: Int,
    val sm3: Double,
    val kwh: Double,
    /** O ayın il limiti (Sm³); tablo yoksa null. */
    val limitSm3: Double?,
    /** limitSm3 / ayın gün sayısı. Dönemin günlük ortalaması bununla karşılaştırılır. */
    val gunlukLimitSm3: Double?,
    /** Limit bilinmiyorsa null. */
    val kademe: Kademe?,
    val birimFiyatTLkWh: Double?,
    val tutarTL: Double?,
    /** Bu parça Kademe-2 olduğu için ödenen fazla (KDV hariç); K1 ise 0. */
    val kademe2FarkiTL: Double?,
)

data class FaturaHesabi(
    val gun: Int,
    val sm3: Double,
    val kwh: Double,
    /** Dönemin günlük ortalama tüketimi (Sm³/gün), kademe bununla belirlenir. */
    val gunlukOrtalamaSm3: Double,
    val parcalar: List<DonemParcasi>,
    val gazBedeliTL: Double?,
    val kdvTL: Double?,
    val faturaToplamiTL: Double?,
    val odenecekTL: Double?,
    /** Ödenecek − (fatura toplamı + önceki yuvarlama). Sonraki faturaya −yuvarlama olarak devreder. */
    val yuvarlamaTL: Double?,
    /** Kademe-2 yüzünden ödenen fazla, KDV dahil. */
    val kademe2FarkiTL: Double?,
    val tutarKesinlik: TutarKesinligi,
) {
    /** Herhangi bir ay Kademe-2'ye düştü mü? */
    val kademe2Var: Boolean get() = parcalar.any { it.kademe == Kademe.K2 }

    /** Tüm ayların limiti biliniyor mu? Değilse kademe kısmen bilinmiyor. */
    val kademeBelli: Boolean get() = parcalar.all { it.kademe != null }
}

data class FaturaGirdisi(
    val ilKodu: Int,
    /** İlde tek şirket varsa null bırakılabilir; fiyat için kullanılır, kademeye etkisi yok. */
    val dagitimSirketiId: String?,
    val donemBaslangic: LocalDate,
    val donemBitis: LocalDate,
    /** Düzeltilmiş hacim (Sm³) = endeks farkı × düzeltme katsayısı. */
    val sm3: Double,
    /** kcal/Sm³. Bilinmiyorsa [VARSAYILAN_UST_ISIL_DEGER] ile kWh tahmin edilir. */
    val ustIsilDeger: Double? = null,
    /** Faturada yazan kWh; verilirse ÜID'den hesaplanan yerine kullanılır. */
    val kwh: Double? = null,
    /**
     * Faturada yazan, o aya uygulanmış birim fiyat (TL/kWh, KDV hariç). Verilirse tablo yerine
     * kullanılır; tablosu olmayan iller için TL'yi kesinleştirir. Kademe yine limitten hesaplanır.
     */
    val uygulananFiyatTLkWh: Map<YearMonth, Double> = emptyMap(),
    /** Faturadaki "önceki yuvarlama" (işaretli). */
    val oncekiYuvarlamaTL: Double = 0.0,
) {
    companion object {
        /** Türkiye dağıtım şebekesinde tipik üst ısıl değer (kcal/Sm³). Ankara 2026: 9331–9436. */
        const val VARSAYILAN_UST_ISIL_DEGER = 9400.0

        /** Zorunlu alanlardan girdi: Sm³ = (son − ilk) × düzeltme katsayısı, 3 haneye yuvarlanır. */
        fun endekslerden(
            ilKodu: Int,
            dagitimSirketiId: String?,
            donemBaslangic: LocalDate,
            donemBitis: LocalDate,
            ilkEndeks: Double,
            sonEndeks: Double,
            duzeltmeKatsayisi: Double,
        ) = FaturaGirdisi(
            ilKodu = ilKodu,
            dagitimSirketiId = dagitimSirketiId,
            donemBaslangic = donemBaslangic,
            donemBitis = donemBitis,
            sm3 = Yuvarlama.yuvarla((sonEndeks - ilkEndeks) * duzeltmeKatsayisi, 3),
        )
    }
}

interface FaturaHesaplayici {
    fun hesapla(girdi: FaturaGirdisi, tarife: TarifeTablosu): FaturaHesabi
}

/** Dönem sonu için tahmin edilen bir takvim ayı parçası. */
data class TahminParcasi(
    val ay: YearMonth,
    val gun: Int,
    val gunlukLimitSm3: Double?,
    /** Orta tahminle bu ayın kademesi; limit yoksa null. */
    val kademe: Kademe?,
    /** Üst tahminle Kademe-2'ye düşüyor mu? */
    val kademe2Riski: Boolean,
)

data class Tahmin(
    /** Dönem sonunda beklenen toplam tüketim (m³, sayaç). */
    val donemSonuM3: Double,
    val altM3: Double,
    val ustM3: Double,
    /** Kademe-1'de kalmak için kalan günlerde günde en fazla bu kadar (m³). Limit yoksa null. */
    val gunlukButceM3: Double?,
    /** Şu ana kadarki tüketim (m³) ve kullanılan günlük hız (m³/gün). */
    val simdiyeKadarM3: Double = 0.0,
    val gunlukHizM3: Double = 0.0,
    /** Kademe-1'de kalmak için dönemin tamamında izin verilen en fazla tüketim (m³). */
    val kademe1SiniriM3: Double? = null,
    val parcalar: List<TahminParcasi> = emptyList(),
    /** Orta tahmin bir ayı Kademe-2'ye düşürüyor mu? */
    val kademe2Bekleniyor: Boolean = false,
    /** Üst tahmin bir ayı Kademe-2'ye düşürüyor mu? */
    val kademe2Riski: Boolean = false,
    /** Orta tahminle beklenen fatura (dönem sonu tüketimiyle hesaplanır); fiyat yoksa null. */
    val tahminiFatura: FaturaHesabi? = null,
)

interface TuketimTahmincisi {
    /**
     * [okumalar] düzeltilmemiş sayaç endeksleridir; limitle karşılaştırmak için
     * [duzeltmeKatsayisi] ile Sm³'e çevrilir (son faturadaki katsayı; kışın ~0,92).
     */
    fun tahminEt(
        ilKodu: Int,
        donemBaslangic: LocalDate,
        tahminiDonemBitis: LocalDate,
        baslangicEndeksi: Double,
        okumalar: List<SayacOkumasi>,
        tarife: TarifeTablosu,
        duzeltmeKatsayisi: Double = VARSAYILAN_DUZELTME_KATSAYISI,
        dagitimSirketiId: String? = null,
        ustIsilDeger: Double? = null,
    ): Tahmin?

    companion object {
        /** Katsayı bilinmiyorsa. Ankara 2026: yazın 0,88, kışın 0,93'e çıkıyor. */
        const val VARSAYILAN_DUZELTME_KATSAYISI = 0.92
    }
}
