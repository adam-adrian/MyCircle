package id.halaqohku.app.util

import id.halaqohku.app.data.db.Marhalah

/**
 * Madinah Mushaf (604 pages, 30 juz) lookup utilities aligned with halaqoh-cli mushaf.ts
 * (uniform 20 pages/juz: Juz 1 = 1..21, Juz 2..29 = 20 pages each, Juz 30 = 582..604).
 */
object QuranPages {
    const val MIN_PAGE = 1
    const val MAX_PAGE = 604
    const val MIN_JUZ = 1
    const val MAX_JUZ = 30

    // Starting page number for Juz 1..30 aligned with halaqoh-cli / halaqohmaf.com.
    private val juzStartPages = intArrayOf(
        1, 22, 42, 62, 82, 102, 122, 142, 162, 182,
        202, 222, 242, 262, 282, 302, 322, 342, 362, 382,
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

    /**
     * Returns the 1..20 page index within the juz matching halaqoh-cli mushaf.ts
     * (page 1 -> hal 1, pages 2..21 -> 1..20, pages 582..604 -> min(20, page - 581)).
     */
    fun pageInJuz(page: Int): Int {
        val clamped = page.coerceIn(MIN_PAGE, MAX_PAGE)
        return when {
            clamped == 1 -> 1
            clamped <= 21 -> clamped - 1
            clamped >= 582 -> minOf(20, clamped - 581)
            else -> ((clamped - 2) % 20) + 1
        }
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
     * Suggests the next starting page after [lastEndPage] according to [marhalah]:
     * - Within a juz, pages always advance forward (+1).
     * - After finishing a juz, TAMHIDI steps backward to (juz - 1) start, while ITQON steps forward to (juz + 1) start.
     */
    fun defaultNextZiyadahStart(
        lastEndPage: Int?,
        marhalah: Marhalah = Marhalah.TAMHIDI
    ): Int {
        if (lastEndPage == null) {
            return if (marhalah == Marhalah.TAMHIDI) startPageOfJuz(MAX_JUZ) else MIN_PAGE
        }
        val clamped = lastEndPage.coerceIn(MIN_PAGE, MAX_PAGE)
        val currentJuz = juzForPage(clamped)
        return if (clamped >= endPageOfJuz(currentJuz)) {
            when (marhalah) {
                Marhalah.TAMHIDI -> if (currentJuz <= MIN_JUZ) MIN_PAGE else startPageOfJuz(currentJuz - 1)
                Marhalah.ITQON -> if (currentJuz >= MAX_JUZ) MIN_PAGE else startPageOfJuz(currentJuz + 1)
            }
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
            val pStart = pageInJuz(start)
            val pEnd = pageInJuz(end)
            return when {
                start == end -> "Juz $juzStart Hal. $pStart"
                juzStart == juzEnd -> if (pStart == pEnd) "Juz $juzStart Hal. $pStart" else "Juz $juzStart Hal. $pStart–$pEnd"
                else -> "J$juzStart:$pStart–J$juzEnd:$pEnd"
            }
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
