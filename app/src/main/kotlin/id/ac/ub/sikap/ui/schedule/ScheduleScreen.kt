package id.ac.ub.sikap.ui.schedule

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.ac.ub.sikap.data.model.Profile
import id.ac.ub.sikap.data.model.WorkSchedule
import id.ac.ub.sikap.ui.components.ConfirmDialog
import id.ac.ub.sikap.ui.components.DateField
import id.ac.ub.sikap.ui.components.EmptyState
import id.ac.ub.sikap.ui.components.InfoRow
import id.ac.ub.sikap.ui.components.LoadingBox
import id.ac.ub.sikap.ui.components.MessageEffect
import id.ac.ub.sikap.ui.components.ScreenPadding
import id.ac.ub.sikap.ui.components.SikapCard
import id.ac.ub.sikap.ui.components.TimeField
import id.ac.ub.sikap.ui.theme.Brand
import id.ac.ub.sikap.ui.theme.Muted
import id.ac.ub.sikap.util.Formatters
import java.time.LocalDate
import java.time.LocalTime

/** Data form tambah/edit: null = tambah baru. */
private data class ScheduleForm(val editing: WorkSchedule?)

@Composable
fun ScheduleScreen(profile: Profile, viewModel: ScheduleViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var form by remember { mutableStateOf<ScheduleForm?>(null) }
    var toDelete by remember { mutableStateOf<WorkSchedule?>(null) }

    LaunchedEffect(profile.isManager) { viewModel.start(profile.isManager) }
    LaunchedEffect(state.saved) { if (state.saved) { form = null; viewModel.savedHandled() } }
    MessageEffect(state.message, snackbar, viewModel::messageShown)

    Scaffold(
        topBar = { TopAppBar(title = { Text(if (profile.isManager) "Kelola Jadwal" else "Jadwal Saya", fontWeight = FontWeight.Bold) }) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (profile.isManager) {
                ExtendedFloatingActionButton(
                    onClick = { form = ScheduleForm(null) },
                    icon = { Icon(Icons.Outlined.Add, null) },
                    text = { Text("Jadwal") },
                    containerColor = Brand,
                    contentColor = Color.White,
                )
            }
        },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.schedules.isNotEmpty(),
            onRefresh = viewModel::load,
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(state.showUpcomingOnly, { viewModel.setUpcomingOnly(true) }, label = { Text("Mendatang") })
                        FilterChip(!state.showUpcomingOnly, { viewModel.setUpcomingOnly(false) }, label = { Text("Semua") })
                    }
                }
                if (state.showUpcomingOnly && state.visibleSchedules.isNotEmpty()) {
                    item { WeekStrip(state.visibleSchedules) }
                }
                when {
                    state.isLoading && state.schedules.isEmpty() -> item { LoadingBox() }
                    state.visibleSchedules.isEmpty() -> item {
                        EmptyState(
                            Icons.Outlined.EventBusy,
                            "Belum ada jadwal",
                            if (profile.isManager) "Tekan tombol + Jadwal untuk membuat jadwal karyawan." else "Jadwal kerjamu dari manager akan tampil di sini.",
                        )
                    }
                    else -> items(state.visibleSchedules, key = { it.id }) { schedule ->
                        ScheduleItem(
                            schedule = schedule,
                            isManager = profile.isManager,
                            onEdit = { form = ScheduleForm(schedule) },
                            onDelete = { toDelete = schedule },
                        )
                    }
                }
            }
        }
    }

    form?.let {
        ScheduleFormSheet(
            editing = it.editing,
            employees = state.employees,
            isSaving = state.isSaving,
            onDismiss = { form = null },
            onSave = { employeeId, date, start, end, note -> viewModel.save(it.editing?.id, employeeId, date, start, end, note) },
        )
    }
    toDelete?.let { s ->
        ConfirmDialog(
            title = "Hapus jadwal?",
            text = "Jadwal ${s.employee?.fullName.orEmpty()} pada ${Formatters.date(s.workDate)} akan dihapus.",
            confirmLabel = "Hapus",
            onConfirm = { viewModel.delete(s.id) },
            onDismiss = { toDelete = null },
        )
    }
}

/** Ringkasan 7 hari ke depan dalam LazyRow: jumlah shift per hari. */
@Composable
private fun WeekStrip(schedules: List<WorkSchedule>) {
    val days = remember { (0L..6L).map { LocalDate.now().plusDays(it) } }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
        items(days) { day ->
            val count = schedules.count { it.workDate == day.toString() }
            val active = count > 0
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (active) Brand else MaterialTheme.colorScheme.surface,
                contentColor = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(64.dp),
            ) {
                Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(day.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.forLanguageTag("id-ID")), style = MaterialTheme.typography.labelMedium)
                    Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(if (active) "$count shift" else "libur", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun ScheduleItem(schedule: WorkSchedule, isManager: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    val isToday = schedule.workDate == LocalDate.now().toString()
    SikapCard(Modifier.clickable(enabled = isManager, onClick = onEdit)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    (if (isToday) "Hari ini • " else "") + Formatters.date(schedule.workDate),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isToday) Brand else Muted,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "${Formatters.time(schedule.startTime)} – ${Formatters.time(schedule.endTime)}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (isManager) InfoRow(Icons.Outlined.Person, schedule.employee?.fullName ?: "-")
                schedule.note?.let { InfoRow(Icons.AutoMirrored.Outlined.Notes, it) }
            }
            if (isManager) {
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, "Hapus jadwal", tint = Muted) }
            }
        }
    }
}

@Composable
private fun ScheduleFormSheet(
    editing: WorkSchedule?,
    employees: List<Profile>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String?, LocalDate?, LocalTime?, LocalTime?, String) -> Unit,
) {
    var employeeId by remember { mutableStateOf(editing?.employeeId) }
    var date by remember { mutableStateOf(editing?.workDate?.let(LocalDate::parse) ?: LocalDate.now().plusDays(1)) }
    var start by remember { mutableStateOf(editing?.startTime?.let(LocalTime::parse) ?: LocalTime.of(8, 0)) }
    var end by remember { mutableStateOf(editing?.endTime?.let(LocalTime::parse) ?: LocalTime.of(16, 0)) }
    var note by remember { mutableStateOf(editing?.note.orEmpty()) }
    var expanded by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)
                .navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (editing == null) "Tambah jadwal" else "Ubah jadwal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(
                    value = employees.firstOrNull { it.id == employeeId }?.fullName.orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Karyawan") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    employees.forEach { emp ->
                        DropdownMenuItem(
                            text = { Text(emp.fullName + if (emp.isManager) " (manager)" else "") },
                            onClick = { employeeId = emp.id; expanded = false },
                        )
                    }
                }
            }
            DateField("Tanggal", date, { date = it }, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TimeField("Mulai", start, { start = it }, Modifier.weight(1f))
                TimeField("Selesai", end, { end = it }, Modifier.weight(1f))
            }
            OutlinedTextField(note, { note = it.take(120) }, label = { Text("Catatan / posisi (opsional)") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { onSave(employeeId, date, start, end, note) },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text(if (isSaving) "Menyimpan…" else "Simpan jadwal", fontWeight = FontWeight.SemiBold) }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFFF5EEE0)
@Composable
private fun ScheduleItemPreview() = id.ac.ub.sikap.ui.theme.SikapTheme {
    ScheduleItem(
        schedule = WorkSchedule(
            id = 1, employeeId = "u1", workDate = "2026-11-27", startTime = "08:00:00", endTime = "16:00:00",
            note = "Kasir pagi", employee = id.ac.ub.sikap.data.model.ProfileName("Budi Santoso"),
        ),
        isManager = true, onEdit = {}, onDelete = {},
    )
}
