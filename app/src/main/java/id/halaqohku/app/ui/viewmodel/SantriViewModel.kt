package id.halaqohku.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.halaqohku.app.data.HalaqohRepository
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
    val items: List<SantriSummaryItem> = emptyList(),
    val totalCount: Int = 0,
    val isLoading: Boolean = true
)

class SantriViewModel(private val repository: HalaqohRepository) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    val uiState: StateFlow<SantriUiState> = combine(
        searchQuery,
        repository.observeSantri(),
        repository.observeLatestZiyadah()
    ) { query, santriList, latestList ->
        val latestMap = latestList.associate { it.santriId to it.zEnd }
        val filtered = santriList
            .filter {
                query.isBlank() ||
                    it.name.contains(query, ignoreCase = true) ||
                    it.groupNote.contains(query, ignoreCase = true)
            }
            .map { SantriSummaryItem(it, latestMap[it.id]) }

        SantriUiState(
            query = query,
            items = filtered,
            totalCount = santriList.size,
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

    fun addSantri(name: String, groupNote: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.addSantri(trimmed, groupNote)
            _messages.send("$trimmed ditambahkan")
        }
    }

    fun updateSantri(santri: SantriEntity, name: String, groupNote: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateSantri(santri, trimmed, groupNote)
            _messages.send("Data $trimmed diperbarui")
        }
    }

    fun archiveSantri(santri: SantriEntity) {
        viewModelScope.launch {
            repository.archiveSantri(santri)
            _messages.send("${santri.name} diarsipkan (riwayat tetap aman)")
        }
    }

    fun deleteSantriPermanently(santri: SantriEntity) {
        viewModelScope.launch {
            repository.deleteSantriPermanently(santri)
            _messages.send("${santri.name} & riwayatnya dihapus permanen")
        }
    }
}
