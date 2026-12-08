package com.kemalkefeli.dogalgaztakip.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [AbonelikEntity::class, SayacOkumasiEntity::class, FaturaEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Donusturuculer::class)
abstract class UygulamaVeritabani : RoomDatabase() {
    abstract fun abonelikDao(): AbonelikDao
    abstract fun okumaDao(): OkumaDao
    abstract fun faturaDao(): FaturaDao

    companion object {
        fun olustur(context: Context): UygulamaVeritabani =
            Room.databaseBuilder(context, UygulamaVeritabani::class.java, "dogalgaz.db").build()
    }
}
