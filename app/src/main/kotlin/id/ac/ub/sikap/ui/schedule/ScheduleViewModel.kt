package id.ac.ub.sikap.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.ac.ub.sikap.data.model.NewWorkSchedule
import id.ac.ub.sikap.data.model.Profile
import id.ac.ub.sikap.data.model.WorkSchedule
import id.ac.ub.sikap.data.repository.ProfileRepository
import id.ac.ub.sikap.data.repository.ScheduleRepository
import id.ac.ub.sikap.util.toFriendlyMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class ScheduleUiState(
    val schedules: List<WorkSchedule> = emptyList(),
    val employees: List<Profile> = emptyList(),
    val showUpcomingOnly: Boolean = true,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    /** true setelah simpan sukses -> layar menutup form. */
    val saved: Boolean = false,
    val message: String? = null,
) {
    val visibleSchedules: List<WorkSchedule>
        get() {
            if (!showUpcomingOnly) return schedules.sortedByDescending { it.workDate }
            val today = LocalDate.now().toString()
            return schedules.filter { it.workDate >= today }
        }
}

/** Fitur Anggota 2: Read jadwal (karyawan) + Create/Update/Delete jadwal (manager). */
class ScheduleViewModel(
    private val repository: ScheduleRepository = ScheduleRepository(),
    private val profileRepository: ProfileRepository = ProfileRepository(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    private var isManager = false

    fun start(isManager: Boolean) {
        this.isManager = isManager
        if (_uiState.value.schedules.isEmpty()) load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            runCatching {
                val schedules = repository.list()
                val employees = if (isManager) profileRepository.listEmployees() else emptyList()
                schedules to employees
            }.onSuccess { (schedules, employees) ->
                _uiState.update { it.copy(schedules = schedules, employees = employees, isLoading = false) }
            }.onFailure { e -> _uiState.update { it.copy(isLoading = false, message = e.toFriendlyMessage()) } }
        }
    }

    fun setUpcomingOnly(value: Boolean) = _uiState.update { it.copy(showUpcomingOnly = value) }

    fun save(editingId: Long?, employeeId: String?, date: LocalDate?, start: LocalTime?, end: LocalTime?, note: String) {
        val error = when {
            employeeId == null -> "Pilih karyawan."
            date == null -> "Pilih tanggal."
            start == null || end == null -> "Pilih jam mulai dan selesai."
            !end.isAfter(start) -> "Jam selesai harus setelah jam mulai."
            else -> null
        }
        if (error != null) return _uiState.update { it.copy(message = error) }

        val payload = NewWorkSchedule(employeeId!!, date.toString(), "$start:00", "$end:00", note.trim().ifBlank { null })
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            runCatching {
                if (editingId == null) repository.create(payload) else repository.update(editingId, payload)
            }.onSuccess {
                _uiState.update {
                    it.copy(isSaving = false, saved = true, message = if (editingId == null) "Jadwal ditambahkan." else "Jadwal diperbarui.")
                }
                load()
            }.onFailure { e -> _uiState.update { it.copy(isSaving = false, message = e.toFriendlyMessage()) } }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            runCatching { repository.delete(id) }
                .onSuccess { _uiState.update { s -> s.copy(schedules = s.schedules.filterNot { it.id == id }, message = "Jadwal dihapus.") } }
                .onFailure { e -> _uiState.update { it.copy(message = e.toFriendlyMessage()) } }
        }
    }

    fun savedHandled() = _uiState.update { it.copy(saved = false) }
    fun messageShown() = _uiState.update { it.copy(message = null) }
}
