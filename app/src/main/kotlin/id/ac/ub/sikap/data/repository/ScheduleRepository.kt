package id.ac.ub.sikap.data.repository

import id.ac.ub.sikap.data.SupabaseProvider
import id.ac.ub.sikap.data.model.NewWorkSchedule
import id.ac.ub.sikap.data.model.WorkSchedule
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order

/** Fitur Anggota 2 - tabel `work_schedules`. Create/Update/Delete hanya untuk manager (RLS). */
class ScheduleRepository {
    private val table get() = SupabaseProvider.client.from("work_schedules")

    suspend fun list(): List<WorkSchedule> =
        table.select(Columns.raw("*, employee:profiles!employee_id(full_name)")) {
            order("work_date", Order.ASCENDING)
            order("start_time", Order.ASCENDING)
        }.decodeList()

    suspend fun create(schedule: NewWorkSchedule) {
        table.insert(schedule)
    }

    suspend fun update(id: Long, schedule: NewWorkSchedule) {
        table.update({
            set("employee_id", schedule.employeeId)
            set("work_date", schedule.workDate)
            set("start_time", schedule.startTime)
            set("end_time", schedule.endTime)
            set("note", schedule.note)
        }) {
            filter { eq("id", id) }
        }
    }

    suspend fun delete(id: Long) {
        table.delete { filter { eq("id", id) } }
    }
}
