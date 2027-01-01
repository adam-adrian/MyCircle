package id.halaqohku.app.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.halaqohku.app.data.AppPreferences
import id.halaqohku.app.data.CsvExporter
import id.halaqohku.app.data.HalaqohRepository
import id.halaqohku.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ExportRange(val label: String, val slug: String) {
    HARI("Tanggal ini", "tanggal"),
    BULAN("Bulan aktif", "bulan"),
    SEMUA("Semua", "semua")
}

enum class ExportKind(val prefix: String, val label: String) {
    ABSENSI("absensi", "CSV Absensi"),
    SETORAN("setoran", "CSV Setoran")
}

data class ExportUiState(
    val range: ExportRange = ExportRange.BULAN,
    val absensiCount: Int = 0,
    val setoranCount: Int = 0,
    val isLoading: Boolean = true
) {
    fun fileName(kind: ExportKind, activeDateIso: String): String =
        buildExportFileName(kind, range, activeDateIso)
}

fun buildExportFileName(kind: ExportKind, range: ExportRange, activeDateIso: String): String {
    val suffix = when (range) {
        ExportRange.HARI -> activeDateIso
        ExportRange.BULAN -> DateUtils.monthPrefix(activeDateIso)
        ExportRange.SEMUA -> "semua"
    }
    return "${kind.prefix}_$suffix.csv"
}

sealed interface ExportEvent {
    data class ShowMessage(val text: String) : ExportEvent
    data class LaunchSaveDocument(val suggestedFileName: String) : ExportEvent
    data class ShareReady(val fileName: String, val tempFile: java.io.File) : ExportEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class ExportViewModel(
    private val repository: HalaqohRepository,
    private val preferences: AppPreferences,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val rangeFlow = MutableStateFlow(
        ExportRange.entries.firstOrNull { it.name == savedStateHandle.get<String>(KEY_RANGE) }
            ?: ExportRange.BULAN
    )
    private val dateFlow = MutableStateFlow(
        savedStateHandle.get<String>(KEY_DATE) ?: DateUtils.todayIso()
    )

    private val _events = Channel<ExportEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<ExportUiState> = combine(rangeFlow, dateFlow) { range, date ->
        range to date
    }.flatMapLatest { (range, date) ->
        val dateIso = if (range == ExportRange.HARI) date else null
        val monthPrefix = if (range == ExportRange.BULAN) DateUtils.monthPrefix(date) else null
        combine(
            repository.observeAttendanceExportCount(dateIso, monthPrefix),
            repository.observeSetoranExportCount(dateIso, monthPrefix)
        ) { attCount, setCount ->
            ExportUiState(
                range = range,
                absensiCount = attCount,
                setoranCount = setCount,
                isLoading = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExportUiState(range = rangeFlow.value, isLoading = true)
    )

    fun syncActiveDate(dateIso: String) {
        dateFlow.value = dateIso
        savedStateHandle[KEY_DATE] = dateIso
    }

    fun selectRange(range: ExportRange) {
        rangeFlow.value = range
        savedStateHandle[KEY_RANGE] = range.name
    }

    fun requestSaveCsv(kind: ExportKind) {
        val range = rangeFlow.value
        val activeDate = dateFlow.value
        viewModelScope.launch {
            val count = countFor(kind, range, activeDate)
            if (count == 0) {
                _events.send(
                    ExportEvent.ShowMessage(
                        if (kind == ExportKind.ABSENSI) "Belum ada data absensi untuk periode ini"
                        else "Belum ada data setoran untuk periode ini"
                    )
                )
                return@launch
            }
            savedStateHandle[KEY_PENDING_KIND] = kind.name
            savedStateHandle[KEY_PENDING_RANGE] = range.name
            savedStateHandle[KEY_PENDING_DATE] = activeDate
            _events.send(ExportEvent.LaunchSaveDocument(buildExportFileName(kind, range, activeDate)))
        }
    }

    fun completeSaveCsv(context: Context, uri: Uri?) {
        val kindName = savedStateHandle.get<String>(KEY_PENDING_KIND)
        val rangeName = savedStateHandle.get<String>(KEY_PENDING_RANGE)
        val activeDate = savedStateHandle.get<String>(KEY_PENDING_DATE)
        clearPendingSave()

        if (uri == null) return
        val kind = ExportKind.entries.firstOrNull { it.name == kindName }
        val range = ExportRange.entries.firstOrNull { it.name == rangeName }
        if (kind == null || range == null || activeDate == null) {
            viewModelScope.launch {
                _events.send(ExportEvent.ShowMessage("Permintaan ekspor sudah tidak valid, silakan ulangi"))
            }
            return
        }

        val appContext = context.applicationContext
        viewModelScope.launch {
            val payload = buildExportPayload(kind, range, activeDate) ?: return@launch
            val result = withContext(Dispatchers.IO) {
                CsvExporter.writeToUri(appContext, uri, payload.second)
            }
            val msg = if (result.isSuccess) {
                "${payload.first} berhasil disimpan"
            } else {
                "Gagal menyimpan CSV: ${result.exceptionOrNull()?.localizedMessage}"
            }
            _events.send(ExportEvent.ShowMessage(msg))
        }
    }

    fun requestShareCsv(context: Context, kind: ExportKind) {
        val range = rangeFlow.value
        val activeDate = dateFlow.value
        val appContext = context.applicationContext
        viewModelScope.launch {
            val payload = buildExportPayload(kind, range, activeDate) ?: return@launch
            val fileResult = withContext(Dispatchers.IO) {
                runCatching { CsvExporter.writeTempCsvFile(appContext, payload.first, payload.second) }
            }
            fileResult.onSuccess { file ->
                _events.send(ExportEvent.ShareReady(payload.first, file))
            }.onFailure {
                _events.send(ExportEvent.ShowMessage("Gagal menyiapkan CSV: ${it.localizedMessage}"))
            }
        }
    }

    private fun clearPendingSave() {
        savedStateHandle.remove<String>(KEY_PENDING_KIND)
        savedStateHandle.remove<String>(KEY_PENDING_RANGE)
        savedStateHandle.remove<String>(KEY_PENDING_DATE)
    }

    private suspend fun countFor(kind: ExportKind, range: ExportRange, activeDate: String): Int {
        val dateIso = if (range == ExportRange.HARI) activeDate else null
        val monthPrefix = if (range == ExportRange.BULAN) DateUtils.monthPrefix(activeDate) else null
        return when (kind) {
            ExportKind.ABSENSI -> repository.getAttendanceExportRows(dateIso, monthPrefix).size
            ExportKind.SETORAN -> repository.getSetoranExportRows(dateIso, monthPrefix).size
        }
    }

    private suspend fun buildExportPayload(
        kind: ExportKind,
        range: ExportRange,
        activeDate: String
    ): Pair<String, String>? {
        val dateIso = if (range == ExportRange.HARI) activeDate else null
        val monthPrefix = if (range == ExportRange.BULAN) DateUtils.monthPrefix(activeDate) else null
        val fileName = buildExportFileName(kind, range, activeDate)

        return withContext(Dispatchers.IO) {
            when (kind) {
                ExportKind.ABSENSI -> {
                    val rows = repository.getAttendanceExportRows(dateIso, monthPrefix)
                    if (rows.isEmpty()) {
                        _events.send(ExportEvent.ShowMessage("Belum ada data absensi untuk periode ini"))
                        null
                    } else {
                        val settings = preferences.settings.value
                        fileName to CsvExporter.buildAbsensiCsv(rows, settings.session1Name, settings.session2Name)
                    }
                }
                ExportKind.SETORAN -> {
                    val rows = repository.getSetoranExportRows(dateIso, monthPrefix)
                    if (rows.isEmpty()) {
                        _events.send(ExportEvent.ShowMessage("Belum ada data setoran untuk periode ini"))
                        null
                    } else {
                        fileName to CsvExporter.buildSetoranCsv(rows)
                    }
                }
            }
        }
    }

    fun clearAllRecords() {
        viewModelScope.launch {
            repository.clearAllRecords()
            _events.send(ExportEvent.ShowMessage("Riwayat absensi & setoran dibersihkan"))
        }
    }

    companion object {
        private const val KEY_RANGE = "export_range"
        private const val KEY_DATE = "export_date"
        private const val KEY_PENDING_KIND = "pending_kind"
        private const val KEY_PENDING_RANGE = "pending_range"
        private const val KEY_PENDING_DATE = "pending_date"
    }
}
