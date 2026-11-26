package id.ac.ub.sikap.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.ac.ub.sikap.data.model.Profile
import id.ac.ub.sikap.data.repository.AuthRepository
import id.ac.ub.sikap.data.repository.ProfileRepository
import id.ac.ub.sikap.util.toFriendlyMessage
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val profile: Profile, val avatarUrl: String?) : SessionState
    data class Error(val message: String) : SessionState
}

/**
 * ViewModel tingkat aplikasi: memantau status login Supabase dan menyimpan profil user aktif
 * (nama, role karyawan/manager, foto) yang dipakai semua layar.
 */
class SessionViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val profileRepository: ProfileRepository = ProfileRepository(),
) : ViewModel() {

    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private var loadedUserId: String? = null

    init {
        viewModelScope.launch {
            authRepository.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val uid = status.session.user?.id
                        if (uid != loadedUserId || _state.value !is SessionState.LoggedIn) loadProfile()
                    }
                    is SessionStatus.NotAuthenticated -> {
                        loadedUserId = null
                        _state.value = SessionState.LoggedOut
                    }
                    is SessionStatus.Initializing -> _state.value = SessionState.Loading
                    is SessionStatus.RefreshFailure -> {
                        if (_state.value !is SessionState.LoggedIn) {
                            _state.value = SessionState.Error("Gagal memuat sesi. Periksa koneksi internet.")
                        }
                    }
                }
            }
        }
    }

    fun refreshProfile() = loadProfile()

    private fun loadProfile() {
        viewModelScope.launch {
            runCatching { profileRepository.getMyProfile() }
                .onSuccess { profile ->
                    loadedUserId = profile.id
                    _state.value = SessionState.LoggedIn(profile, profileRepository.avatarUrl(profile.avatarPath))
                }
                .onFailure { _state.value = SessionState.Error(it.toFriendlyMessage()) }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            runCatching { authRepository.signOut() }
            loadedUserId = null
            _state.value = SessionState.LoggedOut
        }
    }
}
