package id.halaqohku.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {
    private val idLocale = Locale.forLanguageTag("id-ID")
    private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", idLocale)
    private val shortDateYearFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)
    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", idLocale)

    fun todayIso(): String = LocalDate.now().format(isoFormatter)

    fun nowTimeLabel(): String = LocalTime.now().format(timeFormatter)

    fun parseIso(iso: String): LocalDate = runCatching {
        LocalDate.parse(iso, isoFormatter)
    }.getOrElse { LocalDate.now() }

    fun toIso(date: LocalDate): String = date.format(isoFormatter)

    fun isoToUtcMillis(iso: String): Long =
        parseIso(iso).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun utcMillisToIso(millis: Long): String =
        toIso(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())

    fun formatDisplayDate(iso: String): String {
        val date = parseIso(iso)
        val today = LocalDate.now()
        return when (date) {
            today -> "Hari ini · ${date.format(shortDateFormatter)}"
            today.minusDays(1) -> "Kemarin · ${date.format(shortDateFormatter)}"
            today.plusDays(1) -> "Besok · ${date.format(shortDateFormatter)}"
            else -> date.format(shortDateYearFormatter)
        }
    }

    fun formatShortDate(iso: String): String = parseIso(iso).format(shortDateFormatter)

    fun formatMonthLabel(iso: String): String {
        val ym = YearMonth.from(parseIso(iso))
        return ym.atDay(1).format(monthFormatter)
    }

    fun monthPrefix(iso: String): String {
        val date = parseIso(iso)
        return String.format(Locale.US, "%04d-%02d", date.year, date.monthValue)
    }

    fun shiftDays(iso: String, deltaDays: Long): String = toIso(parseIso(iso).plusDays(deltaDays))

    fun shiftMonths(iso: String, deltaMonths: Long): String = toIso(parseIso(iso).plusMonths(deltaMonths))
}
