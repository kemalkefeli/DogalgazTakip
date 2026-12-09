package com.kemalkefeli.dogalgaztakip.ui.gecmis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kemalkefeli.dogalgaztakip.data.db.OkumaKaynagi
import com.kemalkefeli.dogalgaztakip.ui.ortak.Bicim
import com.kemalkefeli.dogalgaztakip.ui.ortak.uygulamaViewModel

/** Okumalar ve faturalar listesi. Aylık grafik stil taslakları seçildikten sonra üste gelecek. */
@Composable
fun GecmisEkrani(ic: PaddingValues, onFaturaEkle: () -> Unit) {
    val vm = uygulamaViewModel { GecmisViewModel(it.abonelikDeposu) }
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
        item {
            Card(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    "Aylık tüketim grafiği burada olacak (grafik stilleri ayrıca seçilecek).",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp),
                )
            }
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
        items(d.faturalar, key = { "f" + it.id }) { f ->
            ListItem(
                headlineContent = { Text("${Bicim.tarih(f.donemBaslangic)} – ${Bicim.tarih(f.donemBitis)}") },
                supportingContent = {
                    Text(
                        listOfNotNull(
                            f.sm3?.let { Bicim.sayi(it, 3) + " Sm³" },
                            f.odenecekTL?.let { Bicim.tl(it) },
                        ).joinToString(" · ").ifEmpty { "Tutar girilmedi" },
                    )
                },
                trailingContent = {
                    IconButton(onClick = { silinecek = { vm.faturaSil(f) } }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Sil")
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

@Composable
private fun BosSatir(metin: String) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.Center) {
        Text(metin, style = MaterialTheme.typography.bodyMedium)
    }
}
