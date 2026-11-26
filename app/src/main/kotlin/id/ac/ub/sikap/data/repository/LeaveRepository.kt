package id.ac.ub.sikap.data.repository

import id.ac.ub.sikap.data.SupabaseProvider
import id.ac.ub.sikap.data.model.LeaveRequest
import id.ac.ub.sikap.data.model.NewLeaveRequest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order

/** Fitur Anggota 3 - tabel `leave_requests`. */
class LeaveRepository {
    private val table get() = SupabaseProvider.client.from("leave_requests")

    suspend fun list(): List<LeaveRequest> =
        table.select(Columns.raw("*, employee:profiles!user_id(full_name)")) {
            order("created_at", Order.DESCENDING)
        }.decodeList()

    suspend fun create(request: NewLeaveRequest) {
        table.insert(request)
    }

    /** Manager menyetujui / menolak. */
    suspend fun updateStatus(id: Long, status: String) {
        table.update({
            set("status", status)
            set("reviewed_by", requireUserId())
        }) {
            filter { eq("id", id) }
        }
    }

    /** Karyawan membatalkan pengajuan yang masih pending. */
    suspend fun delete(id: Long) {
        table.delete { filter { eq("id", id) } }
    }
}
