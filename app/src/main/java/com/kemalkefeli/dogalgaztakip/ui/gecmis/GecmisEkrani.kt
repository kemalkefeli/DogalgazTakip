package com.kemalkefeli.dogalgaztakip.ui.gecmis

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kemalkefeli.dogalgaztakip.data.db.OkumaKaynagi
import com.kemalkefeli.dogalgaztakip.ui.ortak.Bicim
import com.kemalkefeli.dogalgaztakip.ui.ortak.GradyanCizgiGrafik
import com.kemalkefeli.dogalgaztakip.ui.tema.Gaz
import com.kemalkefeli.dogalgaztakip.ui.ortak.uygulamaViewModel

/** Faturalar (kademe rozetli) ve okumalar; üstte fatura başına tüketim grafiği. */
@Composable
fun GecmisEkrani(ic: PaddingValues, onFaturaEkle: () -> Unit) {
    val vm = uygulamaViewModel { GecmisViewModel(it.abonelikDeposu, it.tarifeDeposu, it.faturaHesaplayici) }
    val d by vm.durum.collectAsStateWithLifecycle()
    var silinecek by remember { mutableStateOf<(() -> Unit)?>(null) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = ic.calculateTopPadding() + 16.dp,
            bottom = ic.calculateBottomPadding() + 88.dp,
        ),
    ) {
        item {
            Text(
                "Geçmiş",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        if (d.faturalar.count { it.sm3 != null } >= 2) {
            item { FaturaGrafikKarti(d.faturalar) }
        }

        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Faturalar", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = onFaturaEkle) { Text("Fatura ekle") }
            }
        }
        if (d.faturalar.isEmpty()) {
            item { BosSatir("Henüz fatura yok.") }
        }
        items(d.faturalar, key = { "f" + it.fatura.id }) { satir ->
            val f = satir.fatura
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text("${Bicim.tarih(f.donemBaslangic)} – ${Bicim.tarih(f.donemBitis)}") },
                supportingContent = {
                    Text(
                        listOfNotNull(
                            satir.sm3?.let { Bicim.sayi(it, 1) + " Sm³" },
                            f.odenecekTL?.let { Bicim.tl(it) },
                        ).joinToString(" · ").ifEmpty { "Tutar girilmedi" },
                    )
                },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        satir.kademe2?.let { KademeRozeti(it) }
                        IconButton(onClick = { silinecek = { vm.faturaSil(f) } }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Sil")
                        }
                    }
                },
            )
        }

        item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
        item {
            Text(
                "Sayaç okumaları",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        if (d.okumalar.isEmpty()) {
            item { BosSatir("Henüz okuma yok.") }
        }
        items(d.okumalar, key = { "o" + it.okuma.id }) { satir ->
            val o = satir.okuma
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(Bicim.sayi(o.endeksM3, 3) + " m³") },
                supportingContent = {
                    Text(
                        Bicim.tarih(o.tarih) +
                            (o.saat?.let { " " + Bicim.saat(it) } ?: "") +
                            (satir.farkM3?.let { " · +" + Bicim.sayi(it) + " m³" } ?: "") +
                            (if (o.kaynak == OkumaKaynagi.FATURA) " · faturadan" else ""),
                    )
                },
                trailingContent = {
                    IconButton(onClick = { silinecek = { vm.okumaSil(o) } }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Sil")
                    }
                },
            )
        }
    }

    silinecek?.let { sil ->
        AlertDialog(
            onDismissRequest = { silinecek = null },
            title = { Text("Silinsin mi?") },
            text = { Text("Bu kayıt kalıcı olarak silinecek.") },
            confirmButton = {
                TextButton(onClick = {
                    sil()
                    silinecek = null
                }) { Text("Sil") }
            },
            dismissButton = { TextButton(onClick = { silinecek = null }) { Text("Vazgeç") } },
        )
    }
}

/** Fatura dönemlerinin Sm³'ü, eskiden yeniye; Kademe-2 olanlar kırmızı noktayla. */
@Composable
private fun FaturaGrafikKarti(faturalar: List<FaturaSatiri>) {
    val g = Gaz.renkler
    val seri = faturalar.filter { it.sm3 != null }.sortedBy { it.fatura.donemBitis }
    Card(
        Modifier.fillMaxWidth().padding(16.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Fatura başına tüketim", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Sm³ · kırmızı nokta: Kademe-2'ye düşen dönem",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            GradyanCizgiGrafik(
                degerler = seri.map { it.sm3!! },
                cizgiRengi = g.cizgi,
                izgaraRengi = g.izgara,
                noktaIcRengi = MaterialTheme.colorScheme.surfaceContainer,
                vurgular = seri.map { it.kademe2 == true },
                vurguRengi = g.asim,
                modifier = Modifier.fillMaxWidth().height(150.dp),
            )
            Spacer(Modifier.height(6.dp))
            Row {
                Text(
                    Bicim.kisaTarih(seri.first().fatura.donemBitis),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    Bicim.kisaTarih(seri.last().fatura.donemBitis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun KademeRozeti(kademe2: Boolean) {
    val g = Gaz.renkler
    Text(
        if (kademe2) "Kademe-2" else "Kademe-1",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = if (kademe2) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (kademe2) g.asim else MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun BosSatir(metin: String) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.Center) {
        Text(metin, style = MaterialTheme.typography.bodyMedium)
    }
}
