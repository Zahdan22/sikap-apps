package id.ac.ub.sikap.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.ac.ub.sikap.data.repository.AuthRepository
import id.ac.ub.sikap.util.toFriendlyMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
)

/** Mengelola form Login & Register. */
class AuthViewModel(private val repository: AuthRepository = AuthRepository()) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun login(email: String, password: String) {
        val cleanEmail = email.trim()
        when {
            !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() -> return setError("Format email tidak valid.")
            password.isEmpty() -> return setError("Password wajib diisi.")
        }
        run { repository.signIn(cleanEmail, password) }
    }

    fun register(fullName: String, email: String, password: String, confirm: String) {
        val cleanEmail = email.trim()
        when {
            fullName.trim().length < 3 -> return setError("Nama lengkap minimal 3 karakter.")
            !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() -> return setError("Format email tidak valid.")
            password.length < 6 -> return setError("Password minimal 6 karakter.")
            password != confirm -> return setError("Konfirmasi password tidak sama.")
        }
        run {
            val loggedIn = repository.signUp(fullName.trim(), cleanEmail, password)
            if (!loggedIn) {
                _uiState.update { it.copy(info = "Registrasi berhasil. Cek email untuk konfirmasi, lalu login.") }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(error = null, info = null) }

    private fun setError(message: String) = _uiState.update { it.copy(error = message, info = null) }

    private fun run(block: suspend () -> Unit) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { AuthUiState(isLoading = true) }
            runCatching { block() }
                .onSuccess { _uiState.update { it.copy(isLoading = false) } }
                .onFailure { e -> _uiState.update { AuthUiState(error = e.toFriendlyMessage()) } }
        }
    }
}
