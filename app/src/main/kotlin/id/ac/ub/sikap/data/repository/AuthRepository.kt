package id.ac.ub.sikap.data.repository

import id.ac.ub.sikap.data.SupabaseProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Login, register, dan logout memakai Supabase Auth (email + password). */
class AuthRepository {
    private val auth get() = SupabaseProvider.client.auth

    val sessionStatus: StateFlow<SessionStatus> get() = auth.sessionStatus

    fun currentUserId(): String? = auth.currentUserOrNull()?.id

    fun currentEmail(): String? = auth.currentUserOrNull()?.email

    suspend fun signIn(email: String, password: String) {
        auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    /** @return true jika langsung login, false jika Supabase meminta konfirmasi email. */
    suspend fun signUp(fullName: String, email: String, password: String): Boolean {
        auth.signUpWith(Email) {
            this.email = email
            this.password = password
            data = buildJsonObject { put("full_name", fullName) }
        }
        return auth.currentSessionOrNull() != null
    }

    suspend fun signOut() = auth.signOut()
}

/** Ambil id user yang sedang login atau lempar error yang ramah. */
internal fun requireUserId(): String =
    AuthRepository().currentUserId() ?: error("Sesi berakhir, silakan login ulang")
