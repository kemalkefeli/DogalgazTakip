package com.kemalkefeli.dogalgaztakip.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.kemalkefeli.dogalgaztakip.domain.model.FaturaOzeti
import com.kemalkefeli.dogalgaztakip.domain.model.SayacOkumasi
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/** MVP'de tek kayıt; tablo çoklu aboneliğe (yazlık vb.) hazır. */
@Entity(tableName = "abonelik")
data class AbonelikEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ilKodu: Int,
    /** Sorulmaz; ilde tek şirket varsa otomatik atanır. Kademe hesabına etkisi yok, yalnız fiyat için. */
    val dagitimSirketiId: String?,
    /** Kullanılmıyor (fiyat TL/kWh ve aylık değişiyor, tarife tablosundan gelir). Şema göçü olmasın diye duruyor. */
    val birimFiyatOverrideTLm3: Double?,
    /**
     * Kullanılmıyor: okuma günü sabit olmadığı için faturalardan türetiliyor (OkumaDonemi).
     * Sütun, mevcut kurulumlarda veri kaybı ve şema göçü olmasın diye duruyor; 0 = bilinmiyor.
     */
    val okumaGunu: Int,
    val olusturma: Instant,
)

enum class OkumaKaynagi { MANUEL, OCR, FATURA }

@Entity(
    tableName = "sayac_okumasi",
    foreignKeys = [
        ForeignKey(
            entity = AbonelikEntity::class,
            parentColumns = ["id"],
            childColumns = ["abonelikId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("abonelikId"), Index("tarih")],
)
data class SayacOkumasiEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val abonelikId: Long,
    val tarih: LocalDate,
    val saat: LocalTime?,
    /** Sayaçtaki değer (m³, düzeltilmemiş). Tüketim iki okumanın farkından türetilir, saklanmaz. */
    val endeksM3: Double,
    val kaynak: OkumaKaynagi,
    val notlar: String? = null,
) {
    fun toDomain() = SayacOkumasi(tarih = tarih, saat = saat, endeksM3 = endeksM3)
}

/**
 * Fatura satırı; alanlar fatura-sablonu.xlsx kolonlarını izler. Dönem tarihleri dışındaki
 * her şey isteğe bağlı: hesap motoru doluysa birebir karşılaştırma ve kalibrasyon yapar.
 */
@Entity(
    tableName = "fatura",
    foreignKeys = [
        ForeignKey(
            entity = AbonelikEntity::class,
            parentColumns = ["id"],
            childColumns = ["abonelikId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("abonelikId")],
)
data class FaturaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val abonelikId: Long,
    val donemBaslangic: LocalDate,
    val donemBitis: LocalDate,
    val ilkEndeks: Double? = null,
    val sonEndeks: Double? = null,
    val duzeltmeKatsayisi: Double? = null,
    val sm3: Double? = null,
    val ustIsilDeger: Double? = null,
    val kwh: Double? = null,
    val kademe1Kwh: Double? = null,
    val kademe2Kwh: Double? = null,
    val gazBedeliTL: Double? = null,
    val kdvTL: Double? = null,
    val faturaToplamiTL: Double? = null,
    val oncekiYuvarlamaTL: Double? = null,
    val yuvarlamaTL: Double? = null,
    val odenecekTL: Double? = null,
    val notlar: String? = null,
) {
    fun toDomain() = FaturaOzeti(
        donemBaslangic = donemBaslangic,
        donemBitis = donemBitis,
        ilkEndeks = ilkEndeks,
        sonEndeks = sonEndeks,
        duzeltmeKatsayisi = duzeltmeKatsayisi,
        sm3 = sm3,
        ustIsilDeger = ustIsilDeger,
        kwh = kwh,
        gazBedeliTL = gazBedeliTL,
        faturaToplamiTL = faturaToplamiTL,
        odenecekTL = odenecekTL,
    )
}
