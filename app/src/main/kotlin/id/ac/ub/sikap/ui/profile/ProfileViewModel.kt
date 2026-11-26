package id.ac.ub.sikap.ui.profile

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.ac.ub.sikap.data.repository.AuthRepository
import id.ac.ub.sikap.data.repository.ProfileRepository
import id.ac.ub.sikap.util.ImageUtils
import id.ac.ub.sikap.util.toFriendlyMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ProfileUiState(
    val email: String? = null,
    val isSaving: Boolean = false,
    val isUploading: Boolean = false,
    /** Naik setiap kali profil berubah sehingga SessionViewModel memuat ulang. */
    val changeVersion: Int = 0,
    val message: String? = null,
)

/** Edit profil + upload foto profil ke Cloud Storage (bucket `avatars`). */
class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ProfileRepository()
    private val _uiState = MutableStateFlow(ProfileUiState(email = AuthRepository().currentEmail()))
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun save(fullName: String, phone: String) {
        val name = fullName.trim()
        val cleanPhone = phone.trim()
        val error = when {
            name.length < 3 -> "Nama minimal 3 karakter."
            cleanPhone.isNotEmpty() && !cleanPhone.matches(Regex("^[0-9+ ]{8,16}$")) -> "Nomor HP tidak valid."
            else -> null
        }
        if (error != null) return _uiState.update { it.copy(message = error) }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            runCatching { repository.updateProfile(name, cleanPhone.ifEmpty { null }) }
                .onSuccess { _uiState.update { it.copy(isSaving = false, changeVersion = it.changeVersion + 1, message = "Profil disimpan.") } }
                .onFailure { e -> _uiState.update { it.copy(isSaving = false, message = e.toFriendlyMessage()) } }
        }
    }

    fun uploadAvatar(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploading = true) }
            runCatching {
                val jpeg = withContext(Dispatchers.IO) { ImageUtils.compressToJpeg(getApplication(), uri, maxSize = 512) }
                repository.uploadAvatar(jpeg)
            }.onSuccess {
                _uiState.update { it.copy(isUploading = false, changeVersion = it.changeVersion + 1, message = "Foto profil diperbarui.") }
            }.onFailure { e ->
                _uiState.update { it.copy(isUploading = false, message = e.toFriendlyMessage()) }
            }
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }
}
