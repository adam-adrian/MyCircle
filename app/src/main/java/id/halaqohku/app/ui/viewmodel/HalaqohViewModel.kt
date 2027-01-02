package id.halaqohku.app.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.halaqohku.app.data.AppPreferences
import id.halaqohku.app.data.AppSettings
import id.halaqohku.app.data.AttendanceCompletionMode
import id.halaqohku.app.data.HalaqohRepository
import id.halaqohku.app.data.ThemeMode
import id.halaqohku.app.data.ZiyadahSessionItem
import id.halaqohku.app.data.db.AttendanceEntity
import id.halaqohku.app.data.db.AttendanceStatus
import id.halaqohku.app.data.db.Marhalah
import id.halaqohku.app.data.db.SantriEntity
import id.halaqohku.app.data.db.SetoranEntryEntity
import id.halaqohku.app.util.DateUtils
import id.halaqohku.app.util.QuranPages
import java.net.URLDecoder
import java.net.URLEncoder
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AttendanceDayStatus {
    HOLIDAY,
    NONE,
    PARTIAL,
    COMPLETE
}

sealed interface SessionButtonBadge {
    data object None : SessionButtonBadge
    data object Holiday : SessionButtonBadge
    data object Complete : SessionButtonBadge
    data class Partial(val marked: Int, val total: Int) : SessionButtonBadge
}

data class DayActivitySummary(
    val isFullHoliday: Boolean,
    val isHalfHoliday: Boolean,
    val hasSetoran: Boolean,
    val attendanceStatus: AttendanceDayStatus
)

data class SetoranEditorState(
    val santriId: Long,
    val santriNameFallback: String = "",
    val santriMarhalah: Marhalah = Marhalah.TAMHIDI,
    val dateIso: String,
    val hadExisting: Boolean = false,
    val ziyadahSessions: List<ZiyadahSessionItem> = emptyList(),
    val editingSessionIndex: Int? = null,
    val zStartText: String = "",
    val zEndText: String = "",
    val zNoteText: String = "",
    val isZiyadahDraft: Boolean = true,
    val draftHint: String = "",
    val previousLatestZiyadah: Int? = null,
    val prevDayZiyadahPages: Int? = null,
    val mPages: Int = 0,
    val mReps: Int = 0,
    val wiridJuz: List<Int> = emptyList(),
    val isSaving: Boolean = false,
    val isDirty: Boolean = false,
    val initialFingerprint: String = "",
    val validationError: String? = null
) {
    /**
     * Enables Save / Save & Next only when there is at least one valid piece of data to persist
     * (never an empty form, untouched draft alone, invalid Ziyadah range, or cleared editing chip).
     */
    val canSave: Boolean
        get() {
            if (isSaving) return false
            val isEditingExisting = editingSessionIndex != null && editingSessionIndex in ziyadahSessions.indices
            val hasPendingInput = zStartText.isNotBlank() || zEndText.isNotBlank()
            if (isEditingExisting && !hasPendingInput) return false

            val shouldCheckPending = !isZiyadahDraft || isEditingExisting
            val pendingResult = if (shouldCheckPending && hasPendingInput) {
                QuranPages.parseZiyadahRange(zStartText, zEndText)
            } else {
                QuranPages.ZiyadahParseResult.Empty
            }
            if (pendingResult is QuranPages.ZiyadahParseResult.Error) return false

            val hasPendingValidZiyadah = pendingResult is QuranPages.ZiyadahParseResult.Valid
            val hasMurojaah = mPages > 0 && mReps > 0
            val hasStandaloneNote = zNoteText.isNotBlank() && ziyadahSessions.isEmpty()
            return ziyadahSessions.isNotEmpty() ||
                hasPendingValidZiyadah ||
                hasMurojaah ||
                wiridJuz.isNotEmpty() ||
                hasStandaloneNote
        }
}

data class SessionCounts(
    val hadir: Int = 0,
    val sakit: Int = 0,
    val izin: Int = 0,
    val alpha: Int = 0,
    val unmarked: Int = 0
)

data class TodoSantriRow(
    val santri: SantriEntity,
    val daysSinceLastSetoran: Long? // null = never submitted before/on selectedDate
) {
    val isUrgent: Boolean get() = daysSinceLastSetoran != null && daysSinceLastSetoran >= 3L
}

data class DoneSantriDailyRow(
    val santriId: Long,
    val santriName: String,
    val isArchived: Boolean,
    val ziyadahSessions: List<ZiyadahSessionItem>,
    val mPages: Int,
    val mReps: Int,
    val wiridJuz: List<Int>,
    val note: String,
    val lastTimeLabel: String
) {
    val hasMurojaah: Boolean get() = mPages > 0 && mReps > 0
    val totalZiyadahPages: Int get() = ziyadahSessions.sumOf { it.zCount }
    val totalMurojaahPages: Int get() = if (hasMurojaah) mPages * mReps else 0
}

data class CalendarWindowData(
    val month: YearMonth = DateUtils.yearMonthOf(DateUtils.todayIso()),
    val setoranDates: Set<String> = emptySet(),
    val attendanceCountsByDate: Map<String, Map<Int, Int>> = emptyMap(),
    val holidayOverridesByDate: Map<String, Map<Int, Boolean>> = emptyMap(),
    val activeSantriCount: Int = 0,
    val attendanceCompletionMode: AttendanceCompletionMode = AttendanceCompletionMode.PER_SESI
) {
    fun isSessionHoliday(dateIso: String, session: Int): Boolean {
        val override = holidayOverridesByDate[dateIso]?.get(session)
        return override ?: DateUtils.isWeekend(dateIso)
    }

    fun isFullHoliday(dateIso: String): Boolean =
        isSessionHoliday(dateIso, 1) && isSessionHoliday(dateIso, 2)

    fun isHalfHoliday(dateIso: String): Boolean =
        isSessionHoliday(dateIso, 1) != isSessionHoliday(dateIso, 2)

    fun daySummary(dateIso: String): DayActivitySummary {
        val s1Holiday = isSessionHoliday(dateIso, 1)
        val s2Holiday = isSessionHoliday(dateIso, 2)
        val fullHoliday = s1Holiday && s2Holiday
        val halfHoliday = s1Holiday != s2Holiday
        val activeSessions = buildList(2) {
            if (!s1Holiday) add(1)
            if (!s2Holiday) add(2)
        }
        val sessionCounts = attendanceCountsByDate[dateIso].orEmpty()
        val attendanceStatus = if (activeSessions.isEmpty()) {
            AttendanceDayStatus.HOLIDAY
        } else {
            val anyMarked = activeSessions.any { (sessionCounts[it] ?: 0) > 0 }
            if (!anyMarked) {
                AttendanceDayStatus.NONE
            } else {
                val allComplete = activeSessions.all { session ->
                    val count = sessionCounts[session] ?: 0
                    when (attendanceCompletionMode) {
                        AttendanceCompletionMode.PER_SESI -> count > 0
                        AttendanceCompletionMode.SEMUA_SANTRI -> activeSantriCount > 0 && count >= activeSantriCount
                    }
                }
                if (allComplete) AttendanceDayStatus.COMPLETE else AttendanceDayStatus.PARTIAL
            }
        }
        return DayActivitySummary(
            isFullHoliday = fullHoliday,
            isHalfHoliday = halfHoliday,
            hasSetoran = dateIso in setoranDates,
            attendanceStatus = attendanceStatus
        )
    }
}

data class HalaqohUiState(
    val selectedDateIso: String = DateUtils.todayIso(),
    val visibleWeekStartIso: String = DateUtils.weekStartIso(DateUtils.todayIso()),
    val jumpCurrentWeekTick: Int = 0,
    val selectedSession: Int = 1,
    val settings: AppSettings = AppSettings(),
    val santriList: List<SantriEntity> = emptyList(),
    val allSantriNames: Map<Long, String> = emptyMap(),
    val allSantriMarhalah: Map<Long, Marhalah> = emptyMap(),
    val todoSantri: List<TodoSantriRow> = emptyList(),
    val doneSantri: List<DoneSantriDailyRow> = emptyList(),
    val santriDailyBadges: Map<Long, String> = emptyMap(),
    val recordedActiveSantriCount: Int = 0,
    val totalZiyadahSessions: Int = 0,
    val totalZiyadahPages: Int = 0,
    val totalMurojaahPages: Int = 0,
    val attendanceForSession: Map<Long, AttendanceStatus> = emptyMap(),
    val session1MarkedCount: Int = 0,
    val session2MarkedCount: Int = 0,
    val sessionCounts: SessionCounts = SessionCounts(),
    val latestZiyadahMap: Map<Long, Int> = emptyMap(),
    val selectedDateHolidayOverrides: Map<Int, Boolean> = emptyMap(),
    val calendarWindow: CalendarWindowData = CalendarWindowData(),
    val isLoading: Boolean = true
) {
    val isFullHoliday: Boolean get() = isSessionHoliday(1) && isSessionHoliday(2)
    fun isSessionHoliday(session: Int): Boolean =
        selectedDateHolidayOverrides[session] ?: DateUtils.isWeekend(selectedDateIso)

    fun sessionBadge(session: Int): SessionButtonBadge {
        if (isSessionHoliday(session)) return SessionButtonBadge.Holiday
        val marked = if (session == 1) session1MarkedCount else session2MarkedCount
        val total = santriList.size
        if (marked <= 0) return SessionButtonBadge.None
        val isComplete = when (settings.attendanceCompletionMode) {
            AttendanceCompletionMode.PER_SESI -> true
            AttendanceCompletionMode.SEMUA_SANTRI -> total > 0 && marked >= total
        }
        return if (isComplete) SessionButtonBadge.Complete else SessionButtonBadge.Partial(marked, total)
    }
}

sealed interface HalaqohUiEvent {
    data class ShowMessage(val text: String) : HalaqohUiEvent
    data class ShowUndoClearAttendance(
        val text: String,
        val previous: List<AttendanceEntity>
    ) : HalaqohUiEvent
    data class CopyText(val text: String, val toastMessage: String) : HalaqohUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class HalaqohViewModel(
    private val repository: HalaqohRepository,
    private val preferences: AppPreferences,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val selectedDate = MutableStateFlow(
        savedStateHandle.get<String>(KEY_SELECTED_DATE) ?: DateUtils.todayIso()
    )
    private val visibleWeekStart = MutableStateFlow(DateUtils.weekStartIso(selectedDate.value))
    private val jumpCurrentWeekTick = MutableStateFlow(0)
    private val selectedSession = MutableStateFlow(
        savedStateHandle.get<Int>(KEY_SELECTED_SESSION)?.takeIf { it == 1 || it == 2 } ?: 1
    )
    private val calendarMonth = MutableStateFlow(DateUtils.yearMonthOf(selectedDate.value))

    private var openEditorJob: Job? = null

    private val _editorState = MutableStateFlow(restoreEditorState())
    val editorState: StateFlow<SetoranEditorState?> = _editorState.asStateFlow()

    private val _events = Channel<HalaqohUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val attendanceForDate = selectedDate.flatMapLatest { repository.observeAttendanceForDate(it) }
    private val setoranForDate = selectedDate.flatMapLatest { repository.observeSetoranForDate(it) }
    private val lastSetoranDateMap = selectedDate.flatMapLatest { repository.observeLastSetoranDatePerSantri(it) }
    private val latestZiyadahUpTo = selectedDate.flatMapLatest { repository.observeLatestZiyadahUpTo(it) }
    private val holidaysForSelectedDate = selectedDate.flatMapLatest { repository.observeHolidaysForDate(it) }

    private val calendarWindowFlow = calendarMonth.flatMapLatest { ym ->
        val (startIso, endIso) = DateUtils.monthWindowRange(ym)
        combine(
            repository.observeSetoranDatesInRange(startIso, endIso),
            repository.observeAttendanceSessionCountsInRange(startIso, endIso),
            repository.observeHolidaysInRange(startIso, endIso)
        ) { setDates, attCounts, holidays ->
            val attCountMap = attCounts
                .groupBy { it.dateIso }
                .mapValues { (_, list) -> list.associate { it.session to it.markedCount } }
            val holidayMap = holidays
                .groupBy { it.dateIso }
                .mapValues { (_, list) -> list.associate { it.session to it.isHoliday } }
            CalendarWindowData(
                month = ym,
                setoranDates = setDates.toSet(),
                attendanceCountsByDate = attCountMap,
                holidayOverridesByDate = holidayMap
            )
        }
    }

    private val dateDataFlow = combine(
        attendanceForDate,
        setoranForDate,
        lastSetoranDateMap,
        latestZiyadahUpTo,
        combine(
            holidaysForSelectedDate,
            calendarWindowFlow,
            visibleWeekStart,
            jumpCurrentWeekTick
        ) { selectedHolidays, cw, ws, tick ->
            val selectedHolidayMap = selectedHolidays.associate { it.session to it.isHoliday }
            CalendarMeta(selectedHolidayMap, cw, ws, tick)
        }
    ) { att, set, lastDates, latestZ, meta ->
        DateCombinedData(att, set, lastDates, latestZ, meta.selectedDateHolidayOverrides, meta.calendarWindow, meta.visibleWeekStartIso, meta.jumpCurrentWeekTick)
    }

    val uiState: StateFlow<HalaqohUiState> = combine(
        selectedDate,
        selectedSession,
        preferences.settings,
        repository.observeSantri(),
        repository.observeAllSantriSummary(),
        dateDataFlow
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val dateIso = arr[0] as String
        val session = arr[1] as Int
        val settings = arr[2] as AppSettings
        @Suppress("UNCHECKED_CAST")
        val santriList = arr[3] as List<SantriEntity>
        @Suppress("UNCHECKED_CAST")
        val allSantriSummary = arr[4] as List<id.halaqohku.app.data.db.SantriIdName>
        val dateData = arr[5] as DateCombinedData

        val allNameMap = allSantriSummary.associate { it.id to it.name }
        val allMarhalahMap = allSantriSummary.associate { it.id to it.marhalah }
        val activeIdSet = santriList.map { it.id }.toSet()
        val latestMap = dateData.latestZiyadah.associate { it.santriId to it.zEnd }
        val lastDateBySantri = dateData.lastSetoranDates.associate { it.santriId to it.lastDateIso }

        val groupedEntries = dateData.setoranList.groupBy { it.santriId }

        val doneRows = groupedEntries.map { (santriId, entries) ->
            aggregateDailyRow(
                santriId = santriId,
                santriName = allNameMap[santriId] ?: "Santri",
                isArchived = santriId !in activeIdSet,
                entries = entries
            )
        }.sortedWith(
            compareByDescending<DoneSantriDailyRow> { it.lastTimeLabel }
                .thenBy { it.santriName.lowercase() }
        )

        val doneIds = groupedEntries.keys
        val todoRows = santriList
            .filter { it.id !in doneIds }
            .map { santri ->
                val lastIso = lastDateBySantri[santri.id]
                val daysAgo = lastIso?.let { DateUtils.daysBetween(it, dateIso).coerceAtLeast(1L) }
                TodoSantriRow(santri = santri, daysSinceLastSetoran = daysAgo)
            }
            .sortedWith(
                compareByDescending<TodoSantriRow> { it.daysSinceLastSetoran ?: Long.MAX_VALUE }
                    .thenBy { it.santri.name.lowercase() }
            )

        val dailyBadges = doneRows.associate { row ->
            val label = if (row.ziyadahSessions.isNotEmpty()) {
                "${row.ziyadahSessions.size}× Z hari ini"
            } else {
                "tercatat"
            }
            row.santriId to label
        }

        val attMap = dateData.attendanceList
            .filter { it.session == session }
            .associate { it.santriId to it.status }
        val session1Marked = dateData.attendanceList.count { it.session == 1 && it.santriId in activeIdSet }
        val session2Marked = dateData.attendanceList.count { it.session == 2 && it.santriId in activeIdSet }

        var h = 0
        var s = 0
        var i = 0
        var a = 0
        var u = 0
        santriList.forEach { santri ->
            when (attMap[santri.id]) {
                AttendanceStatus.H -> h++
                AttendanceStatus.S -> s++
                AttendanceStatus.I -> i++
                AttendanceStatus.A -> a++
                null -> u++
            }
        }

        val activeDoneRows = doneRows.filter { !it.isArchived }
        HalaqohUiState(
            selectedDateIso = dateIso,
            visibleWeekStartIso = dateData.visibleWeekStartIso,
            jumpCurrentWeekTick = dateData.jumpCurrentWeekTick,
            selectedSession = session,
            settings = settings,
            santriList = santriList,
            allSantriNames = allNameMap,
            allSantriMarhalah = allMarhalahMap,
            todoSantri = todoRows,
            doneSantri = doneRows,
            santriDailyBadges = dailyBadges,
            recordedActiveSantriCount = activeDoneRows.size,
            totalZiyadahSessions = activeDoneRows.sumOf { it.ziyadahSessions.size },
            totalZiyadahPages = activeDoneRows.sumOf { it.totalZiyadahPages },
            totalMurojaahPages = activeDoneRows.sumOf { it.totalMurojaahPages },
            attendanceForSession = attMap,
            session1MarkedCount = session1Marked,
            session2MarkedCount = session2Marked,
            sessionCounts = SessionCounts(h, s, i, a, u),
            latestZiyadahMap = latestMap,
            selectedDateHolidayOverrides = dateData.selectedDateHolidayOverrides,
            calendarWindow = dateData.calendarWindow.copy(
                activeSantriCount = santriList.size,
                attendanceCompletionMode = settings.attendanceCompletionMode
            ),
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HalaqohUiState(
            selectedDateIso = selectedDate.value,
            visibleWeekStartIso = visibleWeekStart.value,
            selectedSession = selectedSession.value,
            calendarWindow = CalendarWindowData(month = calendarMonth.value)
        )
    )

    private data class CalendarMeta(
        val selectedDateHolidayOverrides: Map<Int, Boolean>,
        val calendarWindow: CalendarWindowData,
        val visibleWeekStartIso: String,
        val jumpCurrentWeekTick: Int
    )

    private data class DateCombinedData(
        val attendanceList: List<AttendanceEntity>,
        val setoranList: List<SetoranEntryEntity>,
        val lastSetoranDates: List<id.halaqohku.app.data.db.LastSetoranDateInfo>,
        val latestZiyadah: List<id.halaqohku.app.data.db.LastZiyadahInfo>,
        val selectedDateHolidayOverrides: Map<Int, Boolean>,
        val calendarWindow: CalendarWindowData,
        val visibleWeekStartIso: String,
        val jumpCurrentWeekTick: Int
    )

    fun selectDateIso(dateIso: String) {
        selectedDate.value = dateIso
        visibleWeekStart.value = DateUtils.weekStartIso(dateIso)
        calendarMonth.value = DateUtils.yearMonthOf(dateIso)
        savedStateHandle[KEY_SELECTED_DATE] = dateIso
    }

    fun selectToday() {
        val today = DateUtils.todayIso()
        selectDateIso(today)
        jumpCurrentWeekTick.update { it + 1 }
        viewModelScope.launch {
            _events.send(HalaqohUiEvent.ShowMessage("Kembali ke ${DateUtils.formatDisplayDate(today)}"))
        }
    }

    /**
     * Scrolls the week strip back to the current week without changing selectedDateIso.
     */
    fun jumpToCurrentWeek() {
        val todayWeekStart = DateUtils.weekStartIso(DateUtils.todayIso())
        visibleWeekStart.value = todayWeekStart
        calendarMonth.value = DateUtils.yearMonthOf(DateUtils.shiftDays(todayWeekStart, 3))
        jumpCurrentWeekTick.update { it + 1 }
    }

    fun shiftCalendarMonth(deltaMonths: Long) {
        calendarMonth.value = calendarMonth.value.plusMonths(deltaMonths)
    }

    fun onVisibleWeekChanged(weekMondayIso: String) {
        if (visibleWeekStart.value != weekMondayIso) {
            visibleWeekStart.value = weekMondayIso
        }
        val ym = if (selectedDate.value in DateUtils.weekDaysIso(weekMondayIso)) {
            DateUtils.yearMonthOf(selectedDate.value)
        } else {
            DateUtils.yearMonthOf(DateUtils.shiftDays(weekMondayIso, 3))
        }
        if (calendarMonth.value != ym) {
            calendarMonth.value = ym
        }
    }

    fun selectSession(session: Int) {
        val valid = if (session == 2) 2 else 1
        selectedSession.value = valid
        savedStateHandle[KEY_SELECTED_SESSION] = valid
    }

    fun toggleAttendance(santriId: Long, status: AttendanceStatus) {
        val dateIso = selectedDate.value
        val session = selectedSession.value
        viewModelScope.launch {
            runCatching {
                repository.toggleAttendanceAtomic(santriId, dateIso, session, status)
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _events.send(HalaqohUiEvent.ShowMessage("Gagal menyimpan absen: ${err.localizedMessage}"))
            }
        }
    }

    fun markAllUnmarkedPresent() {
        val state = uiState.value
        val dateIso = selectedDate.value
        val session = selectedSession.value
        val activeIds = state.santriList.map { it.id }
        if (activeIds.isEmpty()) return
        val sessionName = state.settings.nameForSession(session)
        viewModelScope.launch {
            runCatching {
                repository.markUnmarkedPresent(activeIds, dateIso, session)
            }.onSuccess { count ->
                val msg = if (count > 0) {
                    "$count santri ditandai Hadir ($sessionName)"
                } else {
                    "Semua santri sudah tercatat ($sessionName)"
                }
                _events.send(HalaqohUiEvent.ShowMessage(msg))
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _events.send(HalaqohUiEvent.ShowMessage("Gagal menandai hadir: ${err.localizedMessage}"))
            }
        }
    }

    fun clearCurrentSessionAttendance() {
        val state = uiState.value
        val dateIso = selectedDate.value
        val session = selectedSession.value
        val sessionName = state.settings.nameForSession(session)
        viewModelScope.launch {
            runCatching {
                repository.clearSessionAttendance(dateIso, session)
            }.onSuccess { previous ->
                if (previous.isEmpty()) {
                    _events.send(HalaqohUiEvent.ShowMessage("Absen $sessionName sudah kosong"))
                } else {
                    _events.send(
                        HalaqohUiEvent.ShowUndoClearAttendance(
                            text = "Absen $sessionName dikosongkan",
                            previous = previous
                        )
                    )
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _events.send(HalaqohUiEvent.ShowMessage("Gagal mengosongkan absen: ${err.localizedMessage}"))
            }
        }
    }

    fun undoClearAttendance(previous: List<AttendanceEntity>) {
        viewModelScope.launch {
            runCatching {
                repository.restoreSessionAttendance(previous)
            }.onSuccess {
                _events.send(HalaqohUiEvent.ShowMessage("Absen dipulihkan"))
            }
        }
    }

    fun setSessionHoliday(session: Int, isHoliday: Boolean) {
        val dateIso = selectedDate.value
        val sessionName = uiState.value.settings.nameForSession(session)
        viewModelScope.launch {
            runCatching {
                repository.setSessionHoliday(dateIso, session, isHoliday)
            }.onSuccess {
                val msg = if (isHoliday) {
                    "$sessionName ditandai libur"
                } else {
                    "$sessionName diaktifkan kembali"
                }
                _events.send(HalaqohUiEvent.ShowMessage(msg))
            }
        }
    }

    fun setFullDayHoliday(dateIso: String = selectedDate.value, isHoliday: Boolean) {
        viewModelScope.launch {
            runCatching {
                repository.setFullDayHoliday(dateIso, isHoliday)
            }.onSuccess {
                val msg = if (isHoliday) {
                    "Halaqoh diliburkan seharian"
                } else {
                    "Halaqoh diaktifkan kembali"
                }
                _events.send(HalaqohUiEvent.ShowMessage(msg))
            }
        }
    }

    fun renameSession(session: Int, name: String) {
        preferences.updateSessionName(session, name)
        viewModelScope.launch {
            _events.send(
                HalaqohUiEvent.ShowMessage(
                    "Nama sesi diperbarui ke \"${preferences.settings.value.nameForSession(session)}\""
                )
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        preferences.updateThemeMode(mode)
    }

    fun setAttendanceCompletionMode(mode: AttendanceCompletionMode) {
        preferences.updateAttendanceCompletionMode(mode)
    }

    // --- Catatan Harian 1 Santri Editor (Draft-first Ziyadah + 1x/day extras) ---

    fun openDailyEditor(santriId: Long? = null) {
        val state = uiState.value
        val targetId = santriId
            ?: state.todoSantri.firstOrNull()?.santri?.id
            ?: state.santriList.firstOrNull()?.id

        if (targetId == null) {
            viewModelScope.launch {
                _events.send(HalaqohUiEvent.ShowMessage("Tambahkan santri terlebih dahulu"))
            }
            return
        }

        val dateIso = selectedDate.value
        val fallbackName = state.allSantriNames[targetId] ?: "Santri"
        val santriMarhalah = state.allSantriMarhalah[targetId] ?: Marhalah.TAMHIDI

        openEditorJob?.cancel()
        openEditorJob = viewModelScope.launch {
            val entries = runCatching {
                repository.getSetoranForSantriOnDate(targetId, dateIso)
            }.getOrDefault(emptyList())
            val previousLatest = runCatching {
                repository.getLatestZiyadahEndBeforeDate(targetId, dateIso)
            }.getOrNull()
            val prevDayZiyadahPages = runCatching {
                repository.getPreviousDayZiyadahPages(targetId, dateIso)
            }.getOrNull()?.takeIf { it > 0 }

            val existing = if (entries.isNotEmpty()) {
                aggregateDailyRow(
                    santriId = targetId,
                    santriName = fallbackName,
                    isArchived = false,
                    entries = entries
                )
            } else null

            val sessions = existing?.ziyadahSessions.orEmpty()
            val (nextPage, hint) = computeNextZiyadahDraft(sessions, previousLatest, santriMarhalah)
            val initialNote = if (sessions.isEmpty()) existing?.note.orEmpty() else ""
            val initialState = SetoranEditorState(
                santriId = targetId,
                santriNameFallback = fallbackName,
                santriMarhalah = santriMarhalah,
                dateIso = dateIso,
                hadExisting = entries.isNotEmpty(),
                ziyadahSessions = sessions,
                editingSessionIndex = null,
                zStartText = nextPage.toString(),
                zEndText = nextPage.toString(),
                zNoteText = initialNote,
                isZiyadahDraft = true,
                draftHint = hint,
                previousLatestZiyadah = previousLatest,
                prevDayZiyadahPages = prevDayZiyadahPages,
                mPages = existing?.mPages ?: 0,
                mReps = existing?.mReps ?: 0,
                wiridJuz = existing?.wiridJuz.orEmpty(),
                isSaving = false,
                isDirty = false,
                validationError = null
            )
            setEditor(initialState.copy(initialFingerprint = editorFingerprint(initialState)))
        }
    }

    fun closeEditor() {
        openEditorJob?.cancel()
        openEditorJob = null
        setEditor(null)
    }

    fun onEditorSantriChange(santriId: Long) {
        if (_editorState.value?.santriId == santriId) return
        openDailyEditor(santriId)
    }

    private fun normalizePageInput(raw: String): String {
        val digits = raw.filter { it.isDigit() }.take(3)
        if (digits.isEmpty()) return ""
        return digits.trimStart('0').ifEmpty { "0" }
    }

    fun onZiyadahStartInput(raw: String) {
        val digits = normalizePageInput(raw)
        updateEditor { current ->
            if (digits == current.zStartText) return@updateEditor current
            val startNum = digits.toIntOrNull()
            val endNum = current.zEndText.toIntOrNull()
            val nextEnd = if (
                startNum != null &&
                startNum in QuranPages.MIN_PAGE..QuranPages.MAX_PAGE &&
                (endNum == null || endNum < startNum)
            ) {
                digits
            } else {
                current.zEndText
            }
            current.copy(
                zStartText = digits,
                zEndText = nextEnd,
                isZiyadahDraft = false,
                validationError = null
            )
        }
    }

    fun onZiyadahEndInput(raw: String) {
        val digits = normalizePageInput(raw)
        updateEditor { current ->
            if (digits == current.zEndText) return@updateEditor current
            current.copy(
                zEndText = digits,
                isZiyadahDraft = false,
                validationError = null
            )
        }
    }

    fun stepZiyadahStart(delta: Int) {
        updateEditor { current ->
            val fallback = computeNextZiyadahDraft(
                current.ziyadahSessions,
                current.previousLatestZiyadah,
                current.santriMarhalah
            ).first
            val rawStart = current.zStartText.toIntOrNull() ?: fallback
            val nextStart = when {
                rawStart < QuranPages.MIN_PAGE && delta > 0 -> QuranPages.MIN_PAGE
                rawStart > QuranPages.MAX_PAGE && delta < 0 -> QuranPages.MAX_PAGE
                else -> (rawStart + delta).coerceIn(QuranPages.MIN_PAGE, QuranPages.MAX_PAGE)
            }
            val currentEnd = current.zEndText.toIntOrNull()
            val nextEnd = if (currentEnd == null || currentEnd < nextStart || currentEnd > QuranPages.MAX_PAGE) {
                nextStart
            } else {
                currentEnd
            }
            current.copy(
                zStartText = nextStart.toString(),
                zEndText = nextEnd.toString(),
                isZiyadahDraft = false,
                validationError = null
            )
        }
    }

    fun stepZiyadahEnd(delta: Int) {
        updateEditor { current ->
            val fallback = computeNextZiyadahDraft(
                current.ziyadahSessions,
                current.previousLatestZiyadah,
                current.santriMarhalah
            ).first
            val startVal = (current.zStartText.toIntOrNull() ?: fallback)
                .coerceIn(QuranPages.MIN_PAGE, QuranPages.MAX_PAGE)
            val rawEnd = current.zEndText.toIntOrNull() ?: startVal
            val nextEnd = when {
                rawEnd < startVal && delta > 0 -> startVal
                rawEnd > QuranPages.MAX_PAGE && delta < 0 -> QuranPages.MAX_PAGE
                else -> (rawEnd + delta).coerceIn(startVal, QuranPages.MAX_PAGE)
            }
            current.copy(
                zStartText = startVal.toString(),
                zEndText = nextEnd.toString(),
                isZiyadahDraft = false,
                validationError = null
            )
        }
    }

    fun applyZiyadahQuickDelta(delta: Int) {
        updateEditor { current ->
            val fallback = computeNextZiyadahDraft(
                current.ziyadahSessions,
                current.previousLatestZiyadah,
                current.santriMarhalah
            ).first
            val startVal = (current.zStartText.toIntOrNull() ?: fallback)
                .coerceIn(QuranPages.MIN_PAGE, QuranPages.MAX_PAGE)
            val targetEnd = startVal + delta
            if (targetEnd > QuranPages.MAX_PAGE) return@updateEditor current
            current.copy(
                zStartText = startVal.toString(),
                zEndText = targetEnd.coerceAtLeast(startVal).toString(),
                isZiyadahDraft = false,
                validationError = null
            )
        }
    }

    fun onZiyadahNoteInput(text: String) {
        val clipped = text.take(240)
        updateEditor { current ->
            if (clipped == current.zNoteText) return@updateEditor current
            current.copy(
                zNoteText = clipped,
                validationError = null
            )
        }
    }

    fun clearZiyadahInput() {
        updateEditor { current ->
            if (
                current.zStartText.isEmpty() &&
                current.zEndText.isEmpty() &&
                current.zNoteText.isEmpty() &&
                current.editingSessionIndex == null &&
                !current.isZiyadahDraft
            ) {
                return@updateEditor current
            }
            current.copy(
                zStartText = "",
                zEndText = "",
                zNoteText = "",
                isZiyadahDraft = false,
                editingSessionIndex = null,
                validationError = null
            )
        }
    }

    fun commitZiyadahSession() {
        val current = _editorState.value ?: return
        val parsed = QuranPages.parseZiyadahRange(current.zStartText, current.zEndText)
        when (parsed) {
            QuranPages.ZiyadahParseResult.Empty -> {
                updateEditor { it.copy(validationError = "Masukkan halaman Ziyadah (1–604) terlebih dahulu.") }
                return
            }
            is QuranPages.ZiyadahParseResult.Error -> {
                updateEditor { it.copy(validationError = parsed.message) }
                return
            }
            is QuranPages.ZiyadahParseResult.Valid -> {
                val range = parsed.range
                val sessionNote = current.zNoteText.trim()
                val editIdx = current.editingSessionIndex
                val updatedSessions = current.ziyadahSessions.toMutableList()
                val feedback: String
                if (editIdx != null && editIdx in updatedSessions.indices) {
                    val prev = updatedSessions[editIdx]
                    updatedSessions[editIdx] = prev.copy(
                        zStart = range.start,
                        zEnd = range.end,
                        note = sessionNote
                    )
                    feedback = "Ziyadah diperbarui (${range.notation})"
                } else {
                    updatedSessions.add(
                        ZiyadahSessionItem(
                            timeLabel = DateUtils.nowTimeLabel(),
                            createdAt = System.currentTimeMillis(),
                            zStart = range.start,
                            zEnd = range.end,
                            note = sessionNote
                        )
                    )
                    feedback = "Ziyadah ${range.notation} ditambah"
                }
                val (nextPage, hint) = computeNextZiyadahDraft(
                    updatedSessions,
                    current.previousLatestZiyadah,
                    current.santriMarhalah
                )
                updateEditor {
                    it.copy(
                        ziyadahSessions = updatedSessions,
                        editingSessionIndex = null,
                        zStartText = nextPage.toString(),
                        zEndText = nextPage.toString(),
                        zNoteText = "",
                        isZiyadahDraft = true,
                        draftHint = hint,
                        validationError = null
                    )
                }
                viewModelScope.launch {
                    _events.send(HalaqohUiEvent.ShowMessage(feedback))
                }
            }
        }
    }

    fun toggleEditZiyadahSession(index: Int) {
        updateEditor { current ->
            if (index !in current.ziyadahSessions.indices) return@updateEditor current
            if (current.editingSessionIndex == index) {
                val (nextPage, hint) = computeNextZiyadahDraft(
                    current.ziyadahSessions,
                    current.previousLatestZiyadah,
                    current.santriMarhalah
                )
                current.copy(
                    editingSessionIndex = null,
                    zStartText = nextPage.toString(),
                    zEndText = nextPage.toString(),
                    zNoteText = "",
                    isZiyadahDraft = true,
                    draftHint = hint,
                    validationError = null
                )
            } else {
                val target = current.ziyadahSessions[index]
                current.copy(
                    editingSessionIndex = index,
                    zStartText = target.zStart.toString(),
                    zEndText = target.zEnd.toString(),
                    zNoteText = target.note,
                    isZiyadahDraft = false,
                    validationError = null
                )
            }
        }
    }

    fun deleteEditingZiyadahSession() {
        updateEditor { current ->
            val idx = current.editingSessionIndex ?: return@updateEditor current
            if (idx !in current.ziyadahSessions.indices) return@updateEditor current
            val updated = current.ziyadahSessions.toMutableList().apply { removeAt(idx) }
            val (nextPage, hint) = computeNextZiyadahDraft(
                updated,
                current.previousLatestZiyadah,
                current.santriMarhalah
            )
            current.copy(
                ziyadahSessions = updated,
                editingSessionIndex = null,
                zStartText = nextPage.toString(),
                zEndText = nextPage.toString(),
                zNoteText = "",
                isZiyadahDraft = true,
                draftHint = hint,
                validationError = null
            )
        }
    }

    fun onMurojaahPagesInput(raw: String) {
        val digits = normalizePageInput(raw)
        val parsed = digits.toIntOrNull()?.coerceIn(0, QuranPages.MAX_PAGE) ?: 0
        updateEditor { current ->
            val nextReps = if (parsed > 0 && current.mReps == 0) 1 else current.mReps
            if (parsed == current.mPages && nextReps == current.mReps) return@updateEditor current
            current.copy(mPages = parsed, mReps = nextReps, validationError = null)
        }
    }

    fun selectMurojaahPagesPreset(pages: Int) {
        val clamped = pages.coerceIn(0, QuranPages.MAX_PAGE)
        updateEditor { current ->
            if (current.mPages == clamped && current.mReps > 0) {
                current.copy(mPages = 0, mReps = 0, validationError = null)
            } else {
                val nextReps = if (current.mReps == 0) 1 else current.mReps
                current.copy(mPages = clamped, mReps = nextReps, validationError = null)
            }
        }
    }

    fun stepMurojaahPages(delta: Int) {
        updateEditor { current ->
            val nextPages = (current.mPages + delta).coerceIn(0, QuranPages.MAX_PAGE)
            val nextReps = when {
                nextPages == 0 -> 0
                current.mReps == 0 -> 1
                else -> current.mReps
            }
            current.copy(mPages = nextPages, mReps = nextReps, validationError = null)
        }
    }

    fun stepMurojaahReps(delta: Int) {
        updateEditor { current ->
            val nextReps = (current.mReps + delta).coerceIn(0, 50)
            val defaultPages = current.prevDayZiyadahPages?.takeIf { it > 0 } ?: 1
            val nextPages = when {
                nextReps == 0 -> 0
                current.mPages == 0 -> defaultPages
                else -> current.mPages
            }
            current.copy(mPages = nextPages, mReps = nextReps, validationError = null)
        }
    }

    fun toggleMurojaahPreset(reps: Int) {
        updateEditor { current ->
            if (current.mPages > 0 && current.mReps == reps) {
                current.copy(mPages = 0, mReps = 0, validationError = null)
            } else {
                val defaultPages = current.prevDayZiyadahPages?.takeIf { it > 0 } ?: 1
                val pages = if (current.mPages == 0) defaultPages else current.mPages
                current.copy(mPages = pages, mReps = reps, validationError = null)
            }
        }
    }

    fun clearEditorMurojaah() {
        updateEditor { it.copy(mPages = 0, mReps = 0, validationError = null) }
    }

    fun toggleEditorWirid(juz: Int) {
        if (juz !in QuranPages.MIN_JUZ..QuranPages.MAX_JUZ) return
        updateEditor { current ->
            val next = if (juz in current.wiridJuz) {
                current.wiridJuz - juz
            } else {
                (current.wiridJuz + juz).sorted()
            }
            current.copy(wiridJuz = next, validationError = null)
        }
    }

    fun clearEditorWirid() {
        updateEditor { it.copy(wiridJuz = emptyList(), validationError = null) }
    }

    fun saveEditor(advanceToNext: Boolean = false) {
        val ed = _editorState.value ?: return
        if (ed.isSaving) return

        // Only auto-commit the pending Ziyadah input if user touched/edited it (never silently commit an untouched draft!)
        val finalSessions = ed.ziyadahSessions.toMutableList()
        val pendingNote = ed.zNoteText.trim()
        val isEditingExisting = ed.editingSessionIndex != null && ed.editingSessionIndex in finalSessions.indices
        val hasPendingPageInput = ed.zStartText.isNotBlank() || ed.zEndText.isNotBlank()
        if (isEditingExisting && !hasPendingPageInput) {
            updateEditor {
                it.copy(validationError = "Isi halaman ziyadah atau tekan Hapus pada setoran yang sedang diedit.")
            }
            return
        }

        val shouldCheckPendingZiyadah = !ed.isZiyadahDraft || isEditingExisting
        var standaloneNote = ""
        if (shouldCheckPendingZiyadah && hasPendingPageInput) {
            when (val parsed = QuranPages.parseZiyadahRange(ed.zStartText, ed.zEndText)) {
                is QuranPages.ZiyadahParseResult.Error -> {
                    updateEditor { it.copy(validationError = parsed.message) }
                    return
                }
                is QuranPages.ZiyadahParseResult.Valid -> {
                    val range = parsed.range
                    val editIdx = ed.editingSessionIndex
                    if (editIdx != null && editIdx in finalSessions.indices) {
                        finalSessions[editIdx] = finalSessions[editIdx].copy(
                            zStart = range.start,
                            zEnd = range.end,
                            note = pendingNote
                        )
                    } else {
                        finalSessions.add(
                            ZiyadahSessionItem(
                                timeLabel = DateUtils.nowTimeLabel(),
                                createdAt = System.currentTimeMillis(),
                                zStart = range.start,
                                zEnd = range.end,
                                note = pendingNote
                            )
                        )
                    }
                }
                QuranPages.ZiyadahParseResult.Empty -> {
                    if (pendingNote.isNotEmpty() && finalSessions.isEmpty()) {
                        standaloneNote = pendingNote
                    }
                }
            }
        } else if (pendingNote.isNotEmpty()) {
            if (finalSessions.isEmpty()) {
                standaloneNote = pendingNote
            } else {
                val msg = if (ed.zStartText.isNotBlank()) {
                    "Ketuk '+ Ziyadah' untuk menyimpan catatan bersama Hal. ${ed.zStartText}, atau kosongkan catatan."
                } else {
                    "Isi halaman lalu ketuk '+ Ziyadah' untuk menyimpan catatan, atau kosongkan catatan."
                }
                updateEditor { it.copy(validationError = msg) }
                return
            }
        }

        val hasMurojaah = ed.mPages > 0 && ed.mReps > 0
        val hasAny = finalSessions.isNotEmpty() || hasMurojaah || ed.wiridJuz.isNotEmpty() || standaloneNote.isNotEmpty()
        if (!hasAny) {
            val msg = when {
                ed.hadExisting -> "Isi minimal satu bagian, atau tekan Hapus."
                ed.isZiyadahDraft && ed.zStartText.isNotBlank() ->
                    "Ketuk '+ Ziyadah' untuk memakai Hal. ${ed.zStartText}, atau isi Murojaah / Wirid."
                else -> "Isi minimal satu bagian sebelum menyimpan."
            }
            updateEditor { it.copy(validationError = msg) }
            return
        }

        val savedName = uiState.value.allSantriNames[ed.santriId] ?: ed.santriNameFallback.ifBlank { "Santri" }
        val nextTodoCandidate = if (advanceToNext) {
            uiState.value.todoSantri.firstOrNull { it.santri.id != ed.santriId }?.santri
        } else null

        _editorState.update { it?.copy(isSaving = true, validationError = null) }
        viewModelScope.launch {
            try {
                repository.saveSantriDailyRecord(
                    santriId = ed.santriId,
                    dateIso = ed.dateIso,
                    ziyadahSessions = finalSessions,
                    mPages = ed.mPages.takeIf { hasMurojaah },
                    mReps = ed.mReps.takeIf { hasMurojaah },
                    wiridJuzList = ed.wiridJuz,
                    note = standaloneNote
                )
                if (advanceToNext && nextTodoCandidate != null) {
                    _events.send(HalaqohUiEvent.ShowMessage("$savedName disimpan · Lanjut ke ${nextTodoCandidate.name}"))
                    openDailyEditor(nextTodoCandidate.id)
                } else {
                    setEditor(null)
                    val msg = if (advanceToNext) {
                        "$savedName disimpan · Semua santri sudah tercatat"
                    } else {
                        "$savedName disimpan"
                    }
                    _events.send(HalaqohUiEvent.ShowMessage(msg))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _editorState.update { it?.copy(isSaving = false, validationError = "Gagal menyimpan: ${e.localizedMessage}") }
            }
        }
    }

    fun deleteEditorRecord() {
        val ed = _editorState.value ?: return
        if (!ed.hadExisting || ed.isSaving) return
        val santriName = uiState.value.allSantriNames[ed.santriId] ?: ed.santriNameFallback.ifBlank { "Santri" }
        _editorState.update { it?.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                repository.deleteSantriDailyRecord(ed.santriId, ed.dateIso)
                setEditor(null)
                _events.send(HalaqohUiEvent.ShowMessage("Catatan harian $santriName dihapus"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _editorState.update { it?.copy(isSaving = false, validationError = "Gagal menghapus: ${e.localizedMessage}") }
            }
        }
    }

    fun copyDailyZiyadahWaFormat() {
        val lines = uiState.value.doneSantri
            .filter { it.ziyadahSessions.isNotEmpty() }
            .sortedBy { it.santriName.lowercase() }
            .flatMap { row ->
                mergeContiguousRanges(row.ziyadahSessions).map { (s, e) ->
                    val notation = if (e == s) "$s" else "$s+${e - s}"
                    "$notation ${row.santriName}"
                }
            }
        viewModelScope.launch {
            if (lines.isEmpty()) {
                _events.send(HalaqohUiEvent.ShowMessage("Belum ada ziyadah pada tanggal ini"))
            } else {
                _events.send(
                    HalaqohUiEvent.CopyText(
                        text = lines.joinToString("\n"),
                        toastMessage = "${lines.size} baris log WA disalin"
                    )
                )
            }
        }
    }

    private fun mergeContiguousRanges(sessions: List<ZiyadahSessionItem>): List<Pair<Int, Int>> {
        val merged = mutableListOf<Pair<Int, Int>>()
        for (s in sessions) {
            val prev = merged.lastOrNull()
            if (prev != null && s.zStart >= prev.first && s.zStart <= prev.second + 1) {
                merged[merged.lastIndex] = prev.first to maxOf(prev.second, s.zEnd)
            } else {
                merged.add(s.zStart to s.zEnd)
            }
        }
        return merged
    }

    private fun computeNextZiyadahDraft(
        todaySessions: List<ZiyadahSessionItem>,
        latestEndBeforeOrOnDate: Int?,
        marhalah: Marhalah = Marhalah.TAMHIDI
    ): Pair<Int, String> {
        if (todaySessions.isNotEmpty()) {
            val last = todaySessions.last()
            val nextPage = QuranPages.defaultNextZiyadahStart(last.zEnd, marhalah)
            val hint = if (last.timeLabel.isNotBlank()) "lanjutan dari ${last.timeLabel}" else "lanjutan setoran sebelumnya"
            return nextPage to hint
        }
        if (latestEndBeforeOrOnDate != null) {
            return QuranPages.defaultNextZiyadahStart(latestEndBeforeOrOnDate, marhalah) to "lanjutan otomatis"
        }
        val startPage = QuranPages.defaultNextZiyadahStart(null, marhalah)
        return startPage to "saran awal Hal. $startPage"
    }

    private fun aggregateDailyRow(
        santriId: Long,
        santriName: String,
        isArchived: Boolean,
        entries: List<SetoranEntryEntity>
    ): DoneSantriDailyRow {
        val chronological = entries.sortedWith(compareBy<SetoranEntryEntity> { it.createdAt }.thenBy { it.id })
        val sessions = chronological.mapNotNull { e ->
            if (e.zStart != null && e.zEnd != null) {
                ZiyadahSessionItem(
                    id = e.id,
                    timeLabel = e.timeLabel,
                    createdAt = e.createdAt,
                    zStart = e.zStart,
                    zEnd = e.zEnd,
                    note = e.note.trim()
                )
            } else null
        }
        var mPages = 0
        var mReps = 0
        val wiridSet = linkedSetOf<Int>()
        val notes = mutableListOf<String>()
        chronological.forEach { e ->
            if (mPages == 0 && (e.mPages ?: 0) > 0 && (e.mReps ?: 0) > 0) {
                mPages = e.mPages ?: 0
                mReps = e.mReps ?: 0
            }
            QuranPages.parseWiridJuz(e.wiridJuz).forEach { wiridSet.add(it) }
            val trimmed = e.note.trim()
            if (trimmed.isNotEmpty() && trimmed !in notes) notes.add(trimmed)
        }
        val lastTime = sessions.lastOrNull()?.timeLabel?.ifBlank { null }
            ?: chronological.lastOrNull()?.timeLabel.orEmpty()

        return DoneSantriDailyRow(
            santriId = santriId,
            santriName = santriName,
            isArchived = isArchived,
            ziyadahSessions = sessions,
            mPages = mPages,
            mReps = mReps,
            wiridJuz = wiridSet.sorted(),
            note = notes.joinToString(" · "),
            lastTimeLabel = lastTime
        )
    }

    // --- SavedStateHandle persistence ---

    private fun setEditor(state: SetoranEditorState?) {
        _editorState.value = state
        persistEditorState(state)
    }

    private fun updateEditor(transform: (SetoranEditorState) -> SetoranEditorState) {
        val current = _editorState.value ?: return
        val transformed = transform(current)
        if (transformed === current) return
        val nextDirty = if (transformed.initialFingerprint.isNotEmpty()) {
            editorFingerprint(transformed) != transformed.initialFingerprint
        } else {
            transformed.isDirty
        }
        setEditor(transformed.copy(isDirty = nextDirty))
    }

    private fun editorFingerprint(state: SetoranEditorState): String {
        val hasMurojaah = state.mPages > 0 && state.mReps > 0
        val mPart = if (hasMurojaah) "${state.mPages}x${state.mReps}" else ""
        val wPart = state.wiridJuz.sorted().joinToString(",")
        val sessionsPart = encodeSessions(state.ziyadahSessions)
        val pendingZ = if (!state.isZiyadahDraft && (state.zStartText.isNotBlank() || state.zEndText.isNotBlank())) {
            "${state.zStartText}-${state.zEndText}"
        } else {
            ""
        }
        val notePart = state.zNoteText.trim()
        return "$sessionsPart||$mPart||$wPart||$pendingZ||$notePart"
    }

    private fun persistEditorState(state: SetoranEditorState?) {
        savedStateHandle[KEY_ED_OPEN] = state != null
        if (state == null) return
        savedStateHandle[KEY_ED_SANTRI_ID] = state.santriId
        savedStateHandle[KEY_ED_SANTRI_FALLBACK] = state.santriNameFallback
        savedStateHandle[KEY_ED_MARHALAH] = state.santriMarhalah.name
        savedStateHandle[KEY_ED_DATE] = state.dateIso
        savedStateHandle[KEY_ED_HAD_EXISTING] = state.hadExisting
        savedStateHandle[KEY_ED_SESSIONS] = encodeSessions(state.ziyadahSessions)
        savedStateHandle[KEY_ED_EDIT_IDX] = state.editingSessionIndex ?: -1
        savedStateHandle[KEY_ED_Z_START] = state.zStartText
        savedStateHandle[KEY_ED_Z_END] = state.zEndText
        savedStateHandle[KEY_ED_Z_NOTE] = state.zNoteText
        savedStateHandle[KEY_ED_Z_DRAFT] = state.isZiyadahDraft
        savedStateHandle[KEY_ED_DRAFT_HINT] = state.draftHint
        savedStateHandle[KEY_ED_PREV_LATEST] = state.previousLatestZiyadah ?: -1
        savedStateHandle[KEY_ED_PREV_DAY_Z_PAGES] = state.prevDayZiyadahPages ?: -1
        savedStateHandle[KEY_ED_M_PAGES] = state.mPages
        savedStateHandle[KEY_ED_M_REPS] = state.mReps
        savedStateHandle[KEY_ED_WIRID] = state.wiridJuz.joinToString(",")
        savedStateHandle[KEY_ED_DIRTY] = state.isDirty
        savedStateHandle[KEY_ED_INIT_FP] = state.initialFingerprint
    }

    private fun restoreEditorState(): SetoranEditorState? {
        if (savedStateHandle.get<Boolean>(KEY_ED_OPEN) != true) return null
        val santriId = savedStateHandle.get<Long>(KEY_ED_SANTRI_ID) ?: return null
        val dateIso = savedStateHandle.get<String>(KEY_ED_DATE) ?: return null
        val sessions = decodeSessions(savedStateHandle.get<String>(KEY_ED_SESSIONS).orEmpty())
        val rawEditIdx = savedStateHandle.get<Int>(KEY_ED_EDIT_IDX) ?: -1
        val rawPrevLatest = savedStateHandle.get<Int>(KEY_ED_PREV_LATEST) ?: -1
        val rawPrevDayZPages = savedStateHandle.get<Int>(KEY_ED_PREV_DAY_Z_PAGES) ?: -1
        return SetoranEditorState(
            santriId = santriId,
            santriNameFallback = savedStateHandle.get<String>(KEY_ED_SANTRI_FALLBACK).orEmpty(),
            santriMarhalah = Marhalah.fromCode(savedStateHandle.get<String>(KEY_ED_MARHALAH)),
            dateIso = dateIso,
            hadExisting = savedStateHandle.get<Boolean>(KEY_ED_HAD_EXISTING) ?: false,
            ziyadahSessions = sessions,
            editingSessionIndex = rawEditIdx.takeIf { it in sessions.indices },
            zStartText = savedStateHandle.get<String>(KEY_ED_Z_START).orEmpty(),
            zEndText = savedStateHandle.get<String>(KEY_ED_Z_END).orEmpty(),
            zNoteText = savedStateHandle.get<String>(KEY_ED_Z_NOTE).orEmpty(),
            isZiyadahDraft = savedStateHandle.get<Boolean>(KEY_ED_Z_DRAFT) ?: true,
            draftHint = savedStateHandle.get<String>(KEY_ED_DRAFT_HINT).orEmpty(),
            previousLatestZiyadah = rawPrevLatest.takeIf { it > 0 },
            prevDayZiyadahPages = rawPrevDayZPages.takeIf { it > 0 },
            mPages = savedStateHandle.get<Int>(KEY_ED_M_PAGES) ?: 0,
            mReps = savedStateHandle.get<Int>(KEY_ED_M_REPS) ?: 0,
            wiridJuz = QuranPages.parseWiridJuz(savedStateHandle.get<String>(KEY_ED_WIRID)),
            isSaving = false,
            isDirty = savedStateHandle.get<Boolean>(KEY_ED_DIRTY) ?: false,
            initialFingerprint = savedStateHandle.get<String>(KEY_ED_INIT_FP).orEmpty()
        )
    }

    private fun encodeSessions(sessions: List<ZiyadahSessionItem>): String =
        sessions.joinToString("|") { s ->
            val encNote = URLEncoder.encode(s.note, Charsets.UTF_8.name())
            "${s.zStart},${s.zEnd},${s.timeLabel.replace("|", "").replace(",", "")},${s.createdAt},$encNote"
        }

    private fun decodeSessions(raw: String): List<ZiyadahSessionItem> {
        if (raw.isBlank()) return emptyList()
        return raw.split("|").mapNotNull { token ->
            val parts = token.split(",")
            if (parts.size < 2) return@mapNotNull null
            val start = parts[0].toIntOrNull() ?: return@mapNotNull null
            val end = parts[1].toIntOrNull() ?: return@mapNotNull null
            val time = parts.getOrNull(2).orEmpty()
            val created = parts.getOrNull(3)?.toLongOrNull() ?: 0L
            val note = parts.getOrNull(4)?.let {
                runCatching { URLDecoder.decode(it, Charsets.UTF_8.name()) }.getOrDefault("")
            }.orEmpty()
            ZiyadahSessionItem(timeLabel = time, createdAt = created, zStart = start, zEnd = end, note = note)
        }
    }

    companion object {
        private const val KEY_SELECTED_DATE = "selected_date"
        private const val KEY_SELECTED_SESSION = "selected_session"
        private const val KEY_ED_OPEN = "ed_open"
        private const val KEY_ED_SANTRI_ID = "ed_santri_id"
        private const val KEY_ED_SANTRI_FALLBACK = "ed_santri_fallback"
        private const val KEY_ED_MARHALAH = "ed_marhalah"
        private const val KEY_ED_DATE = "ed_date"
        private const val KEY_ED_HAD_EXISTING = "ed_had_existing"
        private const val KEY_ED_SESSIONS = "ed_sessions"
        private const val KEY_ED_EDIT_IDX = "ed_edit_idx"
        private const val KEY_ED_Z_START = "ed_z_start"
        private const val KEY_ED_Z_END = "ed_z_end"
        private const val KEY_ED_Z_NOTE = "ed_z_note"
        private const val KEY_ED_Z_DRAFT = "ed_z_draft"
        private const val KEY_ED_DRAFT_HINT = "ed_draft_hint"
        private const val KEY_ED_PREV_LATEST = "ed_prev_latest"
        private const val KEY_ED_PREV_DAY_Z_PAGES = "ed_prev_day_z_pages"
        private const val KEY_ED_M_PAGES = "ed_m_pages"
        private const val KEY_ED_M_REPS = "ed_m_reps"
        private const val KEY_ED_WIRID = "ed_wirid"
        private const val KEY_ED_DIRTY = "ed_dirty"
        private const val KEY_ED_INIT_FP = "ed_init_fp"
    }
}
