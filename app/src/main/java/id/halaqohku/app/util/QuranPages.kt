package id.halaqohku.app.util

/**
 * Standard 15-line Madinah Mushaf (604 pages, 30 juz) lookup utilities.
 */
object QuranPages {
    const val MIN_PAGE = 1
    const val MAX_PAGE = 604
    const val MIN_JUZ = 1
    const val MAX_JUZ = 30

    // Starting page number for Juz 1..30 in the standard Madinah Mushaf.
    private val juzStartPages = intArrayOf(
        1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
        201, 222, 242, 262, 282, 302, 322, 342, 362, 382,
        402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    )

    fun juzForPage(page: Int): Int {
        val clamped = page.coerceIn(MIN_PAGE, MAX_PAGE)
        var juz = 1
        for (i in juzStartPages.indices) {
            if (clamped >= juzStartPages[i]) {
                juz = i + 1
            } else {
                break
            }
        }
        return juz
    }

    fun startPageOfJuz(juz: Int): Int {
        val clamped = juz.coerceIn(MIN_JUZ, MAX_JUZ)
        return juzStartPages[clamped - 1]
    }

    fun endPageOfJuz(juz: Int): Int {
        val clamped = juz.coerceIn(MIN_JUZ, MAX_JUZ)
        return if (clamped == MAX_JUZ) MAX_PAGE else juzStartPages[clamped] - 1
    }

    /**
     * Suggests the next starting page after [lastEndPage], jumping to the next juz start
     * when the previous page finished a juz, and wrapping 604 -> 1.
     */
    fun defaultNextZiyadahStart(lastEndPage: Int?): Int {
        if (lastEndPage == null) return MIN_PAGE
        val clamped = lastEndPage.coerceIn(MIN_PAGE, MAX_PAGE)
        val currentJuz = juzForPage(clamped)
        return if (clamped >= endPageOfJuz(currentJuz)) {
            if (currentJuz >= MAX_JUZ) MIN_PAGE else juzStartPages[currentJuz]
        } else {
            clamped + 1
        }
    }

    data class ZiyadahRange(
        val start: Int,
        val end: Int,
        val count: Int,
        val juzStart: Int,
        val juzEnd: Int,
        val notation: String
    ) {
        fun formatConversion(): String {
            val juzText = if (juzStart == juzEnd) "Juz $juzStart" else "Juz $juzStart-$juzEnd"
            val halText = if (start == end) "Hal. $start" else "Hal. $start-$end"
            return "$juzText $halText"
        }
    }

    sealed interface ZiyadahParseResult {
        data object Empty : ZiyadahParseResult
        data class Error(val message: String) : ZiyadahParseResult
        data class Valid(val range: ZiyadahRange) : ZiyadahParseResult
    }

    fun parseZiyadahRange(startRaw: String, endRaw: String): ZiyadahParseResult {
        val sClean = startRaw.trim()
        val eClean = endRaw.trim()
        if (sClean.isEmpty() && eClean.isEmpty()) return ZiyadahParseResult.Empty
        if (!Regex("^\\d{1,3}$").matches(sClean) || (eClean.isNotEmpty() && !Regex("^\\d{1,3}$").matches(eClean))) {
            return ZiyadahParseResult.Error("Masukkan angka halaman 1–604")
        }
        val start = sClean.toInt()
        val end = if (eClean.isNotEmpty()) eClean.toInt() else start
        if (start !in MIN_PAGE..MAX_PAGE || end !in MIN_PAGE..MAX_PAGE) {
            return ZiyadahParseResult.Error("Rentang halaman harus 1–604")
        }
        if (end < start) {
            return ZiyadahParseResult.Error("Halaman akhir lebih kecil dari mulai")
        }
        val count = end - start + 1
        val juzStart = juzForPage(start)
        val juzEnd = juzForPage(end)
        val notation = if (count > 1) "$start+${count - 1}" else "$start"
        return ZiyadahParseResult.Valid(
            ZiyadahRange(
                start = start,
                end = end,
                count = count,
                juzStart = juzStart,
                juzEnd = juzEnd,
                notation = notation
            )
        )
    }

    /**
     * Parses a comma-separated wirid juz string such as "1, 2" into sorted unique ints (1..30).
     */
    fun parseWiridJuz(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",", ";", " ")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in MIN_JUZ..MAX_JUZ }
            .distinct()
            .sorted()
    }

    fun formatWiridJuz(juzList: List<Int>): String {
        return juzList.filter { it in MIN_JUZ..MAX_JUZ }
            .distinct()
            .sorted()
            .joinToString(", ")
    }

    /**
     * Caps displayed wirid juz to 3 items and appends "+ N Juz" when more than 3 are selected.
     */
    fun formatWiridSummary(juzList: List<Int>): String {
        val sorted = juzList.filter { it in MIN_JUZ..MAX_JUZ }.distinct().sorted()
        if (sorted.isEmpty()) return ""
        return if (sorted.size <= 3) {
            "Juz ${sorted.joinToString(", ")}"
        } else {
            val shown = sorted.take(3).joinToString(", ")
            val extra = sorted.size - 3
            "Juz $shown + $extra Juz"
        }
    }
}
