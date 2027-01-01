package id.halaqohku.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.halaqohku.app.data.HalaqohRepository
import id.halaqohku.app.data.db.Marhalah
import id.halaqohku.app.data.db.SantriEntity
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SantriSummaryItem(
    val santri: SantriEntity,
    val lastZiyadahPage: Int?
)

data class SantriUiState(
    val query: String = "",
    val showArchived: Boolean = false,
    val items: List<SantriSummaryItem> = emptyList(),
    val totalCount: Int = 0,
    val archivedCount: Int = 0,
    val isLoading: Boolean = true
)

class SantriViewModel(private val repository: HalaqohRepository) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val showArchived = MutableStateFlow(false)
    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private var activeSantriCache: List<SantriEntity> = emptyList()

    val uiState: StateFlow<SantriUiState> = combine(
        searchQuery,
        showArchived,
        repository.observeSantri(),
        repository.observeArchivedSantri(),
        repository.observeLatestZiyadah()
    ) { query, archivedOnly, activeList, archivedList, latestList ->
        activeSantriCache = activeList
        val latestMap = latestList.associate { it.santriId to it.zEnd }
        val sourceList = if (archivedOnly) archivedList else activeList
        val filtered = sourceList
            .filter {
                query.isBlank() ||
                    it.name.contains(query, ignoreCase = true) ||
                    it.groupNote.contains(query, ignoreCase = true)
            }
            .map { SantriSummaryItem(it, latestMap[it.id]) }

        SantriUiState(
            query = query,
            showArchived = archivedOnly,
            items = filtered,
            totalCount = activeList.size,
            archivedCount = archivedList.size,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SantriUiState()
    )

    fun updateQuery(query: String) {
        searchQuery.value = query
    }

    fun setShowArchived(archived: Boolean) {
        showArchived.value = archived
    }

    fun addSantri(name: String, groupNote: String, marhalah: Marhalah = Marhalah.TAMHIDI) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val duplicate = activeSantriCache.any {
            it.name.equals(trimmed, ignoreCase = true)
        }
        viewModelScope.launch {
            repository.addSantri(trimmed, groupNote, marhalah)
            val msg = if (duplicate) {
                "$trimmed ditambahkan (nama serupa sudah ada)"
            } else {
                "$trimmed ditambahkan"
            }
            _messages.send(msg)
        }
    }

    fun updateSantri(
        santri: SantriEntity,
        name: String,
        groupNote: String,
        marhalah: Marhalah = santri.marhalah
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateSantri(santri, trimmed, groupNote, marhalah)
            _messages.send("Data $trimmed diperbarui")
        }
    }

    fun archiveSantri(santri: SantriEntity) {
        viewModelScope.launch {
            repository.archiveSantri(santri)
            _messages.send("${santri.name} diarsipkan")
        }
    }

    fun unarchiveSantri(santri: SantriEntity) {
        viewModelScope.launch {
            repository.unarchiveSantri(santri)
            _messages.send("${santri.name} dipulihkan")
        }
    }

    fun deleteSantriPermanently(santri: SantriEntity) {
        viewModelScope.launch {
            repository.deleteSantriPermanently(santri)
            _messages.send("${santri.name} dihapus permanen")
        }
    }
}
