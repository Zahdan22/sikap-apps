package id.ac.ub.sikap.data.repository

import id.ac.ub.sikap.data.SupabaseProvider
import id.ac.ub.sikap.data.model.Profile
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType

/** Tabel `profiles` + bucket Storage `avatars`. */
class ProfileRepository {
    private val client get() = SupabaseProvider.client

    suspend fun getMyProfile(): Profile =
        client.from("profiles").select {
            filter { eq("id", requireUserId()) }
        }.decodeSingle()

    /** Untuk manager: daftar semua karyawan (RLS hanya mengizinkan manager). */
    suspend fun listEmployees(): List<Profile> =
        client.from("profiles").select {
            order("full_name", Order.ASCENDING)
        }.decodeList()

    suspend fun updateProfile(fullName: String, phone: String?) {
        client.from("profiles").update({
            set("full_name", fullName)
            set("phone", phone)
        }) {
            filter { eq("id", requireUserId()) }
        }
    }

    /** Upload foto profil ke Cloud Storage lalu simpan path-nya di tabel profiles. */
    suspend fun uploadAvatar(jpeg: ByteArray): String {
        val uid = requireUserId()
        val path = "$uid/avatar-${System.currentTimeMillis()}.jpg"
        val bucket = client.storage.from(SupabaseProvider.AVATAR_BUCKET)
        bucket.upload(path, jpeg) {
            upsert = true
            contentType = ContentType.Image.JPEG
        }
        val old = getMyProfile().avatarPath
        client.from("profiles").update({ set("avatar_path", path) }) {
            filter { eq("id", uid) }
        }
        if (old != null && old != path) runCatching { bucket.delete(listOf(old)) }
        return path
    }

    fun avatarUrl(path: String?): String? =
        path?.let { client.storage.from(SupabaseProvider.AVATAR_BUCKET).publicUrl(it) }
}
