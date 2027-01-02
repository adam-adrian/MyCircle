package id.halaqohku.app.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.halaqohku.app.data.HalaqohRepository
import id.halaqohku.app.data.db.AttendanceEntity
import id.halaqohku.app.data.db.AttendanceStatus
import id.halaqohku.app.data.db.LastSetoranDateInfo
import id.halaqohku.app.data.db.LastZiyadahInfo
import id.halaqohku.app.data.db.Marhalah
import id.halaqohku.app.data.db.SantriEntity
import id.halaqohku.app.data.db.SetoranEntryEntity
import id.halaqohku.app.util.DateUtils
import id.halaqohku.app.util.QuranPages
import java.time.YearMonth
import kotlin.math.roundToInt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StatRangePreset(val label: String) {
    LAST_7_DAYS("7 Hari"),
    LAST_30_DAYS("30 Hari"),
    SEMESTER("Semester"),
    ALL("Semua")
}

enum class StatChartMetric(val label: String) {
    ZIYADAH("Ziyadah"),
    MUROJAAH("Murojaah"),
    WIRID("Wirid"),
    KEHADIRAN("Hadir")
}

enum class StatSantriSort(val label: String) {
    ZIYADAH("Urut Ziyadah"),
    MUROJAAH("Urut Murojaah"),
    WIRID("Urut Wirid"),
    KEHADIRAN("Urut Hadir")
}

data class StatDateRange(
    val startIso: String?,
    val endIso: String?,
    val preset: StatRangePreset?
) {
    fun displayLabel(): String {
        if (startIso == null || endIso == null) return "Semua riwayat tercatat"
        if (startIso == endIso) return DateUtils.formatShortDateWithYearIfNeeded(startIso)
        val sDate = DateUtils.parseIso(startIso)
        val eDate = DateUtils.parseIso(endIso)
        return if (sDate.year == eDate.year) {
            "${DateUtils.formatShortDate(startIso)} – ${DateUtils.formatShortDateWithYearIfNeeded(endIso)}"
        } else {
            "${DateUtils.formatShortDateWithYear(startIso)} – ${DateUtils.formatShortDateWithYear(endIso)}"
        }
    }
}

data class StatChartPoint(
    val label: String,
    val calloutLabel: String = label,
    val ziyadah: Int,
    val murojaah: Int,
    val wirid: Int,
    val kehadiranPct: Int
) {
    fun valueFor(metric: StatChartMetric): Int = when (metric) {
        StatChartMetric.ZIYADAH -> ziyadah
        StatChartMetric.MUROJAAH -> murojaah
        StatChartMetric.WIRID -> wirid
        StatChartMetric.KEHADIRAN -> kehadiranPct
    }
}

data class SantriStatItem(
    val santri: SantriEntity,
    val lastZiyadahPage: Int?,
    val daysSinceLastSetoran: Long?,
    val ziyadahPages: Int,
    val ziyadahCount: Int,
    val murojaahPages: Int,
    val wiridJuzCount: Int,
    val hadir: Int,
    val sakit: Int,
    val izin: Int,
    val alpha: Int,
    val attendancePct: Int?,
    val ziyadahByJuz: List<Pair<Int, Int>>,
    val wiridByJuz: List<Pair<Int, Int>>,
    val attentionReason: String?
) {
    val positionLabel: String
        get() = lastZiyadahPage?.let { page ->
            "J${QuranPages.juzForPage(page)} · Hal ${QuranPages.pageInJuz(page)}"
        } ?: "Belum setor"
}

data class StatistikUiState(
    val range: StatDateRange = defaultRange(StatRangePreset.LAST_7_DAYS, DateUtils.todayIso()),
    val chartMetric: StatChartMetric = StatChartMetric.ZIYADAH,
    val sortBy: StatSantriSort = StatSantriSort.ZIYADAH,
    val activeSantriCount: Int = 0,
    val totalZiyadahPages: Int = 0,
    val totalZiyadahCount: Int = 0,
    val ziyadahDeltaPct: Int? = null,
    val deltaComparisonLabel: String = "",
    val totalMurojaahPages: Int = 0,
    val totalWiridJuz: Int = 0,
    val attendancePct: Int? = null,
    val totalHadir: Int = 0,
    val totalSakit: Int = 0,
    val totalIzin: Int = 0,
    val totalAlpha: Int = 0,
    val chartPoints: List<StatChartPoint> = emptyList(),
    val selectedBarIndex: Int = 0,
    val bucketCaption: String = "",
    val attentionList: List<SantriStatItem> = emptyList(),
    val santriStats: List<SantriStatItem> = emptyList(),
    val isLoading: Boolean = true
) {
    val hasAnyActivity: Boolean
        get() = totalZiyadahPages > 0 ||
            totalMurojaahPages > 0 ||
            totalWiridJuz > 0 ||
            (totalHadir + totalSakit + totalIzin + totalAlpha) > 0
}

sealed interface StatistikUiEvent {
    data class CopyText(val text: String, val toastMessage: String) : StatistikUiEvent
    data class ShowMessage(val text: String) : StatistikUiEvent
}

private fun defaultRange(preset: StatRangePreset, todayIso: String): StatDateRange {
    return when (preset) {
        StatRangePreset.LAST_7_DAYS -> StatDateRange(
            startIso = DateUtils.shiftDays(todayIso, -6),
            endIso = todayIso,
            preset = preset
        )
        StatRangePreset.LAST_30_DAYS -> StatDateRange(
            startIso = DateUtils.shiftDays(todayIso, -29),
            endIso = todayIso,
            preset = preset
        )
        StatRangePreset.SEMESTER -> {
            val today = DateUtils.parseIso(todayIso)
            val (start, end) = if (today.monthValue >= 7) {
                "${today.year}-07-01" to "${today.year}-12-31"
            } else {
                "${today.year}-01-01" to "${today.year}-06-30"
            }
            StatDateRange(startIso = start, endIso = end, preset = preset)
        }
        StatRangePreset.ALL -> StatDateRange(startIso = null, endIso = null, preset = preset)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class StatistikViewModel(
    private val repository: HalaqohRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private companion object {
        const val KEY_PRESET = "stat_preset"
        const val KEY_START_ISO = "stat_start_iso"
        const val KEY_END_ISO = "stat_end_iso"
        const val KEY_CHART_METRIC = "stat_chart_metric"
        const val KEY_SORT_BY = "stat_sort_by"
        const val KEY_SELECTED_BAR = "stat_selected_bar"
        const val PRESET_CUSTOM = "CUSTOM"
    }

    private val todayFlow = MutableStateFlow(DateUtils.todayIso())
    private val selectedRange = MutableStateFlow(restoreInitialRange(todayFlow.value))
    private val chartMetric = MutableStateFlow(
        savedStateHandle.get<String>(KEY_CHART_METRIC)
            ?.let { runCatching { StatChartMetric.valueOf(it) }.getOrNull() }
            ?: StatChartMetric.ZIYADAH
    )
    private val sortBy = MutableStateFlow(
        savedStateHandle.get<String>(KEY_SORT_BY)
            ?.let { runCatching { StatSantriSort.valueOf(it) }.getOrNull() }
            ?: StatSantriSort.ZIYADAH
    )
    private val selectedBarIndex = MutableStateFlow(
        savedStateHandle.get<Int>(KEY_SELECTED_BAR) ?: -1
    )

    private val _events = Channel<StatistikUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private fun restoreInitialRange(todayIso: String): StatDateRange {
        val presetRaw = savedStateHandle.get<String>(KEY_PRESET)
        if (presetRaw == PRESET_CUSTOM) {
            val start = savedStateHandle.get<String>(KEY_START_ISO)
            val end = savedStateHandle.get<String>(KEY_END_ISO)
            if (!start.isNullOrBlank() && !end.isNullOrBlank()) {
                return StatDateRange(startIso = start, endIso = end, preset = null)
            }
        }
        val preset = presetRaw?.let { runCatching { StatRangePreset.valueOf(it) }.getOrNull() }
            ?: StatRangePreset.LAST_7_DAYS
        return defaultRange(preset, todayIso)
    }

    private val rangeDataFlow = selectedRange.flatMapLatest { range ->
        val prevFlow: Flow<Int?> = previousPeriodRange(range)?.let { (pStart, pEnd) ->
            repository.observeActiveZiyadahPagesInRange(pStart, pEnd)
        } ?: flowOf(null)

        combine(
            repository.observeActiveSetoranInRange(range.startIso, range.endIso),
            repository.observeActiveNonHolidayAttendanceInRange(range.startIso, range.endIso),
            prevFlow
        ) { setoranList, attList, prevZiyadah ->
            RangeRawData(
                range = range,
                setoranList = setoranList,
                attendanceList = attList,
                prevPeriodZiyadah = prevZiyadah
            )
        }
    }

    private val lastSetoranDateFlow = todayFlow.flatMapLatest { today ->
        repository.observeLastSetoranDatePerSantri(today)
    }

    private val uiMetaFlow = combine(
        chartMetric,
        sortBy,
        todayFlow,
        selectedBarIndex
    ) { metric, sort, today, barIdx ->
        UiMeta(metric = metric, sort = sort, todayIso = today, selectedBarIdx = barIdx)
    }

    val uiState: StateFlow<StatistikUiState> = combine(
        repository.observeSantri(),
        repository.observeLatestZiyadah(),
        lastSetoranDateFlow,
        rangeDataFlow,
        uiMetaFlow
    ) { activeSantri, latestZiyadah, lastDates, rangeData, meta ->
        buildUiState(
            activeSantri = activeSantri,
            latestZiyadah = latestZiyadah,
            lastDates = lastDates,
            rangeData = rangeData,
            metric = meta.metric,
            sort = meta.sort,
            todayIso = meta.todayIso,
            requestedBarIndex = meta.selectedBarIdx
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = StatistikUiState()
    )

    fun syncToday(todayIso: String) {
        if (todayFlow.value == todayIso) return
        todayFlow.value = todayIso
        val currentPreset = selectedRange.value.preset
        if (currentPreset != null && currentPreset != StatRangePreset.ALL) {
            val nextRange = defaultRange(currentPreset, todayIso)
            if (nextRange != selectedRange.value) {
                selectedRange.value = nextRange
                selectedBarIndex.value = -1
                savedStateHandle[KEY_SELECTED_BAR] = -1
            }
        }
    }

    fun selectPreset(preset: StatRangePreset) {
        val nextRange = defaultRange(preset, todayFlow.value)
        val rangeChanged = nextRange != selectedRange.value
        selectedRange.value = nextRange
        savedStateHandle[KEY_PRESET] = preset.name
        savedStateHandle.remove<String>(KEY_START_ISO)
        savedStateHandle.remove<String>(KEY_END_ISO)
        if (rangeChanged) {
            selectedBarIndex.value = -1
            savedStateHandle[KEY_SELECTED_BAR] = -1
        }
    }

    fun selectCustomRange(startIso: String, endIso: String) {
        val (s, e) = if (startIso <= endIso) startIso to endIso else endIso to startIso
        val nextRange = StatDateRange(startIso = s, endIso = e, preset = null)
        val rangeChanged = nextRange != selectedRange.value
        selectedRange.value = nextRange
        savedStateHandle[KEY_PRESET] = PRESET_CUSTOM
        savedStateHandle[KEY_START_ISO] = s
        savedStateHandle[KEY_END_ISO] = e
        if (rangeChanged) {
            selectedBarIndex.value = -1
            savedStateHandle[KEY_SELECTED_BAR] = -1
        }
    }

    fun selectChartMetric(metric: StatChartMetric) {
        chartMetric.value = metric
        savedStateHandle[KEY_CHART_METRIC] = metric.name
    }

    fun selectSort(sort: StatSantriSort) {
        sortBy.value = sort
        savedStateHandle[KEY_SORT_BY] = sort.name
    }

    fun selectBar(index: Int) {
        selectedBarIndex.value = index
        savedStateHandle[KEY_SELECTED_BAR] = index
    }

    fun copyWaRecap() {
        val state = uiState.value
        viewModelScope.launch {
            if (!state.hasAnyActivity) {
                _events.send(StatistikUiEvent.ShowMessage("Belum ada data pada rentang ini"))
                return@launch
            }
            val attLine = if (state.attendancePct != null) {
                "${state.attendancePct}% (H:${state.totalHadir} S:${state.totalSakit} I:${state.totalIzin} A:${state.totalAlpha})"
            } else {
                "Belum ada data"
            }
            val topList = state.santriStats
                .sortedWith(compareByDescending<SantriStatItem> { it.ziyadahPages }.thenBy { it.santri.name.lowercase() })
                .filter { it.ziyadahPages > 0 }
                .take(3)

            val sb = StringBuilder()
            sb.appendLine("*Rekap HalaqohKu (${state.range.displayLabel()})*")
            sb.appendLine("• Total Ziyadah: ${state.totalZiyadahPages} hal (${state.totalZiyadahCount}× setoran)")
            sb.appendLine("• Total Murojaah: ${state.totalMurojaahPages} hal")
            sb.appendLine("• Total Wirid: ${state.totalWiridJuz} juz")
            sb.append("• Kehadiran: $attLine")
            if (topList.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine()
                sb.appendLine("*Ziyadah Terbanyak:*")
                topList.forEachIndexed { idx, item ->
                    sb.append("${idx + 1}. ${item.santri.name} (${item.ziyadahPages} hal)")
                    if (idx < topList.lastIndex) sb.appendLine()
                }
            }
            _events.send(
                StatistikUiEvent.CopyText(
                    text = sb.toString(),
                    toastMessage = "Rekap WA statistik disalin"
                )
            )
        }
    }

    private fun previousPeriodRange(range: StatDateRange): Pair<String, String>? {
        val start = range.startIso ?: return null
        val end = range.endIso ?: return null
        if (range.preset == StatRangePreset.SEMESTER) return null
        val spanDays = DateUtils.daysBetween(start, end) + 1L
        if (spanDays !in 1L..90L) return null
        val prevEnd = DateUtils.shiftDays(start, -1)
        val prevStart = DateUtils.shiftDays(prevEnd, -(spanDays - 1L))
        return prevStart to prevEnd
    }

    private fun buildUiState(
        activeSantri: List<SantriEntity>,
        latestZiyadah: List<LastZiyadahInfo>,
        lastDates: List<LastSetoranDateInfo>,
        rangeData: RangeRawData,
        metric: StatChartMetric,
        sort: StatSantriSort,
        todayIso: String,
        requestedBarIndex: Int
    ): StatistikUiState {
        val latestMap = latestZiyadah.associate { it.santriId to it.zEnd }
        val lastDateMap = lastDates.associate { it.santriId to it.lastDateIso }
        val setoranBySantri = rangeData.setoranList.groupBy { it.santriId }
        val attBySantri = rangeData.attendanceList.groupBy { it.santriId }

        val items = activeSantri.map { santri ->
            val sEntries = setoranBySantri[santri.id].orEmpty()
            val aEntries = attBySantri[santri.id].orEmpty()

            var zPages = 0
            var zCount = 0
            var mPages = 0
            var wCount = 0
            val zByJuzMap = mutableMapOf<Int, Int>()
            val wByJuzMap = mutableMapOf<Int, Int>()

            sEntries.forEach { e ->
                if (e.zStart != null && e.zEnd != null && e.zCount > 0) {
                    zPages += e.zCount
                    zCount += 1
                    val sPage = e.zStart.coerceIn(QuranPages.MIN_PAGE, QuranPages.MAX_PAGE)
                    val ePage = e.zEnd.coerceIn(sPage, QuranPages.MAX_PAGE)
                    for (p in sPage..ePage) {
                        val j = QuranPages.juzForPage(p)
                        zByJuzMap[j] = (zByJuzMap[j] ?: 0) + 1
                    }
                }
                mPages += e.murojaahTotalPages
                val wJuz = QuranPages.parseWiridJuz(e.wiridJuz)
                wCount += wJuz.size
                wJuz.forEach { j -> wByJuzMap[j] = (wByJuzMap[j] ?: 0) + 1 }
            }

            var h = 0
            var s = 0
            var i = 0
            var a = 0
            aEntries.forEach { att ->
                when (att.status) {
                    AttendanceStatus.H -> h++
                    AttendanceStatus.S -> s++
                    AttendanceStatus.I -> i++
                    AttendanceStatus.A -> a++
                }
            }
            val attTotal = h + s + i + a
            val attPct = if (attTotal > 0) ((h * 100f) / attTotal).roundToInt() else null

            val lastDate = lastDateMap[santri.id]
            val daysSince = lastDate?.let { DateUtils.daysBetween(it, todayIso).coerceAtLeast(0L) }
            val reasons = buildList {
                if (daysSince == null) {
                    add("Belum pernah setor")
                } else if (daysSince >= 3L) {
                    add("Belum setor $daysSince hari")
                }
                if (a >= 2) {
                    add("${a}× Alpha")
                }
            }

            val zByJuzSorted = if (santri.marhalah == Marhalah.TAMHIDI) {
                zByJuzMap.entries.sortedByDescending { it.key }.map { it.key to it.value }
            } else {
                zByJuzMap.entries.sortedBy { it.key }.map { it.key to it.value }
            }
            val wByJuzSorted = if (santri.marhalah == Marhalah.TAMHIDI) {
                wByJuzMap.entries.sortedByDescending { it.key }.map { it.key to it.value }
            } else {
                wByJuzMap.entries.sortedBy { it.key }.map { it.key to it.value }
            }

            SantriStatItem(
                santri = santri,
                lastZiyadahPage = latestMap[santri.id],
                daysSinceLastSetoran = daysSince,
                ziyadahPages = zPages,
                ziyadahCount = zCount,
                murojaahPages = mPages,
                wiridJuzCount = wCount,
                hadir = h,
                sakit = s,
                izin = i,
                alpha = a,
                attendancePct = attPct,
                ziyadahByJuz = zByJuzSorted,
                wiridByJuz = wByJuzSorted,
                attentionReason = reasons.takeIf { it.isNotEmpty() }?.joinToString(" · ")
            )
        }

        val totalZ = items.sumOf { it.ziyadahPages }
        val totalZCount = items.sumOf { it.ziyadahCount }
        val totalM = items.sumOf { it.murojaahPages }
        val totalW = items.sumOf { it.wiridJuzCount }
        val sumH = items.sumOf { it.hadir }
        val sumS = items.sumOf { it.sakit }
        val sumI = items.sumOf { it.izin }
        val sumA = items.sumOf { it.alpha }
        val attSum = sumH + sumS + sumI + sumA
        val overallAttPct = if (attSum > 0) ((sumH * 100f) / attSum).roundToInt() else null

        val prevZ = rangeData.prevPeriodZiyadah
        val deltaPct = if (prevZ != null && prevZ > 0) {
            (((totalZ - prevZ) * 100f) / prevZ).roundToInt()
        } else null
        val deltaLabel = when (rangeData.range.preset) {
            StatRangePreset.LAST_7_DAYS -> "vs pekan lalu"
            StatRangePreset.LAST_30_DAYS -> "vs 30 hari lalu"
            else -> "vs sebelumnya"
        }

        val attention = items
            .filter { it.attentionReason != null }
            .sortedWith(
                compareByDescending<SantriStatItem> { it.alpha >= 2 }
                    .thenByDescending { it.daysSinceLastSetoran ?: Long.MAX_VALUE }
                    .thenBy { it.santri.name.lowercase() }
            )

        val sortedItems = when (sort) {
            StatSantriSort.ZIYADAH -> items.sortedWith(
                compareByDescending<SantriStatItem> { it.ziyadahPages }
                    .thenByDescending { it.murojaahPages }
                    .thenBy { it.santri.name.lowercase() }
            )
            StatSantriSort.MUROJAAH -> items.sortedWith(
                compareByDescending<SantriStatItem> { it.murojaahPages }
                    .thenByDescending { it.ziyadahPages }
                    .thenBy { it.santri.name.lowercase() }
            )
            StatSantriSort.WIRID -> items.sortedWith(
                compareByDescending<SantriStatItem> { it.wiridJuzCount }
                    .thenByDescending { it.ziyadahPages }
                    .thenBy { it.santri.name.lowercase() }
            )
            StatSantriSort.KEHADIRAN -> items.sortedWith(
                compareByDescending<SantriStatItem> { it.attendancePct ?: -1 }
                    .thenBy { it.alpha }
                    .thenBy { it.santri.name.lowercase() }
            )
        }

        val (chartPoints, bucketCaption) = buildChartSeries(
            range = rangeData.range,
            setoranList = rangeData.setoranList,
            attendanceList = rangeData.attendanceList,
            todayIso = todayIso
        )
        val resolvedBarIndex = when {
            chartPoints.isEmpty() -> 0
            requestedBarIndex in chartPoints.indices -> requestedBarIndex
            else -> chartPoints.lastIndex
        }

        return StatistikUiState(
            range = rangeData.range,
            chartMetric = metric,
            sortBy = sort,
            activeSantriCount = activeSantri.size,
            totalZiyadahPages = totalZ,
            totalZiyadahCount = totalZCount,
            ziyadahDeltaPct = deltaPct,
            deltaComparisonLabel = deltaLabel,
            totalMurojaahPages = totalM,
            totalWiridJuz = totalW,
            attendancePct = overallAttPct,
            totalHadir = sumH,
            totalSakit = sumS,
            totalIzin = sumI,
            totalAlpha = sumA,
            chartPoints = chartPoints,
            selectedBarIndex = resolvedBarIndex,
            bucketCaption = bucketCaption,
            attentionList = attention,
            santriStats = sortedItems,
            isLoading = false
        )
    }

    private fun buildChartSeries(
        range: StatDateRange,
        setoranList: List<SetoranEntryEntity>,
        attendanceList: List<AttendanceEntity>,
        todayIso: String
    ): Pair<List<StatChartPoint>, String> {
        val allDates = (setoranList.map { it.dateIso } + attendanceList.map { it.dateIso }).sorted()
        val effStart = range.startIso ?: allDates.firstOrNull() ?: DateUtils.shiftDays(todayIso, -6)
        val rawEnd = range.endIso ?: allDates.lastOrNull() ?: todayIso
        val effEnd = if (range.preset == StatRangePreset.SEMESTER && todayIso < rawEnd && todayIso >= effStart) {
            todayIso
        } else {
            rawEnd
        }
        val safeEnd = if (effEnd < effStart) effStart else effEnd
        val spanDays = DateUtils.daysBetween(effStart, safeEnd) + 1L

        val setoranByDate = setoranList.groupBy { it.dateIso }
        val attByDate = attendanceList.groupBy { it.dateIso }

        return when {
            spanDays <= 14L -> {
                val allDays = (0L until spanDays).map { DateUtils.shiftDays(effStart, it) }
                val filteredDays = if (spanDays >= 7L) {
                    allDays.filter { iso ->
                        !DateUtils.isWeekend(iso) ||
                            setoranByDate.containsKey(iso) ||
                            attByDate.containsKey(iso)
                    }.ifEmpty { allDays }
                } else {
                    allDays
                }
                val truncated = filteredDays.size > 7
                val shownDays = if (truncated) filteredDays.takeLast(7) else filteredDays
                val useDayName = shownDays.size <= 7 && spanDays <= 7L
                val points = shownDays.map { iso ->
                    val label = if (useDayName) DateUtils.shortDayName(iso) else DateUtils.dayOfMonth(iso).toString()
                    val callout = if (useDayName) {
                        "${DateUtils.shortDayName(iso)}, ${DateUtils.formatShortDate(iso)}"
                    } else {
                        DateUtils.formatShortDate(iso)
                    }
                    aggregateBucket(label, callout, setoranByDate[iso].orEmpty(), attByDate[iso].orEmpty())
                }
                val caption = if (truncated) "Harian · 7 hari terakhir" else "Harian"
                points to caption
            }

            spanDays <= 62L -> {
                val points = mutableListOf<StatChartPoint>()
                var cursor = effStart
                while (cursor <= safeEnd) {
                    val chunkEnd = minOf(DateUtils.shiftDays(cursor, 6), safeEnd)
                    val chunkSet = setoranList.filter { it.dateIso in cursor..chunkEnd }
                    val chunkAtt = attendanceList.filter { it.dateIso in cursor..chunkEnd }
                    val cDate = DateUtils.parseIso(cursor)
                    val axisLabel = "${cDate.dayOfMonth}/${cDate.monthValue}"
                    val callout = if (cursor == chunkEnd) {
                        DateUtils.formatShortDate(cursor)
                    } else {
                        val eDate = DateUtils.parseIso(chunkEnd)
                        if (cDate.monthValue == eDate.monthValue && cDate.year == eDate.year) {
                            "${cDate.dayOfMonth}–${eDate.dayOfMonth} ${shortMonthId(eDate.monthValue)}"
                        } else {
                            "${DateUtils.formatShortDate(cursor)} – ${DateUtils.formatShortDate(chunkEnd)}"
                        }
                    }
                    points.add(aggregateBucket(axisLabel, callout, chunkSet, chunkAtt))
                    cursor = DateUtils.shiftDays(chunkEnd, 1)
                }
                val truncated = points.size > 7
                val shown = if (truncated) points.takeLast(7) else points
                val caption = if (truncated) "Mingguan · 7 pekan terakhir" else "Mingguan"
                shown to caption
            }

            else -> {
                val startYm = DateUtils.yearMonthOf(effStart)
                val endYm = DateUtils.yearMonthOf(safeEnd)
                val months = mutableListOf<YearMonth>()
                var cur = startYm
                while (!cur.isAfter(endYm)) {
                    months.add(cur)
                    cur = cur.plusMonths(1)
                }
                val truncated = months.size > 6
                val shownMonths = if (truncated) months.takeLast(6) else months
                val points = shownMonths.map { ym ->
                    val prefix = String.format(java.util.Locale.US, "%04d-%02d", ym.year, ym.monthValue)
                    val mSet = setoranList.filter { it.dateIso.startsWith(prefix) }
                    val mAtt = attendanceList.filter { it.dateIso.startsWith(prefix) }
                    val shortMonth = shortMonthId(ym.monthValue)
                    aggregateBucket(shortMonth, "$shortMonth ${ym.year}", mSet, mAtt)
                }
                val caption = if (truncated) "Bulanan · 6 bln terakhir" else "Bulanan"
                points to caption
            }
        }
    }

    private fun aggregateBucket(
        label: String,
        calloutLabel: String,
        setoran: List<SetoranEntryEntity>,
        attendance: List<AttendanceEntity>
    ): StatChartPoint {
        val z = setoran.sumOf { if (it.zStart != null && it.zEnd != null && it.zCount > 0) it.zCount else 0 }
        val m = setoran.sumOf { it.murojaahTotalPages }
        val w = setoran.sumOf { QuranPages.parseWiridJuz(it.wiridJuz).size }
        val h = attendance.count { it.status == AttendanceStatus.H }
        val attPct = if (attendance.isNotEmpty()) ((h * 100f) / attendance.size).roundToInt() else 0
        return StatChartPoint(
            label = label,
            calloutLabel = calloutLabel,
            ziyadah = z,
            murojaah = m,
            wirid = w,
            kehadiranPct = attPct
        )
    }

    private fun shortMonthId(month: Int): String = when (month) {
        1 -> "Jan"
        2 -> "Feb"
        3 -> "Mar"
        4 -> "Apr"
        5 -> "Mei"
        6 -> "Jun"
        7 -> "Jul"
        8 -> "Agu"
        9 -> "Sep"
        10 -> "Okt"
        11 -> "Nov"
        12 -> "Des"
        else -> ""
    }

    private data class UiMeta(
        val metric: StatChartMetric,
        val sort: StatSantriSort,
        val todayIso: String,
        val selectedBarIdx: Int
    )

    private data class RangeRawData(
        val range: StatDateRange,
        val setoranList: List<SetoranEntryEntity>,
        val attendanceList: List<AttendanceEntity>,
        val prevPeriodZiyadah: Int?
    )
}
