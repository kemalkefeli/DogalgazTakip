package com.kemalkefeli.dogalgaztakip.ui.karsilama

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kemalkefeli.dogalgaztakip.data.AbonelikDeposu
import com.kemalkefeli.dogalgaztakip.data.tarife.TarifeDeposu
import com.kemalkefeli.dogalgaztakip.domain.model.Il
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KarsilamaDurumu(
    val il: Il? = null,
    /** Seçilen il için tarife verisi var mı; yoksa bilgi notu gösterilir. */
    val tarifeVar: Boolean = true,
    val kaydediliyor: Boolean = false,
)

/** İlk açılışta yalnız il sorulur; dağıtım şirketi ilde tekse otomatik atanır. */
class KarsilamaViewModel(
    private val abonelikDeposu: AbonelikDeposu,
    private val tarifeDeposu: TarifeDeposu,
) : ViewModel() {
    private val _durum = MutableStateFlow(KarsilamaDurumu())
    val durum: StateFlow<KarsilamaDurumu> = _durum.asStateFlow()

    fun ilSec(il: Il) {
        _durum.update { it.copy(il = il) }
        viewModelScope.launch {
            val varMi = tarifeDeposu.tablo().sirketler(il.kod).isNotEmpty()
            _durum.update { if (it.il == il) it.copy(tarifeVar = varMi) else it }
        }
    }

    fun tamamla(sonra: () -> Unit) {
        val il = _durum.value.il ?: return
        _durum.update { it.copy(kaydediliyor = true) }
        viewModelScope.launch {
            val sirket = tarifeDeposu.tablo().sirketler(il.kod).singleOrNull()
            abonelikDeposu.kurulumuTamamla(ilKodu = il.kod, dagitimSirketiId = sirket?.id)
            sonra()
        }
    }
}
