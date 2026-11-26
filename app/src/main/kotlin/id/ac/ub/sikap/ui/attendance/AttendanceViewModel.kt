package id.ac.ub.sikap.ui.attendance

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.ac.ub.sikap.data.model.AttendanceRecord
import id.ac.ub.sikap.data.repository.AttendanceRepository
import id.ac.ub.sikap.data.repository.AuthRepository
import id.ac.ub.sikap.util.Formatters
import id.ac.ub.sikap.util.ImageUtils
import id.ac.ub.sikap.util.toFriendlyMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AttendanceUiState(
    val records: List<AttendanceRecord> = emptyList(),
    /** photo_path -> signed URL dari Cloud Storage */
    val photoUrls: Map<String, String> = emptyMap(),
    val selectedPhoto: Uri? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val message: String? = null,
    val currentUserId: String? = null,
) {
    private val myToday get() = records.filter { it.userId == currentUserId && Formatters.isToday(it.recordedAt) }
    val todayCheckIn get() = myToday.lastOrNull { it.status == STATUS_IN }
    val todayCheckOut get() = myToday.firstOrNull { it.status == STATUS_OUT }
    val suggestedStatus get() = if (todayCheckIn == null) STATUS_IN else STATUS_OUT

    companion object {
        const val STATUS_IN = "check_in"
        const val STATUS_OUT = "check_out"
    }
}

/** Fitur Anggota 1: Create + Read (+ Delete) absensi dengan upload foto ke Supabase Storage. */
class AttendanceViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AttendanceRepository()
    private val _uiState = MutableStateFlow(AttendanceUiState(currentUserId = AuthRepository().currentUserId()))
    val uiState: StateFlow<AttendanceUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            runCatching {
                val records = repository.list()
                val urls = repository.signedUrls(records.mapNotNull { it.photoPath })
                records to urls
            }.onSuccess { (records, urls) ->
                _uiState.update { it.copy(records = records, photoUrls = urls, isLoading = false) }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, message = e.toFriendlyMessage()) }
            }
        }
    }

    fun selectPhoto(uri: Uri?) = _uiState.update { it.copy(selectedPhoto = uri) }

    fun submit(status: String, note: String) {
        val photo = _uiState.value.selectedPhoto
        if (photo == null) {
            _uiState.update { it.copy(message = "Ambil foto selfie terlebih dahulu.") }
            return
        }
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            runCatching {
                val jpeg = withContext(Dispatchers.IO) { ImageUtils.compressToJpeg(getApplication(), photo) }
                repository.create(status, jpeg, note.trim().ifBlank { null })
            }.onSuccess {
                val label = if (status == AttendanceUiState.STATUS_IN) "masuk" else "pulang"
                _uiState.update { it.copy(isSaving = false, selectedPhoto = null, message = "Absen $label berhasil dicatat.") }
                load()
            }.onFailure { e ->
                _uiState.update { it.copy(isSaving = false, message = e.toFriendlyMessage()) }
            }
        }
    }

    fun delete(record: AttendanceRecord) {
        viewModelScope.launch {
            runCatching { repository.delete(record) }
                .onSuccess {
                    _uiState.update { s -> s.copy(records = s.records - record, message = "Data absensi dihapus.") }
                }
                .onFailure { e -> _uiState.update { it.copy(message = e.toFriendlyMessage()) } }
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }
}
