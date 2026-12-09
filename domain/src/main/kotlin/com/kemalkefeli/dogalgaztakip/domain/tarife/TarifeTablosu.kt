package com.kemalkefeli.dogalgaztakip.domain.tarife

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.YearMonth

/**
 * tariffs.json modeli. Dosya uzaktan güncellenir (ayrı adım); ilk sürüm uygulamaya gömülüdür.
 * Limitler il koduna ve "yyyy-MM" ayına göre Sm³ cinsinden tutulur.
 */
@Serializable
data class TarifeTablosu(
    val version: Int,
    val yururlukTarihi: String,
    /** il kodu ("6") → ay ("2026-12") → limit (Sm³) */
    val limits: Map<String, Map<String, Double>>,
    val wholesale: List<ToptanFiyat> = emptyList(),
    val distributors: List<DagitimSirketi> = emptyList(),
    val rules: Kurallar = Kurallar(),
) {
    fun limitSm3(ilKodu: Int, ay: YearMonth): Double? =
        limits[ilKodu.toString()]?.get(ay.toString())

    fun sirketler(ilKodu: Int): List<DagitimSirketi> =
        distributors.filter { ilKodu in it.iller }

    /** Verilen id'li şirket; id yoksa ilde tek şirket varsa o. */
    fun sirket(ilKodu: Int, id: String?): DagitimSirketi? {
        val ildekiler = sirketler(ilKodu)
        return if (id != null) ildekiler.firstOrNull { it.id == id } else ildekiler.singleOrNull()
    }

    /** O ayın sonunda yürürlükte olan toptan fiyat. */
    fun toptanFiyat(ay: YearMonth): ToptanFiyat? {
        val aySonu = ay.atEndOfMonth().toString()
        return wholesale.filter { it.yururlukTarihi <= aySonu }.maxByOrNull { it.yururlukTarihi }
    }

    /** Perakende K2 − K1 farkı (TL/kWh) = (toptan K2 − toptan K1) / 10,64. */
    fun k2FarkTLkWh(ay: YearMonth): Double? =
        toptanFiyat(ay)?.let { (it.kademe2 - it.kademe1) / rules.k2FarkKwhBolen }

    companion object {
        val json = Json { ignoreUnknownKeys = true }
        fun coz(metin: String): TarifeTablosu = json.decodeFromString(serializer(), metin)
    }
}

@Serializable
data class ToptanFiyat(
    val yururlukTarihi: String,
    /** TL/Sm³, KDV ve ÖTV hariç */
    val kademe1: Double,
    val kademe2: Double,
)

@Serializable
data class DagitimSirketi(
    val id: String,
    val ad: String,
    val iller: List<Int>,
    /** ay ("2026-12") → perakende Kademe-1 birim fiyatı (TL/kWh, ÖTV dahil, KDV hariç) */
    val k1FiyatTLkWh: Map<String, Double> = emptyMap(),
    val kdvOrani: Double = 0.20,
) {
    /**
     * O ayın K1 fiyatı. Ay henüz açıklanmadıysa (ör. dönem Ocak'a taşıyor) en yakın önceki ayın
     * fiyatı en fazla [EN_FAZLA_DEVIR_AY] ay ileri taşınır ve `kesin = false` döner.
     */
    fun k1Fiyat(ay: YearMonth): AylikFiyat? {
        k1FiyatTLkWh[ay.toString()]?.let { return AylikFiyat(it, kesin = true) }
        return (1..EN_FAZLA_DEVIR_AY).firstNotNullOfOrNull { geri ->
            k1FiyatTLkWh[ay.minusMonths(geri.toLong()).toString()]
        }?.let { AylikFiyat(it, kesin = false) }
    }

    companion object {
        const val EN_FAZLA_DEVIR_AY = 3
    }
}

data class AylikFiyat(val tlKwh: Double, val kesin: Boolean)

@Serializable
data class Kurallar(
    /** Limit aşılırsa ayın tüm tüketimi Kademe-2 (esaslar 9.4). */
    val fullPeriodOnExceed: Boolean = true,
    /** İki aya yayılan dönem gün bazlı bölünür. */
    val dailyProration: Boolean = true,
    @SerialName("kwhPerSm3ForK2")
    val k2FarkKwhBolen: Double = 10.64,
)
