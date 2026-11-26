package id.ac.ub.sikap.data.repository

import id.ac.ub.sikap.data.SupabaseProvider
import id.ac.ub.sikap.data.model.NewOvertimeRequest
import id.ac.ub.sikap.data.model.OvertimeRequest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order

/** Fitur Anggota 4 - tabel `overtime_requests`. */
class OvertimeRepository {
    private val table get() = SupabaseProvider.client.from("overtime_requests")

    suspend fun list(): List<OvertimeRequest> =
        table.select(Columns.raw("*, employee:profiles!user_id(full_name)")) {
            order("created_at", Order.DESCENDING)
        }.decodeList()

    suspend fun create(request: NewOvertimeRequest) {
        table.insert(request)
    }

    suspend fun updateStatus(id: Long, status: String) {
        table.update({
            set("status", status)
            set("reviewed_by", requireUserId())
        }) {
            filter { eq("id", id) }
        }
    }

    suspend fun delete(id: Long) {
        table.delete { filter { eq("id", id) } }
    }
}
