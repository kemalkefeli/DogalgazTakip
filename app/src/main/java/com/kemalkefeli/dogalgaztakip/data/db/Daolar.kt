package com.kemalkefeli.dogalgaztakip.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AbonelikDao {
    @Query("SELECT * FROM abonelik ORDER BY id LIMIT 1")
    fun ilkAbonelik(): Flow<AbonelikEntity?>

    @Insert
    suspend fun ekle(abonelik: AbonelikEntity): Long

    @Update
    suspend fun guncelle(abonelik: AbonelikEntity)
}

@Dao
interface OkumaDao {
    @Query("SELECT * FROM sayac_okumasi WHERE abonelikId = :abonelikId ORDER BY tarih DESC, saat DESC")
    fun okumalar(abonelikId: Long): Flow<List<SayacOkumasiEntity>>

    @Query("SELECT COUNT(*) FROM sayac_okumasi WHERE abonelikId = :abonelikId AND tarih = :tarih AND endeksM3 = :endeks")
    suspend fun ayniOkumaSayisi(abonelikId: Long, tarih: String, endeks: Double): Int

    @Insert
    suspend fun ekle(okuma: SayacOkumasiEntity): Long

    @Delete
    suspend fun sil(okuma: SayacOkumasiEntity)
}

@Dao
interface FaturaDao {
    @Query("SELECT * FROM fatura WHERE abonelikId = :abonelikId ORDER BY donemBitis DESC")
    fun faturalar(abonelikId: Long): Flow<List<FaturaEntity>>

    @Insert
    suspend fun ekle(fatura: FaturaEntity): Long

    @Delete
    suspend fun sil(fatura: FaturaEntity)
}
