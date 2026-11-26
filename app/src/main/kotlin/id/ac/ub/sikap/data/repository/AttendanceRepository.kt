package id.ac.ub.sikap.data.repository

import id.ac.ub.sikap.data.SupabaseProvider
import id.ac.ub.sikap.data.model.AttendanceRecord
import id.ac.ub.sikap.data.model.NewAttendance
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlin.time.Duration.Companion.hours

/** Fitur Anggota 1 - tabel `attendance_records` + bucket privat `attendance-photos`. */
class AttendanceRepository {
    private val client get() = SupabaseProvider.client
    private val bucket get() = client.storage.from(SupabaseProvider.ATTENDANCE_BUCKET)

    /** RLS: karyawan hanya melihat miliknya, manager melihat semua. */
    suspend fun list(): List<AttendanceRecord> =
        client.from("attendance_records").select(Columns.raw("*, employee:profiles!user_id(full_name)")) {
            order("recorded_at", Order.DESCENDING)
            limit(100)
        }.decodeList()

    suspend fun create(status: String, photoJpeg: ByteArray?, note: String?) {
        val uid = requireUserId()
        val photoPath = photoJpeg?.let {
            val path = "$uid/${System.currentTimeMillis()}.jpg"
            bucket.upload(path, it) { contentType = ContentType.Image.JPEG }
            path
        }
        client.from("attendance_records").insert(NewAttendance(status, photoPath, note))
    }

    suspend fun delete(record: AttendanceRecord) {
        client.from("attendance_records").delete {
            filter { eq("id", record.id) }
        }
        record.photoPath?.let { runCatching { bucket.delete(listOf(it)) } }
    }

    /** Bucket privat -> tampilkan gambar memakai signed URL (berlaku 1 jam). */
    suspend fun signedUrls(paths: List<String>): Map<String, String> {
        if (paths.isEmpty()) return emptyMap()
        return bucket.createSignedUrls(1.hours, paths).associate { it.path to it.signedURL }
    }
}
