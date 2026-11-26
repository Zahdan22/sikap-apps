package id.ac.ub.sikap.ui.leave

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.ac.ub.sikap.data.model.LeaveRequest
import id.ac.ub.sikap.data.model.NewLeaveRequest
import id.ac.ub.sikap.data.model.RequestStatus
import id.ac.ub.sikap.data.repository.LeaveRepository
import id.ac.ub.sikap.util.toFriendlyMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class LeaveUiState(
    val requests: List<LeaveRequest> = emptyList(),
    val statusFilter: String? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val message: String? = null,
) {
    val visibleRequests get() = statusFilter?.let { f -> requests.filter { it.status == f } } ?: requests
    val pendingCount get() = requests.count { it.status == RequestStatus.PENDING }
}

/** Fitur Anggota 3: Create + Read pengajuan izin, Update status (manager), Delete (batal). */
class LeaveViewModel(private val repository: LeaveRepository = LeaveRepository()) : ViewModel() {
    private val _uiState = MutableStateFlow(LeaveUiState())
    val uiState: StateFlow<LeaveUiState> = _uiState.asStateFlow()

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

    fun submit(date: LocalDate?, type: String, reason: String) {
        val error = when {
            date == null -> "Pilih tanggal izin."
            date.isBefore(LocalDate.now()) -> "Tanggal izin tidak boleh sebelum hari ini."
            reason.trim().length < 5 -> "Alasan minimal 5 karakter."
            else -> null
        }
        if (error != null) return _uiState.update { it.copy(message = error) }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            runCatching { repository.create(NewLeaveRequest(date.toString(), type, reason.trim())) }
                .onSuccess {
                    _uiState.update { it.copy(isSaving = false, saved = true, message = "Pengajuan izin terkirim.") }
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
                            message = if (approve) "Izin disetujui." else "Izin ditolak.",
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
