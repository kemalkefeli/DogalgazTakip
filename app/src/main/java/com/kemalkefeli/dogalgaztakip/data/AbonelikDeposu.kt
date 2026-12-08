package com.kemalkefeli.dogalgaztakip.data

import com.kemalkefeli.dogalgaztakip.data.db.AbonelikEntity
import com.kemalkefeli.dogalgaztakip.data.db.FaturaEntity
import com.kemalkefeli.dogalgaztakip.data.db.OkumaKaynagi
import com.kemalkefeli.dogalgaztakip.data.db.SayacOkumasiEntity
import com.kemalkefeli.dogalgaztakip.data.db.UygulamaVeritabani
import androidx.room.withTransaction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/** Abonelik, sayaç okumaları ve faturalar için tek giriş noktası. */
@OptIn(ExperimentalCoroutinesApi::class)
class AbonelikDeposu(private val db: UygulamaVeritabani) {

    val abonelik: Flow<AbonelikEntity?> = db.abonelikDao().ilkAbonelik()

    val okumalar: Flow<List<SayacOkumasiEntity>> = abonelik.flatMapLatest { a ->
        if (a == null) flowOf(emptyList()) else db.okumaDao().okumalar(a.id)
    }

    val faturalar: Flow<List<FaturaEntity>> = abonelik.flatMapLatest { a ->
        if (a == null) flowOf(emptyList()) else db.faturaDao().faturalar(a.id)
    }

    /** Karşılama akışının sonunda abonelik ve ilk okuma birlikte yazılır. */
    suspend fun kurulumuTamamla(
        ilKodu: Int,
        dagitimSirketiId: String?,
        okumaGunu: Int,
        ilkOkumaTarihi: LocalDate,
        ilkOkumaSaati: LocalTime?,
        ilkEndeks: Double,
    ) = db.withTransaction {
        val id = db.abonelikDao().ekle(
            AbonelikEntity(
                ilKodu = ilKodu,
                dagitimSirketiId = dagitimSirketiId,
                birimFiyatOverrideTLm3 = null,
                okumaGunu = okumaGunu,
                olusturma = Instant.now(),
            ),
        )
        db.okumaDao().ekle(
            SayacOkumasiEntity(
                abonelikId = id,
                tarih = ilkOkumaTarihi,
                saat = ilkOkumaSaati,
                endeksM3 = ilkEndeks,
                kaynak = OkumaKaynagi.MANUEL,
            ),
        )
    }

    suspend fun abonelikGuncelle(abonelik: AbonelikEntity) = db.abonelikDao().guncelle(abonelik)

    suspend fun okumaEkle(tarih: LocalDate, saat: LocalTime?, endeksM3: Double, notlar: String?) {
        val a = abonelik.first() ?: return
        db.okumaDao().ekle(
            SayacOkumasiEntity(
                abonelikId = a.id,
                tarih = tarih,
                saat = saat,
                endeksM3 = endeksM3,
                kaynak = OkumaKaynagi.MANUEL,
                notlar = notlar,
            ),
        )
    }

    suspend fun okumaSil(okuma: SayacOkumasiEntity) = db.okumaDao().sil(okuma)

    /**
     * Fatura kaydedilir; faturadaki ilk ve son endeks aynı günde zaten yoksa
     * dönem başı/sonu okuması olarak da eklenir (tahminin çapa noktaları).
     */
    suspend fun faturaEkle(fatura: FaturaEntity) = db.withTransaction {
        val a = abonelik.first() ?: return@withTransaction
        db.faturaDao().ekle(fatura.copy(abonelikId = a.id))
        listOf(fatura.donemBaslangic to fatura.ilkEndeks, fatura.donemBitis to fatura.sonEndeks)
            .forEach { (tarih, endeks) ->
                if (endeks != null &&
                    db.okumaDao().ayniOkumaSayisi(a.id, tarih.toString(), endeks) == 0
                ) {
                    db.okumaDao().ekle(
                        SayacOkumasiEntity(
                            abonelikId = a.id,
                            tarih = tarih,
                            saat = null,
                            endeksM3 = endeks,
                            kaynak = OkumaKaynagi.FATURA,
                        ),
                    )
                }
            }
    }

    suspend fun faturaSil(fatura: FaturaEntity) = db.faturaDao().sil(fatura)
}
