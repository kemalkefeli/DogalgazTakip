package com.kemalkefeli.dogalgaztakip.ui.ayarlar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kemalkefeli.dogalgaztakip.data.AbonelikDeposu
import com.kemalkefeli.dogalgaztakip.data.ayarlar.Ayarlar
import com.kemalkefeli.dogalgaztakip.data.ayarlar.AyarlarDeposu
import com.kemalkefeli.dogalgaztakip.data.db.AbonelikEntity
import com.kemalkefeli.dogalgaztakip.data.tarife.TarifeDeposu
import com.kemalkefeli.dogalgaztakip.domain.model.Il
import com.kemalkefeli.dogalgaztakip.domain.tarife.DagitimSirketi
import com.kemalkefeli.dogalgaztakip.domain.tarife.TarifeTablosu
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AyarlarDurumu(
    val abonelik: AbonelikEntity,
    val ayarlar: Ayarlar,
    val tarife: TarifeTablosu,
)

class AyarlarViewModel(
    private val abonelikDeposu: AbonelikDeposu,
    private val ayarlarDeposu: AyarlarDeposu,
    tarifeDeposu: TarifeDeposu,
) : ViewModel() {

    val durum: StateFlow<AyarlarDurumu?> = combine(
        abonelikDeposu.abonelik,
        ayarlarDeposu.ayarlar,
        flow { emit(tarifeDeposu.tablo()) },
    ) { a, ay, t -> a?.let { AyarlarDurumu(it, ay, t) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun abonelikDegistir(degistir: (AbonelikEntity) -> AbonelikEntity) {
        viewModelScope.launch {
            val a = abonelikDeposu.abonelik.first() ?: return@launch
            abonelikDeposu.abonelikGuncelle(degistir(a))
        }
    }

    fun ilSec(il: Il, sirketler: List<DagitimSirketi>) = abonelikDegistir {
        it.copy(ilKodu = il.kod, dagitimSirketiId = sirketler.singleOrNull()?.id)
    }

    fun sirketSec(s: DagitimSirketi) = abonelikDegistir { it.copy(dagitimSirketiId = s.id) }
    fun okumaGunu(gun: Int) = abonelikDegistir { it.copy(okumaGunu = gun) }
    fun birimFiyat(tlM3: Double?) = abonelikDegistir { it.copy(birimFiyatOverrideTLm3 = tlM3) }

    fun bildirimAcik(acik: Boolean) {
        viewModelScope.launch { ayarlarDeposu.bildirimAcik(acik) }
    }

    fun uyariEsigi(yuzde: Int) {
        viewModelScope.launch { ayarlarDeposu.uyariEsigiYuzde(yuzde) }
    }

    fun hatirlatmaAraligi(gun: Int) {
        viewModelScope.launch { ayarlarDeposu.hatirlatmaAraligiGun(gun) }
    }
}
