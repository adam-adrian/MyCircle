package id.halaqohku.app.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.halaqohku.app.data.AppPreferences
import id.halaqohku.app.data.AppSettings
import id.halaqohku.app.data.HalaqohRepository
import id.halaqohku.app.data.ThemeMode
import id.halaqohku.app.data.db.AttendanceStatus
import id.halaqohku.app.data.db.SantriEntity
import id.halaqohku.app.data.db.SetoranEntryEntity
import id.halaqohku.app.util.DateUtils
import id.halaqohku.app.util.QuranPages
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

enum class EditorSection { ZIYADAH, MUROJAAH, WIRID, NOTE }

data class SetoranEditorState(
    val entryId: Long? = null,
    val santriId: Long,
    val dateIso: String,
    val zStartText: String = "",
    val zEndText: String = "",
    val mPages: Int = 0,
    val mReps: Int = 0,
    val wiridJuz: List<Int> = emptyList(),
    val note: String = "",
    val expanded: Set<EditorSection> = emptySet(), // All collapsed by default
    val isSaving: Boolean = false,
    val isDirty: Boolean = false,
    val isAutoZiyadahPrefill: Boolean = false,
    val validationError: String? = null
) {
    val isEditMode: Boolean get() = entryId != null && entryId > 0L
}

data class SessionCounts(
    val hadir: Int = 0,
    val sakit: Int = 0,
    val izin: Int = 0,
    val alpha: Int = 0,
    val unmarked: Int = 0
)

data class SetoranListRow(
    val entry: SetoranEntryEntity,
    val santriName: String
)

data class HalaqohUiState(
    val selectedDateIso: String = DateUtils.todayIso(),
    val selectedSession: Int = 1,
    val settings: AppSettings = AppSettings(),
    val santriList: List<SantriEntity> = emptyList(),
    val setoranRows: List<SetoranListRow> = emptyList(),
    val attendanceForSession: Map<Long, AttendanceStatus> = emptyMap(),
    val sessionCounts: SessionCounts = SessionCounts(),
    val latestZiyadahMap: Map<Long, Int> = emptyMap(),
    val isLoading: Boolean = true
)

sealed interface HalaqohUiEvent {
    data class ShowMessage(val text: String) : HalaqohUiEvent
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
    private val selectedSession = MutableStateFlow(
        savedStateHandle.get<Int>(KEY_SELECTED_SESSION)?.takeIf { it == 1 || it == 2 } ?: 1
    )

    private val _editorState = MutableStateFlow(restoreEditorState())
    val editorState: StateFlow<SetoranEditorState?> = _editorState.asStateFlow()

    private val _events = Channel<HalaqohUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val attendanceForDate = selectedDate.flatMapLatest { repository.observeAttendanceForDate(it) }
    private val setoranForDate = selectedDate.flatMapLatest { repository.observeSetoranForDate(it) }

    val uiState: StateFlow<HalaqohUiState> = combine(
        selectedDate,
        selectedSession,
        preferences.settings,
        repository.observeSantri(),
        combine(attendanceForDate, setoranForDate, repository.observeLatestZiyadah()) { att, set, latest ->
            Triple(att, set, latest)
        }
    ) { dateIso, session, settings, santriList, (attendanceList, setoranList, latestList) ->
        val nameMap = santriList.associate { it.id to it.name }
        val latestMap = latestList.associate { it.santriId to it.zEnd }
        val setoranRows = setoranList.map { entry ->
            SetoranListRow(
                entry = entry,
                santriName = nameMap[entry.santriId] ?: "Santri"
            )
        }

        val attMap = attendanceList
            .filter { it.session == session }
            .associate { it.santriId to it.status }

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

        HalaqohUiState(
            selectedDateIso = dateIso,
            selectedSession = session,
            settings = settings,
            santriList = santriList,
            setoranRows = setoranRows,
            attendanceForSession = attMap,
            sessionCounts = SessionCounts(h, s, i, a, u),
            latestZiyadahMap = latestMap,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HalaqohUiState(
            selectedDateIso = selectedDate.value,
            selectedSession = selectedSession.value
        )
    )

    fun shiftDate(deltaDays: Long) {
        updateSelectedDate(DateUtils.shiftDays(selectedDate.value, deltaDays))
    }

    fun selectDateIso(dateIso: String) {
        updateSelectedDate(dateIso)
    }

    fun selectToday() {
        updateSelectedDate(DateUtils.todayIso())
    }

    private fun updateSelectedDate(iso: String) {
        selectedDate.value = iso
        savedStateHandle[KEY_SELECTED_DATE] = iso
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
            repository.toggleAttendanceAtomic(santriId, dateIso, session, status)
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

    // --- Editor (single source of truth persisted in SavedStateHandle) ---
    private fun setEditor(state: SetoranEditorState?) {
        _editorState.value = state
        persistEditorState(state)
    }

    private fun updateEditor(transform: (SetoranEditorState) -> SetoranEditorState) {
        val next = _editorState.value?.let(transform) ?: return
        setEditor(next)
    }

    private fun persistEditorState(state: SetoranEditorState?) {
        savedStateHandle[KEY_ED_OPEN] = state != null
        if (state == null) return
        savedStateHandle[KEY_ED_ENTRY_ID] = state.entryId ?: -1L
        savedStateHandle[KEY_ED_SANTRI_ID] = state.santriId
        savedStateHandle[KEY_ED_DATE] = state.dateIso
        savedStateHandle[KEY_ED_Z_START] = state.zStartText
        savedStateHandle[KEY_ED_Z_END] = state.zEndText
        savedStateHandle[KEY_ED_M_PAGES] = state.mPages
        savedStateHandle[KEY_ED_M_REPS] = state.mReps
        savedStateHandle[KEY_ED_WIRID] = state.wiridJuz.joinToString(",")
        savedStateHandle[KEY_ED_NOTE] = state.note
        savedStateHandle[KEY_ED_EXPANDED] = state.expanded.joinToString(",") { it.name }
        savedStateHandle[KEY_ED_DIRTY] = state.isDirty
        savedStateHandle[KEY_ED_AUTO_Z] = state.isAutoZiyadahPrefill
    }

    private fun restoreEditorState(): SetoranEditorState? {
        if (savedStateHandle.get<Boolean>(KEY_ED_OPEN) != true) return null
        val santriId = savedStateHandle.get<Long>(KEY_ED_SANTRI_ID) ?: return null
        val dateIso = savedStateHandle.get<String>(KEY_ED_DATE) ?: return null
        val rawEntryId = savedStateHandle.get<Long>(KEY_ED_ENTRY_ID) ?: -1L
        val wirid = QuranPages.parseWiridJuz(savedStateHandle.get<String>(KEY_ED_WIRID))
        val expandedNames = savedStateHandle.get<String>(KEY_ED_EXPANDED).orEmpty()
        val expanded = expandedNames.split(",")
            .mapNotNull { name -> EditorSection.entries.firstOrNull { it.name == name } }
            .toSet()
        return SetoranEditorState(
            entryId = rawEntryId.takeIf { it > 0L },
            santriId = santriId,
            dateIso = dateIso,
            zStartText = savedStateHandle.get<String>(KEY_ED_Z_START).orEmpty(),
            zEndText = savedStateHandle.get<String>(KEY_ED_Z_END).orEmpty(),
            mPages = savedStateHandle.get<Int>(KEY_ED_M_PAGES) ?: 0,
            mReps = savedStateHandle.get<Int>(KEY_ED_M_REPS) ?: 0,
            wiridJuz = wirid,
            note = savedStateHandle.get<String>(KEY_ED_NOTE).orEmpty(),
            expanded = expanded,
            isSaving = false,
            isDirty = savedStateHandle.get<Boolean>(KEY_ED_DIRTY) ?: false,
            isAutoZiyadahPrefill = savedStateHandle.get<Boolean>(KEY_ED_AUTO_Z) ?: false
        )
    }

    fun openNewEditor() {
        val state = uiState.value
        val firstSantri = state.santriList.firstOrNull()
        if (firstSantri == null) {
            viewModelScope.launch {
                _events.send(HalaqohUiEvent.ShowMessage("Tambahkan santri di Pengaturan terlebih dahulu"))
            }
            return
        }
        val defaultStart = QuranPages.defaultNextZiyadahStart(state.latestZiyadahMap[firstSantri.id])
        setEditor(
            SetoranEditorState(
                entryId = null,
                santriId = firstSantri.id,
                dateIso = state.selectedDateIso,
                zStartText = defaultStart.toString(),
                zEndText = defaultStart.toString(),
                expanded = emptySet(),
                isDirty = false,
                isAutoZiyadahPrefill = true
            )
        )
    }

    fun openEditEditor(entry: SetoranEntryEntity) {
        setEditor(
            SetoranEditorState(
                entryId = entry.id,
                santriId = entry.santriId,
                dateIso = entry.dateIso,
                zStartText = entry.zStart?.toString().orEmpty(),
                zEndText = entry.zEnd?.toString().orEmpty(),
                mPages = entry.mPages ?: 0,
                mReps = entry.mReps ?: 0,
                wiridJuz = QuranPages.parseWiridJuz(entry.wiridJuz),
                note = entry.note,
                expanded = emptySet(),
                isDirty = false,
                isAutoZiyadahPrefill = false
            )
        )
    }

    fun closeEditor() {
        setEditor(null)
    }

    fun toggleEditorSection(section: EditorSection) {
        updateEditor { current ->
            val next = if (section in current.expanded) current.expanded - section else current.expanded + section
            current.copy(expanded = next)
        }
    }

    fun onEditorSantriChange(santriId: Long) {
        val latestMap = uiState.value.latestZiyadahMap
        updateEditor { current ->
            if (current.isEditMode) {
                current.copy(santriId = santriId, isDirty = true, validationError = null)
            } else {
                val nextStart = QuranPages.defaultNextZiyadahStart(latestMap[santriId])
                current.copy(
                    santriId = santriId,
                    zStartText = nextStart.toString(),
                    zEndText = nextStart.toString(),
                    isAutoZiyadahPrefill = true,
                    validationError = null
                )
            }
        }
    }

    fun onZiyadahStartInput(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(3)
        updateEditor { it.copy(zStartText = digits, isDirty = true, isAutoZiyadahPrefill = false, validationError = null) }
    }

    fun onZiyadahEndInput(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(3)
        updateEditor { it.copy(zEndText = digits, isDirty = true, isAutoZiyadahPrefill = false, validationError = null) }
    }

    fun stepZiyadahStart(delta: Int) {
        val latestMap = uiState.value.latestZiyadahMap
        updateEditor { current ->
            val base = (current.zStartText.toIntOrNull()
                ?: QuranPages.defaultNextZiyadahStart(latestMap[current.santriId]))
                .coerceIn(QuranPages.MIN_PAGE, QuranPages.MAX_PAGE)
            val nextStart = (base + delta).coerceIn(QuranPages.MIN_PAGE, QuranPages.MAX_PAGE)
            val currentEnd = current.zEndText.toIntOrNull()
            val nextEnd = if (currentEnd == null || currentEnd < nextStart || currentEnd > QuranPages.MAX_PAGE) {
                nextStart
            } else {
                currentEnd
            }
            current.copy(
                zStartText = nextStart.toString(),
                zEndText = nextEnd.toString(),
                isDirty = true,
                isAutoZiyadahPrefill = false,
                validationError = null
            )
        }
    }

    fun stepZiyadahEnd(delta: Int) {
        val latestMap = uiState.value.latestZiyadahMap
        updateEditor { current ->
            val start = (current.zStartText.toIntOrNull()
                ?: QuranPages.defaultNextZiyadahStart(latestMap[current.santriId]))
                .coerceIn(QuranPages.MIN_PAGE, QuranPages.MAX_PAGE)
            val baseEnd = (current.zEndText.toIntOrNull() ?: start)
                .coerceIn(start, QuranPages.MAX_PAGE)
            val nextEnd = (baseEnd + delta).coerceIn(start, QuranPages.MAX_PAGE)
            current.copy(
                zStartText = start.toString(),
                zEndText = nextEnd.toString(),
                isDirty = true,
                isAutoZiyadahPrefill = false,
                validationError = null
            )
        }
    }

    fun clearEditorZiyadah() {
        updateEditor { it.copy(zStartText = "", zEndText = "", isDirty = true, isAutoZiyadahPrefill = false, validationError = null) }
    }

    fun stepMurojaahPages(delta: Int) {
        updateEditor { current ->
            val nextPages = (current.mPages + delta).coerceIn(0, QuranPages.MAX_PAGE)
            val nextReps = when {
                nextPages == 0 -> 0
                current.mReps == 0 -> 1
                else -> current.mReps
            }
            current.copy(mPages = nextPages, mReps = nextReps, isDirty = true, validationError = null)
        }
    }

    fun stepMurojaahReps(delta: Int) {
        updateEditor { current ->
            val nextReps = (current.mReps + delta).coerceIn(0, 50)
            val nextPages = when {
                nextReps == 0 -> 0
                current.mPages == 0 -> 1
                else -> current.mPages
            }
            current.copy(mPages = nextPages, mReps = nextReps, isDirty = true, validationError = null)
        }
    }

    fun toggleMurojaahPreset(rep: Int) {
        updateEditor { current ->
            if (current.mPages > 0 && current.mReps == rep) {
                current.copy(mPages = 0, mReps = 0, isDirty = true, validationError = null)
            } else {
                current.copy(
                    mPages = if (current.mPages == 0) 1 else current.mPages,
                    mReps = rep,
                    isDirty = true,
                    validationError = null
                )
            }
        }
    }

    fun clearEditorMurojaah() {
        updateEditor { it.copy(mPages = 0, mReps = 0, isDirty = true, validationError = null) }
    }

    fun toggleEditorWirid(juz: Int) {
        updateEditor { current ->
            val next = if (juz in current.wiridJuz) {
                current.wiridJuz - juz
            } else {
                (current.wiridJuz + juz).sorted()
            }
            current.copy(wiridJuz = next, isDirty = true, validationError = null)
        }
    }

    fun clearEditorWirid() {
        updateEditor { it.copy(wiridJuz = emptyList(), isDirty = true, validationError = null) }
    }

    fun onEditorNoteInput(value: String) {
        updateEditor { it.copy(note = value, isDirty = true, validationError = null) }
    }

    fun clearEditorNote() {
        updateEditor { it.copy(note = "", isDirty = true, validationError = null) }
    }

    fun saveEditorEntry() {
        val ed = _editorState.value ?: return
        if (ed.isSaving) return

        val zParsed = QuranPages.parseZiyadahRange(ed.zStartText, ed.zEndText)
        if (zParsed is QuranPages.ZiyadahParseResult.Error) {
            updateEditor {
                it.copy(
                    expanded = it.expanded + EditorSection.ZIYADAH,
                    validationError = zParsed.message
                )
            }
            return
        }
        val zRange = (zParsed as? QuranPages.ZiyadahParseResult.Valid)?.range
        val hasMurojaah = ed.mPages > 0 && ed.mReps > 0
        if (zRange == null && !hasMurojaah && ed.wiridJuz.isEmpty() && ed.note.isBlank()) {
            updateEditor { it.copy(validationError = "Isi minimal satu bagian setoran sebelum menyimpan.") }
            return
        }

        _editorState.update { it?.copy(isSaving = true, validationError = null) }
        viewModelScope.launch {
            val saved = repository.saveSetoranEntry(
                entryId = ed.entryId,
                santriId = ed.santriId,
                dateIso = ed.dateIso,
                zRange = zRange,
                mPages = ed.mPages.takeIf { hasMurojaah },
                mReps = ed.mReps.takeIf { hasMurojaah },
                wiridJuzList = ed.wiridJuz,
                note = ed.note
            )
            if (saved) {
                setEditor(null)
                _events.send(
                    HalaqohUiEvent.ShowMessage(
                        if (ed.isEditMode) "Setoran diperbarui" else "Setoran tersimpan"
                    )
                )
            } else {
                setEditor(null)
                _events.send(HalaqohUiEvent.ShowMessage("Entri sudah tidak ditemukan"))
            }
        }
    }

    fun deleteEditorEntry() {
        val ed = _editorState.value ?: return
        val id = ed.entryId ?: return
        if (ed.isSaving) return
        _editorState.update { it?.copy(isSaving = true) }
        viewModelScope.launch {
            repository.deleteSetoranEntry(id)
            setEditor(null)
            _events.send(HalaqohUiEvent.ShowMessage("Entri setoran dihapus"))
        }
    }

    fun copyDailyZiyadahWaFormat() {
        val lines = uiState.value.setoranRows
            .filter { it.entry.zNotation.isNotBlank() }
            .map { "${it.entry.zNotation} ${it.santriName}" }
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

    companion object {
        private const val KEY_SELECTED_DATE = "selected_date"
        private const val KEY_SELECTED_SESSION = "selected_session"
        private const val KEY_ED_OPEN = "ed_open"
        private const val KEY_ED_ENTRY_ID = "ed_entry_id"
        private const val KEY_ED_SANTRI_ID = "ed_santri_id"
        private const val KEY_ED_DATE = "ed_date"
        private const val KEY_ED_Z_START = "ed_z_start"
        private const val KEY_ED_Z_END = "ed_z_end"
        private const val KEY_ED_M_PAGES = "ed_m_pages"
        private const val KEY_ED_M_REPS = "ed_m_reps"
        private const val KEY_ED_WIRID = "ed_wirid"
        private const val KEY_ED_NOTE = "ed_note"
        private const val KEY_ED_EXPANDED = "ed_expanded"
        private const val KEY_ED_DIRTY = "ed_dirty"
        private const val KEY_ED_AUTO_Z = "ed_auto_z"
    }
}
