package com.kemalkefeli.dogalgaztakip.data.tarife

import android.content.Context
import com.kemalkefeli.dogalgaztakip.domain.tarife.TarifeTablosu
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Tarife tablosunu sağlar. Şimdilik yalnızca APK'ya gömülü assets/tariffs.json okunur;
 * uzaktan güncelleme (GitHub Pages + önbellek) ayrı bir adımda buraya eklenecek.
 */
class TarifeDeposu(private val context: Context) {
    private val kilit = Mutex()
    private var onbellek: TarifeTablosu? = null

    suspend fun tablo(): TarifeTablosu = kilit.withLock {
        onbellek ?: withContext(Dispatchers.IO) {
            val metin = context.assets.open(GOMULU_DOSYA).bufferedReader().use { it.readText() }
            TarifeTablosu.coz(metin)
        }.also { onbellek = it }
    }

    private companion object {
        const val GOMULU_DOSYA = "tariffs.json"
    }
}
