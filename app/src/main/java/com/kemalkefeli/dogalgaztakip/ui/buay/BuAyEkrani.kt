package com.kemalkefeli.dogalgaztakip.ui.buay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kemalkefeli.dogalgaztakip.domain.hesap.TutarKesinligi
import com.kemalkefeli.dogalgaztakip.ui.ortak.Bicim
import com.kemalkefeli.dogalgaztakip.ui.ortak.GradyanCizgiGrafik
import com.kemalkefeli.dogalgaztakip.ui.ortak.KademeHalkasi
import com.kemalkefeli.dogalgaztakip.ui.ortak.uygulamaViewModel
import com.kemalkefeli.dogalgaztakip.ui.tema.Gaz
import java.time.format.TextStyle

/**
 * Ana ekran. Öncelik: dönem sonunda Kademe-2'ye geçilip geçilmeyeceği (vurgu kartındaki halka).
 * TL tutarı ikincil, küçük kutucukta.
 */
@Composable
fun BuAyEkrani(ic: PaddingValues, onBilgi: () -> Unit, onFaturaEkle: () -> Unit) {
    val vm = uygulamaViewModel {
        BuAyViewModel(it.abonelikDeposu, it.tarifeDeposu, it.tuketimTahmincisi)
    }
    val d by vm.durum.collectAsStateWithLifecycle()

    val durum = d
    if (durum == null) {
        Box(Modifier.fillMaxSize().padding(ic), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(ic)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    durum.ay.month.getDisplayName(TextStyle.FULL, Bicim.tr) + " " + durum.ay.year,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                val donem = durum.donemBasi?.let { b ->
                    " · " + Bicim.kisaTarih(b.tarih) +
                        (durum.donemBitisi?.let { " – ~" + Bicim.kisaTarih(it) } ?: "")
                }.orEmpty()
                Text(
                    durum.ilAdi + donem,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalIconButton(onClick = onBilgi) {
                Icon(Icons.Outlined.Info, contentDescription = "Kademeli tarife nasıl işler?")
            }
        }

        if (!durum.faturaVar) IlkFaturaKarti(onFaturaEkle)

        VurguKarti(durum)
        KucukKutular(durum)
        if (durum.gunlukSeri.size >= 2) GunlukGrafikKarti(durum)
        DonemKarti(durum)
        Spacer(Modifier.height(72.dp)) // Okuma düğmesi içeriği örtmesin.
    }
}

@Composable
private fun VurguKarti(d: BuAyDurumu) {
    val g = Gaz.renkler
    val t = d.tahmin
    val sinir = t?.kademe1SiniriM3
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(28.dp), ambientColor = g.vurguBitis, spotColor = g.vurguBitis)
            .clip(RoundedCornerShape(28.dp))
            .background(g.vurguGradyani)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            Text(
                "Kademe-1 sınırı",
                Modifier.weight(1f),
                color = g.vurguYaziSoluk,
                style = MaterialTheme.typography.labelLarge,
            )
            if (d.toplamGun > 0) {
                Text(
                    "${d.gecenGun.coerceAtMost(d.toplamGun)} / ${d.toplamGun} gün",
                    color = g.vurguYaziSoluk,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        val oran = if (t != null && sinir != null && sinir > 0) t.simdiyeKadarM3 / sinir else null
        val tahminOrani = if (t != null && sinir != null && sinir > 0) t.donemSonuM3 / sinir else null
        KademeHalkasi(
            oran = (oran ?: 0.0).toFloat(),
            tahminOrani = tahminOrani?.toFloat(),
            izRengi = g.halkaIz,
            dolguRenkleri = listOf(g.halkaBaslangic, g.halkaBitis),
            centikRengi = g.vurguYazi,
            asimRengi = g.asim,
            boyut = 200.dp,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    oran?.let { Bicim.yuzde(it) } ?: "—",
                    color = g.vurguYazi,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (t != null && sinir != null) {
                        "${Bicim.sayi(t.simdiyeKadarM3, 1)} / ${Bicim.sayi(sinir, 0)} m³"
                    } else {
                        d.tuketimM3?.let { Bicim.sayi(it, 1) + " m³" } ?: "Okuma yok"
                    },
                    color = g.vurguYaziSoluk,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        val (ikon, metin, zemin) = when {
            t == null && d.donemBasi == null -> Triple(Icons.Outlined.Info, "Faturanı ve bir okuma gir", Color.White.copy(alpha = 0.2f))
            t == null -> Triple(Icons.Outlined.Info, "Tahmin için bir okuma daha gir", Color.White.copy(alpha = 0.2f))
            sinir == null -> Triple(Icons.Outlined.Info, "Bu dönemin il limiti tabloda yok", Color.White.copy(alpha = 0.2f))
            t.kademe2Bekleniyor -> Triple(Icons.Filled.Warning, "Bu hızla Kademe-2'ye geçiyorsun", g.asim.copy(alpha = 0.85f))
            t.kademe2Riski -> Triple(Icons.Filled.Warning, "Sınırdasın, Kademe-2 riski var", g.dikkat.copy(alpha = 0.85f))
            else -> Triple(
                Icons.Filled.Check,
                "Kademe-1'de kalıyorsun · tahmin " + Bicim.yuzde(tahminOrani ?: 0.0),
                Color.White.copy(alpha = 0.2f),
            )
        }
        DurumCipi(ikon, metin, zemin, g.vurguYazi)
    }
}

@Composable
private fun DurumCipi(ikon: ImageVector, metin: String, zemin: Color, yazi: Color) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(zemin)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(ikon, contentDescription = null, tint = yazi, modifier = Modifier.size(16.dp))
        Text(metin, color = yazi, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun KucukKutular(d: BuAyDurumu) {
    val t = d.tahmin
    val fatura = t?.tahminiFatura
    val tutar = fatura?.odenecekTL ?: fatura?.faturaToplamiTL
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Kutucuk(
            "Günlük bütçe",
            t?.gunlukButceM3?.let { Bicim.sayi(it, 1) + " m³" } ?: "—",
            Modifier.weight(1f),
            vurgulu = true,
        )
        Kutucuk("Ay sonu tahmini", t?.let { Bicim.sayi(it.donemSonuM3, 0) + " m³" } ?: "—", Modifier.weight(1f))
        Kutucuk(
            "Tahmini fatura",
            tutar?.let {
                (if (fatura?.tutarKesinlik == TutarKesinligi.KESIN) "" else "~") + Bicim.sayi(it, 0) + " ₺"
            } ?: "—",
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun Kutucuk(baslik: String, deger: String, modifier: Modifier, vurgulu: Boolean = false) {
    Card(
        modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                baslik,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                deger,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (vurgulu) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun GunlukGrafikKarti(d: BuAyDurumu) {
    val g = Gaz.renkler
    val seri = d.gunlukSeri
    val esik = d.tahmin?.kademe1SiniriM3?.let { s -> if (d.toplamGun > 0) s / d.toplamGun else null }
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    "Günlük tüketim",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                // Dönem kartındaki "Günlük ortalama" dönem başından beri; bu yalnız son aralık.
                seri.lastOrNull()?.let {
                    Text(
                        "son iki okuma arası ${Bicim.sayi(it.m3Gun, 1)} m³/gün",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            GradyanCizgiGrafik(
                degerler = seri.map { it.m3Gun },
                cizgiRengi = g.cizgi,
                izgaraRengi = g.izgara,
                noktaIcRengi = MaterialTheme.colorScheme.surfaceContainer,
                esik = esik,
                vurgular = seri.map { esik != null && it.m3Gun > esik },
                vurguRengi = g.asim,
                // Okumalar düzensiz aralıklı: noktalar tarihe göre yerleşir.
                xKonumlari = seri.map { it.tarih.toEpochDay().toDouble() },
                modifier = Modifier.fillMaxWidth().height(140.dp),
            )
            Spacer(Modifier.height(6.dp))
            Row {
                Text(
                    Bicim.kisaTarih(seri.first().tarih),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    Bicim.kisaTarih(seri.last().tarih),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (esik != null) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    Box(Modifier.width(14.dp).height(2.dp).background(g.izgara))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Kademe-1 için günlük ortalama sınırı: ${Bicim.sayi(esik, 1)} m³",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DonemKarti(d: BuAyDurumu) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Dönem", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Satir("Dönem başı", d.donemBasi?.let {
                "${Bicim.tarih(it.tarih)} · ${Bicim.sayi(it.endeksM3, 3)}"
            } ?: "—")
            Satir("Son okuma", d.sonOkuma?.let {
                Bicim.tarih(it.tarih) + (it.saat?.let { s -> " " + Bicim.saat(s) } ?: "") +
                    " · ${Bicim.sayi(it.endeksM3, 3)}"
            } ?: "—")
            Satir("Tüketim", d.tuketimM3?.let { Bicim.sayi(it) + " m³" } ?: "—")
            Satir("Günlük ortalama", d.gunlukOrtalamaM3?.let { Bicim.sayi(it) + " m³/gün" } ?: "—")
            Satir("Dönemdeki okuma", d.okumaSayisi.toString())
            Satir("Tahmini sonraki okuma", d.tahminiSonrakiOkuma?.let { "~" + Bicim.tarih(it) } ?: "—")
            d.limitSm3?.let { Satir("Bu ayın il limiti", Bicim.sayi(it) + " Sm³") }
        }
    }
}

/** İlk açılıştan sonra: dönem başı ve okuma günü ilk faturadan öğrenilir. */
@Composable
private fun IlkFaturaKarti(onFaturaEkle: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Son gelen faturanı gir", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Dönem başını ve okuma tarihlerini faturandan öğreniyoruz. Sonra sayacı " +
                    "\"Okuma\" düğmesiyle istediğin zaman ekleyebilirsin.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onFaturaEkle, shape = CircleShape) { Text("Fatura ekle") }
        }
    }
}

@Composable
private fun Satir(ad: String, deger: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            ad,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(deger, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
