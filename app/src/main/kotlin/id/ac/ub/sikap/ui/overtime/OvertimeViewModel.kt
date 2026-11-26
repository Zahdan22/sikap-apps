package id.ac.ub.sikap.ui.overtime

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.ac.ub.sikap.data.model.NewOvertimeRequest
import id.ac.ub.sikap.data.model.OvertimeRequest
import id.ac.ub.sikap.data.model.RequestStatus
import id.ac.ub.sikap.data.repository.OvertimeRepository
import id.ac.ub.sikap.util.toFriendlyMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class OvertimeUiState(
    val requests: List<OvertimeRequest> = emptyList(),
    val statusFilter: String? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val message: String? = null,
) {
    val visibleRequests get() = statusFilter?.let { f -> requests.filter { it.status == f } } ?: requests
    val pendingCount get() = requests.count { it.status == RequestStatus.PENDING }

    /** Total jam lembur yang disetujui pada bulan berjalan. */
    val approvedHoursThisMonth: Double
        get() {
            val prefix = LocalDate.now().toString().take(7) // yyyy-MM
            return requests.filter { it.status == RequestStatus.APPROVED && it.overtimeDate.startsWith(prefix) }.sumOf { it.hours }
        }
}

/** Fitur Anggota 4: Create + Read pengajuan lembur, Update status (manager), Delete (batal). */
class OvertimeViewModel(private val repository: OvertimeRepository = OvertimeRepository()) : ViewModel() {
    private val _uiState = MutableStateFlow(OvertimeUiState())
    val uiState: StateFlow<OvertimeUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            runCatching { repository.list() }
                .onSuccess { list -> _uiState.update { it.copy(requests = list, isLoading = false) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, message = e.toFriendlyMessage()) } }
        }
    }

    fun setFilter(status: String?) = _uiState.update { it.copy(statusFilter = status) }

    fun submit(date: LocalDate?, hoursText: String, reason: String) {
        val hours = hoursText.replace(',', '.').toDoubleOrNull()
        val error = when {
            date == null -> "Pilih tanggal lembur."
            hours == null || hours <= 0 -> "Isi jumlah jam lembur dengan angka."
            hours > 12 -> "Lembur maksimal 12 jam per hari."
            reason.trim().length < 5 -> "Keterangan pekerjaan minimal 5 karakter."
            else -> null
        }
        if (error != null) return _uiState.update { it.copy(message = error) }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            runCatching { repository.create(NewOvertimeRequest(date.toString(), hours!!, reason.trim())) }
                .onSuccess {
                    _uiState.update { it.copy(isSaving = false, saved = true, message = "Pengajuan lembur terkirim.") }
                    load()
                }
                .onFailure { e -> _uiState.update { it.copy(isSaving = false, message = e.toFriendlyMessage()) } }
        }
    }

    fun review(id: Long, approve: Boolean) {
        val status = if (approve) RequestStatus.APPROVED else RequestStatus.REJECTED
        viewModelScope.launch {
            runCatching { repository.updateStatus(id, status) }
                .onSuccess {
                    _uiState.update { s ->
                        s.copy(
                            requests = s.requests.map { if (it.id == id) it.copy(status = status) else it },
                            message = if (approve) "Lembur disetujui." else "Lembur ditolak.",
                        )
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(message = e.toFriendlyMessage()) } }
        }
    }

    fun cancel(id: Long) {
        viewModelScope.launch {
            runCatching { repository.delete(id) }
                .onSuccess { _uiState.update { s -> s.copy(requests = s.requests.filterNot { it.id == id }, message = "Pengajuan dibatalkan.") } }
                .onFailure { e -> _uiState.update { it.copy(message = e.toFriendlyMessage()) } }
        }
    }

    fun savedHandled() = _uiState.update { it.copy(saved = false) }
    fun messageShown() = _uiState.update { it.copy(message = null) }
}
