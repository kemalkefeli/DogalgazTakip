package com.kemalkefeli.dogalgaztakip.data.db

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/** Tarihler ISO metin olarak saklanır; SQL'de sıralama ve karşılaştırma doğru çalışır. */
class Donusturuculer {
    @TypeConverter fun localDateYaz(d: LocalDate?): String? = d?.toString()
    @TypeConverter fun localDateOku(s: String?): LocalDate? = s?.let(LocalDate::parse)

    @TypeConverter fun localTimeYaz(t: LocalTime?): String? = t?.toString()
    @TypeConverter fun localTimeOku(s: String?): LocalTime? = s?.let(LocalTime::parse)

    @TypeConverter fun instantYaz(i: Instant?): Long? = i?.toEpochMilli()
    @TypeConverter fun instantOku(ms: Long?): Instant? = ms?.let(Instant::ofEpochMilli)
}
