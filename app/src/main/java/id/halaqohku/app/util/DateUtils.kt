package id.halaqohku.app.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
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

    fun shortDayName(iso: String): String = when (parseIso(iso).dayOfWeek) {
        DayOfWeek.MONDAY -> "Sen"
        DayOfWeek.TUESDAY -> "Sel"
        DayOfWeek.WEDNESDAY -> "Rab"
        DayOfWeek.THURSDAY -> "Kam"
        DayOfWeek.FRIDAY -> "Jum"
        DayOfWeek.SATURDAY -> "Sab"
        DayOfWeek.SUNDAY -> "Ahd"
    }

    fun isWeekend(iso: String): Boolean {
        val dow = parseIso(iso).dayOfWeek
        return dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY
    }

    fun dayOfMonth(iso: String): Int = parseIso(iso).dayOfMonth

    fun yearMonthOf(iso: String): YearMonth = YearMonth.from(parseIso(iso))

    fun weekStartIso(iso: String): String =
        toIso(parseIso(iso).with(DayOfWeek.MONDAY))

    fun weekDaysIso(iso: String): List<String> {
        val monday = parseIso(iso).with(DayOfWeek.MONDAY)
        return (0L..6L).map { toIso(monday.plusDays(it)) }
    }

    fun weeksBetween(fromIso: String, toIso: String): Long {
        val fromMon = parseIso(fromIso).with(DayOfWeek.MONDAY)
        val toMon = parseIso(toIso).with(DayOfWeek.MONDAY)
        return ChronoUnit.WEEKS.between(fromMon, toMon)
    }

    fun shiftWeeks(iso: String, deltaWeeks: Long): String =
        toIso(parseIso(iso).plusWeeks(deltaWeeks))

    fun monthWindowRange(ym: YearMonth): Pair<String, String> {
        val start = ym.atDay(1).minusDays(7)
        val end = ym.atEndOfMonth().plusDays(7)
        return toIso(start) to toIso(end)
    }

    fun daysBetween(fromIso: String, toIso: String): Long =
        ChronoUnit.DAYS.between(parseIso(fromIso), parseIso(toIso))

    fun formatDisplayDate(iso: String): String {
        val date = parseIso(iso)
        val today = LocalDate.now()
        return when (date) {
            today -> "Hari ini · ${date.format(shortDateFormatter)}"
            today.minusDays(1) -> "Kemarin · ${date.format(shortDateFormatter)}"
            today.plusDays(1) -> "Besok · ${date.format(shortDateFormatter)}"
            else -> if (date.year == today.year) {
                "${shortDayName(iso)} · ${date.format(shortDateFormatter)}"
            } else {
                date.format(shortDateYearFormatter)
            }
        }
    }

    fun formatShortDate(iso: String): String = parseIso(iso).format(shortDateFormatter)

    fun formatShortDateWithYear(iso: String): String = parseIso(iso).format(shortDateYearFormatter)

    fun formatShortDateWithYearIfNeeded(iso: String): String {
        val date = parseIso(iso)
        return if (date.year == LocalDate.now().year) {
            date.format(shortDateFormatter)
        } else {
            date.format(shortDateYearFormatter)
        }
    }

    fun formatMonthLabel(iso: String): String = formatMonthLabel(YearMonth.from(parseIso(iso)))

    fun formatMonthLabel(ym: YearMonth): String =
        ym.atDay(1).format(monthFormatter).replaceFirstChar { it.uppercase(idLocale) }

    fun monthPrefix(iso: String): String {
        val date = parseIso(iso)
        return String.format(Locale.US, "%04d-%02d", date.year, date.monthValue)
    }

    fun shiftDays(iso: String, deltaDays: Long): String = toIso(parseIso(iso).plusDays(deltaDays))

    fun shiftMonths(iso: String, deltaMonths: Long): String = toIso(parseIso(iso).plusMonths(deltaMonths))
}
