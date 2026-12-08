package com.kemalkefeli.dogalgaztakip.ui.karsilama

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kemalkefeli.dogalgaztakip.data.AbonelikDeposu
import com.kemalkefeli.dogalgaztakip.data.tarife.TarifeDeposu
import com.kemalkefeli.dogalgaztakip.domain.model.Il
import com.kemalkefeli.dogalgaztakip.domain.tarife.DagitimSirketi
import com.kemalkefeli.dogalgaztakip.domain.tarife.TarifeTablosu
import com.kemalkefeli.dogalgaztakip.ui.ortak.Bicim
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class KarsilamaDurumu(
    val adim: Int = 0,
    val il: Il? = null,
    val sirketler: List<DagitimSirketi> = emptyList(),
    val sirket: DagitimSirketi? = null,
    val okumaGunu: String = "",
    val okumaTarihi: LocalDate = LocalDate.now(),
    val okumaSaati: String = Bicim.saat(LocalTime.now()),
    val endeks: String = "",
    val kaydediliyor: Boolean = false,
) {
    val okumaGunuSayi: Int? get() = okumaGunu.toIntOrNull()?.takeIf { it in 1..31 }
    val endeksSayi: Double? get() = Bicim.sayiCoz(endeks)?.takeIf { it >= 0 }

    val ileriOlur: Boolean
        get() = when (adim) {
            0 -> il != null && okumaGunuSayi != null
            1 -> endeksSayi != null
            else -> false
        }
}

class KarsilamaViewModel(
    private val abonelikDeposu: AbonelikDeposu,
    private val tarifeDeposu: TarifeDeposu,
) : ViewModel() {
    private val _durum = MutableStateFlow(KarsilamaDurumu())
    val durum: StateFlow<KarsilamaDurumu> = _durum.asStateFlow()

    private var tarife: TarifeTablosu? = null

    init {
        viewModelScope.launch { tarife = tarifeDeposu.tablo() }
    }

    fun ilSec(il: Il) {
        val sirketler = tarife?.sirketler(il.kod).orEmpty()
        _durum.update { it.copy(il = il, sirketler = sirketler, sirket = sirketler.singleOrNull()) }
    }

    fun sirketSec(s: DagitimSirketi) = _durum.update { it.copy(sirket = s) }
    fun okumaGunu(m: String) = _durum.update { it.copy(okumaGunu = m.filter(Char::isDigit).take(2)) }
    fun okumaTarihi(d: LocalDate) = _durum.update { it.copy(okumaTarihi = d) }
    fun okumaSaati(m: String) = _durum.update { it.copy(okumaSaati = m) }
    fun endeks(m: String) = _durum.update { it.copy(endeks = m) }
    fun ileri() = _durum.update { it.copy(adim = it.adim + 1) }
    fun geri() = _durum.update { it.copy(adim = (it.adim - 1).coerceAtLeast(0)) }

    fun tamamla(sonra: () -> Unit) {
        val d = _durum.value
        val il = d.il ?: return
        val gun = d.okumaGunuSayi ?: return
        val endeks = d.endeksSayi ?: return
        _durum.update { it.copy(kaydediliyor = true) }
        viewModelScope.launch {
            abonelikDeposu.kurulumuTamamla(
                ilKodu = il.kod,
                dagitimSirketiId = d.sirket?.id,
                okumaGunu = gun,
                ilkOkumaTarihi = d.okumaTarihi,
                ilkOkumaSaati = Bicim.saatCoz(d.okumaSaati),
                ilkEndeks = endeks,
            )
            sonra()
        }
    }
}
