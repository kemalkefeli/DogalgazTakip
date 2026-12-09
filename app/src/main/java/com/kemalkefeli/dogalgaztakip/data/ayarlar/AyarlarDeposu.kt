package com.kemalkefeli.dogalgaztakip.data.ayarlar

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Ayarlar(
    val bildirimAcik: Boolean = true,
    val hatirlatmaAraligiGun: Int = 7,
    val uyariEsigiYuzde: Int = 90,
)

private val Context.ayarlarDataStore by preferencesDataStore(name = "ayarlar")

/** Anahtar-değer ayarlar (DataStore). Bildirimlerin kendisi WorkManager adımında gelecek. */
class AyarlarDeposu(private val context: Context) {

    val ayarlar: Flow<Ayarlar> = context.ayarlarDataStore.data.map { p ->
        Ayarlar(
            bildirimAcik = p[BILDIRIM_ACIK] ?: true,
            hatirlatmaAraligiGun = p[HATIRLATMA_GUN] ?: 7,
            uyariEsigiYuzde = p[UYARI_ESIGI] ?: 90,
        )
    }

    suspend fun bildirimAcik(acik: Boolean) {
        context.ayarlarDataStore.edit { it[BILDIRIM_ACIK] = acik }
    }

    suspend fun hatirlatmaAraligiGun(gun: Int) {
        context.ayarlarDataStore.edit { it[HATIRLATMA_GUN] = gun }
    }

    suspend fun uyariEsigiYuzde(yuzde: Int) {
        context.ayarlarDataStore.edit { it[UYARI_ESIGI] = yuzde }
    }

    private companion object {
        val BILDIRIM_ACIK = booleanPreferencesKey("bildirim_acik")
        val HATIRLATMA_GUN = intPreferencesKey("hatirlatma_araligi_gun")
        val UYARI_ESIGI = intPreferencesKey("uyari_esigi_yuzde")
    }
}
