package id.ac.ub.sikap.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val id: String,
    @SerialName("full_name") val fullName: String,
    val role: String = "employee",
    @SerialName("avatar_path") val avatarPath: String? = null,
    val phone: String? = null,
) {
    val isManager: Boolean get() = role == "manager"
}

/** Potongan profil yang di-embed lewat relasi (join) PostgREST. */
@Serializable
data class ProfileName(@SerialName("full_name") val fullName: String)

// ---------- Absensi ----------
@Serializable
data class AttendanceRecord(
    val id: Long,
    @SerialName("user_id") val userId: String,
    val status: String,
    @SerialName("recorded_at") val recordedAt: String,
    @SerialName("photo_path") val photoPath: String? = null,
    val note: String? = null,
    val employee: ProfileName? = null,
)

@Serializable
data class NewAttendance(
    val status: String,
    @SerialName("photo_path") val photoPath: String?,
    val note: String?,
)

// ---------- Jadwal ----------
@Serializable
data class WorkSchedule(
    val id: Long,
    @SerialName("employee_id") val employeeId: String,
    @SerialName("work_date") val workDate: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    val note: String? = null,
    val employee: ProfileName? = null,
)

@Serializable
data class NewWorkSchedule(
    @SerialName("employee_id") val employeeId: String,
    @SerialName("work_date") val workDate: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    val note: String?,
)

// ---------- Izin ----------
@Serializable
data class LeaveRequest(
    val id: Long,
    @SerialName("user_id") val userId: String,
    @SerialName("leave_date") val leaveDate: String,
    @SerialName("leave_type") val leaveType: String,
    val reason: String,
    val status: String,
    @SerialName("created_at") val createdAt: String,
    val employee: ProfileName? = null,
)

@Serializable
data class NewLeaveRequest(
    @SerialName("leave_date") val leaveDate: String,
    @SerialName("leave_type") val leaveType: String,
    val reason: String,
)

// ---------- Lembur ----------
@Serializable
data class OvertimeRequest(
    val id: Long,
    @SerialName("user_id") val userId: String,
    @SerialName("overtime_date") val overtimeDate: String,
    val hours: Double,
    val reason: String,
    val status: String,
    @SerialName("created_at") val createdAt: String,
    val employee: ProfileName? = null,
)

@Serializable
data class NewOvertimeRequest(
    @SerialName("overtime_date") val overtimeDate: String,
    val hours: Double,
    val reason: String,
)

/** Status pengajuan (izin & lembur). */
object RequestStatus {
    const val PENDING = "pending"
    const val APPROVED = "approved"
    const val REJECTED = "rejected"
}
