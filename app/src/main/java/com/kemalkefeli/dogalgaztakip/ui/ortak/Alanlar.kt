package com.kemalkefeli.dogalgaztakip.ui.ortak

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Salt okunur alan; dokununca [onClick] çalışır (seçim diyalogları için). */
@Composable
private fun TiklanirAlan(
    deger: String,
    etiket: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ikon: @Composable (() -> Unit)? = null,
    destekMetni: String? = null,
) {
    Box(modifier) {
        OutlinedTextField(
            value = deger,
            onValueChange = {},
            readOnly = true,
            label = { Text(etiket) },
            trailingIcon = ikon,
            supportingText = destekMetni?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            Modifier
                .matchParentSize()
                .clickable(onClick = onClick),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TarihAlani(
    etiket: String,
    tarih: LocalDate?,
    onSecildi: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var acik by remember { mutableStateOf(false) }
    TiklanirAlan(
        deger = tarih?.let(Bicim::tarih).orEmpty(),
        etiket = etiket,
        onClick = { acik = true },
        modifier = modifier,
        ikon = { Icon(Icons.Default.DateRange, contentDescription = null) },
    )
    if (acik) {
        // DatePicker UTC milisaniye ile çalışır.
        val durum = rememberDatePickerState(
            initialSelectedDateMillis = (tarih ?: LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { acik = false },
            confirmButton = {
                TextButton(onClick = {
                    durum.selectedDateMillis?.let {
                        onSecildi(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    acik = false
                }) { Text("Tamam") }
            },
            dismissButton = { TextButton(onClick = { acik = false }) { Text("Vazgeç") } },
        ) {
            DatePicker(state = durum)
        }
    }
}

/**
 * Seçim alanı: dokununca tam yükseklikte alt sayfa açılır. Seçenek çoksa (iller gibi) üstte arama
 * kutusu olur; arama Türkçe harflere duyarsızdır ("istanbul", "Istanbul", "İstanbul" aynı).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SecimAlani(
    etiket: String,
    secili: T?,
    secenekler: List<T>,
    yazi: (T) -> String,
    onSecildi: (T) -> Unit,
    modifier: Modifier = Modifier,
    destekMetni: String? = null,
) {
    var acik by remember { mutableStateOf(false) }
    TiklanirAlan(
        deger = secili?.let(yazi).orEmpty(),
        etiket = etiket,
        onClick = { acik = true },
        modifier = modifier,
        ikon = { Icon(Icons.Default.KeyboardArrowDown, contentDescription = null) },
        destekMetni = destekMetni,
    )
    if (acik) {
        val sayfa = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val kapsam = rememberCoroutineScope()
        fun kapat(sonra: () -> Unit = {}) {
            kapsam.launch { sayfa.hide() }.invokeOnCompletion {
                acik = false
                sonra()
            }
        }
        var arama by remember { mutableStateOf("") }
        val aranabilir = secenekler.size > 10
        val anahtar = aramaAnahtari(arama)
        val liste = remember(secenekler, anahtar) {
            if (anahtar.isEmpty()) secenekler
            else secenekler.filter { aramaAnahtari(yazi(it)).contains(anahtar) }
                .sortedBy { if (aramaAnahtari(yazi(it)).startsWith(anahtar)) 0 else 1 }
        }

        ModalBottomSheet(
            onDismissRequest = { acik = false },
            sheetState = sayfa,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(Modifier.fillMaxWidth().imePadding()) {
                Text(
                    etiket + " seç",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
                if (aranabilir) {
                    TextField(
                        value = arama,
                        onValueChange = { arama = it },
                        placeholder = { Text("Ara") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = if (arama.isNotEmpty()) {
                            {
                                IconButton(onClick = { arama = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Aramayı temizle")
                                }
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
                if (liste.isEmpty()) {
                    Text(
                        "Sonuç yok",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp),
                    )
                }
                LazyColumn(
                    Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
                ) {
                    items(liste) { s ->
                        val seciliMi = s == secili
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (seciliMi) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                )
                                .clickable { kapat { onSecildi(s) } }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                yazi(s),
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (seciliMi) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (seciliMi) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            if (seciliMi) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Seçili",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Küçük harf + Türkçe harfleri sadeleştirir: "İzmir" → "izmir", "Çanakkale" → "canakkale". */
private fun aramaAnahtari(metin: String): String =
    metin.trim().lowercase(Bicim.tr)
        .replace('ı', 'i').replace('ç', 'c').replace('ğ', 'g')
        .replace('ö', 'o').replace('ş', 's').replace('ü', 'u')
        .replace("i̇", "i") // "İ".lowercase() bazı ortamlarda i + birleşik nokta verir

@Composable
fun SayiAlani(
    etiket: String,
    deger: String,
    onDegisti: (String) -> Unit,
    modifier: Modifier = Modifier,
    ondalikli: Boolean = true,
    destekMetni: String? = null,
    hata: Boolean = false,
) {
    OutlinedTextField(
        value = deger,
        onValueChange = onDegisti,
        label = { Text(etiket) },
        singleLine = true,
        isError = hata,
        supportingText = destekMetni?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (ondalikli) KeyboardType.Decimal else KeyboardType.Number,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}
