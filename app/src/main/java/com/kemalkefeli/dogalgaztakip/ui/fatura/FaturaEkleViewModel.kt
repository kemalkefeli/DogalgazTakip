package com.kemalkefeli.dogalgaztakip.ui.fatura

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kemalkefeli.dogalgaztakip.data.AbonelikDeposu
import com.kemalkefeli.dogalgaztakip.data.db.FaturaEntity
import com.kemalkefeli.dogalgaztakip.ui.ortak.Bicim
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Faturadaki sayısal alanlar; sıra fatura-sablonu.xlsx ile aynı.
 * [zorunlu] olanlar Kademe-2'ye geçilip geçilmediğini hesaplamaya yeter:
 * dönem Sm³'ü = (son − ilk endeks) × düzeltme katsayısı, gün sayısı tarihlerden gelir.
 * Diğerleri yalnız TL fatura tahminini gerçeğe yaklaştırır ve "Detay bilgi gir" altındadır.
 */
enum class FaturaAlani(val etiket: String, val zorunlu: Boolean = false, val destek: String? = null) {
    ILK_ENDEKS("İlk endeks (m³)", zorunlu = true, destek = "Faturada \"ilk okuma\" satırı"),
    SON_ENDEKS("Son endeks (m³)", zorunlu = true, destek = "Faturada \"son okuma\" satırı"),
    DUZELTME("Düzeltme katsayısı", zorunlu = true, destek = "Ör. 0,925918. Limit Sm³ cinsinden, m³ bununla çevrilir."),
    SM3("Düzeltilmiş hacim (Sm³)", destek = "Boş bırakılırsa endeks farkı × katsayıdan hesaplanır."),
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
    ;

    companion object {
        val zorunlular = entries.filter { it.zorunlu }
        val detaylar = entries.filterNot { it.zorunlu }
    }
}

data class FaturaFormu(
    val baslangic: LocalDate? = null,
    val bitis: LocalDate? = null,
    val degerler: Map<FaturaAlani, String> = emptyMap(),
    val detayAcik: Boolean = false,
    /** Önceki faturadan ilk tarih/endeks dolduruldu mu (bilgi notu için). */
    val oncekidenDolduruldu: Boolean = false,
    val kaydediliyor: Boolean = false,
) {
    fun sayi(a: FaturaAlani): Double? = degerler[a]?.let(Bicim::sayiCoz)

    val tarihlerGecerli: Boolean
        get() = baslangic != null && bitis != null && bitis.isAfter(baslangic)

    val hataliAlanlar: Set<FaturaAlani>
        get() = degerler.filter { (_, v) -> v.isNotBlank() && Bicim.sayiCoz(v) == null }.keys

    /** Son endeks ilk endeksten küçük olamaz (sayaç geri gitmez). */
    val endekslerTers: Boolean
        get() {
            val ilk = sayi(FaturaAlani.ILK_ENDEKS) ?: return false
            val son = sayi(FaturaAlani.SON_ENDEKS) ?: return false
            return son < ilk
        }

    val katsayiGecersiz: Boolean
        get() = sayi(FaturaAlani.DUZELTME)?.let { it <= 0 || it > 2 } == true

    val kaydedilebilir: Boolean
        get() = tarihlerGecerli &&
            FaturaAlani.zorunlular.all { sayi(it) != null } &&
            hataliAlanlar.isEmpty() && !endekslerTers && !katsayiGecersiz && !kaydediliyor
}

class FaturaEkleViewModel(private val depo: AbonelikDeposu) : ViewModel() {
    private val _form = MutableStateFlow(FaturaFormu())
    val form: StateFlow<FaturaFormu> = _form.asStateFlow()

    init {
        // Yeni dönem bir öncekinin bittiği gün ve endeksten başlar; kullanıcı yeniden yazmasın.
        viewModelScope.launch {
            val onceki = depo.faturalar.first().maxByOrNull { it.donemBitis } ?: return@launch
            _form.update { f ->
                if (f.baslangic != null || f.degerler.isNotEmpty()) return@update f
                f.copy(
                    baslangic = onceki.donemBitis,
                    degerler = onceki.sonEndeks
                        ?.let { mapOf(FaturaAlani.ILK_ENDEKS to Bicim.sayi(it, 3)) }
                        .orEmpty(),
                    oncekidenDolduruldu = true,
                )
            }
        }
    }

    fun baslangic(d: LocalDate) = _form.update { it.copy(baslangic = d) }
    fun bitis(d: LocalDate) = _form.update { it.copy(bitis = d) }
    fun deger(a: FaturaAlani, v: String) = _form.update { it.copy(degerler = it.degerler + (a to v)) }
    fun detay(acik: Boolean) = _form.update { it.copy(detayAcik = acik) }

    fun kaydet(sonra: () -> Unit) {
        val f = _form.value
        if (!f.kaydedilebilir) return
        val bas = f.baslangic ?: return
        val bit = f.bitis ?: return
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
