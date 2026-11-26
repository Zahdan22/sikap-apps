package id.ac.ub.sikap.util

import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val indo = Locale.forLanguageTag("id-ID")
    private val dateFmt = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", indo)
    private val shortDateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", indo)
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", indo)

    /** "2026-11-26" -> "Kamis, 26 Nov 2026" */
    fun date(iso: String): String = runCatching { LocalDate.parse(iso).format(dateFmt) }.getOrDefault(iso)

    fun shortDate(date: LocalDate): String = date.format(shortDateFmt)

    /** "08:00:00" -> "08:00" */
    fun time(iso: String): String = runCatching { LocalTime.parse(iso).format(timeFmt) }.getOrDefault(iso)

    fun time(time: LocalTime): String = time.format(timeFmt)

    /** timestamptz -> "Kamis, 26 Nov 2026 • 08:01" (zona waktu perangkat) */
    fun dateTime(iso: String): String = runCatching {
        val local = OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault())
        "${local.format(dateFmt)} • ${local.format(timeFmt)}"
    }.getOrDefault(iso)

    fun isToday(isoTimestamp: String): Boolean = runCatching {
        OffsetDateTime.parse(isoTimestamp).atZoneSameInstant(ZoneId.systemDefault()).toLocalDate() == LocalDate.now()
    }.getOrDefault(false)
}

/** Ubah exception Supabase menjadi pesan Bahasa Indonesia yang mudah dipahami. */
fun Throwable.toFriendlyMessage(): String {
    val raw = (this as? AuthRestException)?.errorDescription ?: message.orEmpty()
    return when {
        this is HttpRequestException -> "Tidak ada koneksi internet. Coba lagi."
        raw.contains("Invalid login credentials", true) -> "Email atau password salah."
        raw.contains("Email not confirmed", true) -> "Email belum dikonfirmasi. Cek kotak masuk email kamu."
        raw.contains("already registered", true) || raw.contains("already exists", true) -> "Email sudah terdaftar. Silakan login."
        raw.contains("Password should be", true) -> "Password minimal 6 karakter."
        raw.contains("row-level security", true) -> "Kamu tidak punya izin untuk aksi ini."
        this is RestException -> raw.lineSequence().firstOrNull()?.ifBlank { null } ?: "Terjadi kesalahan pada server."
        raw.isNotBlank() -> raw
        else -> "Terjadi kesalahan. Coba lagi."
    }
}
