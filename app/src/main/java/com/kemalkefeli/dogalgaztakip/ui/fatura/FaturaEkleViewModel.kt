package com.kemalkefeli.dogalgaztakip.ui.fatura

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kemalkefeli.dogalgaztakip.data.AbonelikDeposu
import com.kemalkefeli.dogalgaztakip.data.db.FaturaEntity
import com.kemalkefeli.dogalgaztakip.ui.ortak.Bicim
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Faturadaki sayısal alanlar; sıra fatura-sablonu.xlsx ile aynı. */
enum class FaturaAlani(val etiket: String) {
    ILK_ENDEKS("İlk endeks (m³)"),
    SON_ENDEKS("Son endeks (m³)"),
    DUZELTME("Düzeltme katsayısı"),
    SM3("Düzeltilmiş hacim (Sm³)"),
    UST_ISIL("Üst ısıl değer (kcal/Sm³)"),
    KWH("Tüketim (kWh)"),
    K1_KWH("Kademe-1 miktarı (kWh)"),
    K2_KWH("Kademe-2 miktarı (kWh)"),
    GAZ_BEDELI("Gaz bedeli toplamı (TL)"),
    KDV("KDV tutarı (TL)"),
    TOPLAM("Fatura toplamı (TL)"),
    ONCEKI_YUVARLAMA("Önceki yuvarlama (TL)"),
    YUVARLAMA("Yuvarlama (TL)"),
    ODENECEK("Ödenecek tutar (TL)"),
}

data class FaturaFormu(
    val baslangic: LocalDate? = null,
    val bitis: LocalDate? = null,
    val degerler: Map<FaturaAlani, String> = emptyMap(),
    val kaydediliyor: Boolean = false,
) {
    fun sayi(a: FaturaAlani): Double? = degerler[a]?.let(Bicim::sayiCoz)
    val tarihlerGecerli: Boolean
        get() = baslangic != null && bitis != null && bitis.isAfter(baslangic)
    val hataliAlanlar: Set<FaturaAlani>
        get() = degerler.filter { (_, v) -> v.isNotBlank() && Bicim.sayiCoz(v) == null }.keys
}

class FaturaEkleViewModel(private val depo: AbonelikDeposu) : ViewModel() {
    private val _form = MutableStateFlow(FaturaFormu())
    val form: StateFlow<FaturaFormu> = _form.asStateFlow()

    fun baslangic(d: LocalDate) = _form.update { it.copy(baslangic = d) }
    fun bitis(d: LocalDate) = _form.update { it.copy(bitis = d) }
    fun deger(a: FaturaAlani, v: String) = _form.update { it.copy(degerler = it.degerler + (a to v)) }

    fun kaydet(sonra: () -> Unit) {
        val f = _form.value
        val bas = f.baslangic ?: return
        val bit = f.bitis ?: return
        if (!f.tarihlerGecerli || f.hataliAlanlar.isNotEmpty()) return
        _form.update { it.copy(kaydediliyor = true) }
        val ilk = f.sayi(FaturaAlani.ILK_ENDEKS)
        val son = f.sayi(FaturaAlani.SON_ENDEKS)
        val katsayi = f.sayi(FaturaAlani.DUZELTME)
        viewModelScope.launch {
            depo.faturaEkle(
                FaturaEntity(
                    abonelikId = 0, // depo gerçek aboneliği atar
                    donemBaslangic = bas,
                    donemBitis = bit,
                    ilkEndeks = ilk,
                    sonEndeks = son,
                    duzeltmeKatsayisi = katsayi,
                    // Sm³ girilmediyse endeks farkı × katsayıdan türet.
                    sm3 = f.sayi(FaturaAlani.SM3)
                        ?: if (ilk != null && son != null && katsayi != null) (son - ilk) * katsayi else null,
                    ustIsilDeger = f.sayi(FaturaAlani.UST_ISIL),
                    kwh = f.sayi(FaturaAlani.KWH),
                    kademe1Kwh = f.sayi(FaturaAlani.K1_KWH),
                    kademe2Kwh = f.sayi(FaturaAlani.K2_KWH),
                    gazBedeliTL = f.sayi(FaturaAlani.GAZ_BEDELI),
                    kdvTL = f.sayi(FaturaAlani.KDV),
                    faturaToplamiTL = f.sayi(FaturaAlani.TOPLAM),
                    oncekiYuvarlamaTL = f.sayi(FaturaAlani.ONCEKI_YUVARLAMA),
                    yuvarlamaTL = f.sayi(FaturaAlani.YUVARLAMA),
                    odenecekTL = f.sayi(FaturaAlani.ODENECEK),
                ),
            )
            sonra()
        }
    }
}
