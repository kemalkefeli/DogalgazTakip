package com.kemalkefeli.dogalgaztakip.ui.bilgi

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.kemalkefeli.dogalgaztakip.ui.ortak.AltEkranIskeleti

@Composable
fun BilgiEkrani(onGeri: () -> Unit) {
    AltEkranIskeleti(baslik = "Kademeli tarife", onGeri = onGeri) {
        Paragraf(
            "4 Nisan 2026'dan beri konutlarda kademeli fiyat uygulanıyor. Her il ve her ay için " +
                "ayrı bir tüketim limiti (Sm³) var; limit, ilin son beş yıllık hane başı ortalamasının 1,75 katı.",
        )
        Paragraf(
            "Bir ayın günlük ortalama tüketimi o ayın günlük limitini aşarsa, o aya düşen tüketimin " +
                "tamamı Kademe-2 fiyatından faturalanır. Kademe-2 fiyatı Kademe-1'den yaklaşık %69 pahalı.",
        )
        Paragraf(
            "Okuma dönemi iki aya yayılıyorsa tüketim günlere bölünür ve her ayın payı kendi limitiyle " +
                "ayrı karşılaştırılır. Bu yüzden bir faturada iki kademe birden görülebilir.",
        )
        Paragraf(
            "Limitler yıl içinde güncellenebiliyor; uygulama tarife tablosunu güncel tutar.",
        )
        Text(
            "Uygulamadaki tutarlar tahmindir, resmi fatura değildir.",
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

@Composable
private fun Paragraf(metin: String) {
    Text(metin, style = MaterialTheme.typography.bodyLarge)
}
