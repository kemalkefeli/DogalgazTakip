package com.kemalkefeli.dogalgaztakip.domain.model

/** Türkiye'nin 81 ili, plaka koduyla. Limit tablosu il koduyla anahtarlanır. */
data class Il(val kod: Int, val ad: String)

object Iller {
    val tumu: List<Il> = listOf(
        "Adana", "Adıyaman", "Afyonkarahisar", "Ağrı", "Amasya", "Ankara", "Antalya", "Artvin",
        "Aydın", "Balıkesir", "Bilecik", "Bingöl", "Bitlis", "Bolu", "Burdur", "Bursa",
        "Çanakkale", "Çankırı", "Çorum", "Denizli", "Diyarbakır", "Edirne", "Elazığ", "Erzincan",
        "Erzurum", "Eskişehir", "Gaziantep", "Giresun", "Gümüşhane", "Hakkari", "Hatay", "Isparta",
        "Mersin", "İstanbul", "İzmir", "Kars", "Kastamonu", "Kayseri", "Kırklareli", "Kırşehir",
        "Kocaeli", "Konya", "Kütahya", "Malatya", "Manisa", "Kahramanmaraş", "Mardin", "Muğla",
        "Muş", "Nevşehir", "Niğde", "Ordu", "Rize", "Sakarya", "Samsun", "Siirt",
        "Sinop", "Sivas", "Tekirdağ", "Tokat", "Trabzon", "Tunceli", "Şanlıurfa", "Uşak",
        "Van", "Yozgat", "Zonguldak", "Aksaray", "Bayburt", "Karaman", "Kırıkkale", "Batman",
        "Şırnak", "Bartın", "Ardahan", "Iğdır", "Yalova", "Karabük", "Kilis", "Osmaniye",
        "Düzce",
    ).mapIndexed { i, ad -> Il(kod = i + 1, ad = ad) }

    fun bul(kod: Int): Il? = tumu.getOrNull(kod - 1)

    /** Seçim listeleri için alfabetik (Türkçe) sıra. */
    val alfabetik: List<Il> by lazy {
        val collator = java.text.Collator.getInstance(java.util.Locale.forLanguageTag("tr-TR"))
        tumu.sortedWith(compareBy(collator) { it.ad })
    }
}
