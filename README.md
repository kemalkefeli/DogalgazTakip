# Doğalgaz Takip

Konut doğalgaz aboneleri için kademeli tarife (KFU) takibi: sayaç okumalarını girip ay bitmeden
"limiti aşar mıyım, fatura ne gelir" sorusunu cevaplayan Android uygulaması. Yalnız Türkçe,
yalnız bireysel aboneler.

## Yapı

| Modül | İçerik |
|---|---|
| `domain/` | Saf Kotlin (JVM). Hesap motoru (`hesap/`: sözleşme `HesapMotoru.kt`, kademe/fatura `KademeliFaturaHesaplayici`, dönem sonu tahmini `DogrusalTuketimTahmincisi`; Ankara faturalarıyla test edilir), basit tüketim hesapları, `tariffs.json` modeli, 81 il listesi. Android'siz test edilir. |
| `app/` | Jetpack Compose + Material 3 arayüz, Room veritabanı, DataStore ayarları, gömülü `assets/tariffs.json`. |

`app` içinde:

- `data/db`: Room tabloları `abonelik`, `sayac_okumasi`, `fatura` (fatura kolonları `fatura-sablonu.xlsx` ile aynı).
- `data/tarife`: tarife tablosu; şimdilik APK'ya gömülü dosyadan okunur.
- `ui/`: Karşılama (yalnız il; ardından "son gelen faturanı gir" yönlendirmesi), alt gezinmeli **Bu ay / Geçmiş / Ayarlar**, **Okuma ekle**, **Fatura ekle**, **Bilgi**.
- `UygulamaKapsayici`: elle bağımlılık enjeksiyonu (Hilt yok).

## Derleme

Android Studio (AGP 9.5, JDK 17) ile açın ya da:

```
./gradlew :domain:test :app:assembleDebug
```

GitHub Actions iş akışı otomatik çalışmaz; gerektiğinde Actions sekmesinden elle başlatılır (testler + debug APK artefaktı). Derleme normalde yerelde yapılır.

## Sonraki adımlar

1. Hesap motoru: `FaturaHesaplayici` ve `TuketimTahmincisi` uygulamaları, Ankara 2026 faturalarıyla birebir testler.
2. Bu ay ekranına tahmin, günlük bütçe ve fatura tahmini.
3. Uzaktan `tariffs.json` (GitHub Pages) ve WorkManager ile senkron, hatırlatıcı, limit uyarısı.
4. Grafik stil taslakları seçildikten sonra göstergeler ve geçmiş grafikleri.
