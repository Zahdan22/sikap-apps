package id.ac.ub.sikap.ui.attendance

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import id.ac.ub.sikap.data.model.AttendanceRecord
import id.ac.ub.sikap.data.model.Profile
import id.ac.ub.sikap.ui.components.ConfirmDialog
import id.ac.ub.sikap.ui.components.EmptyState
import id.ac.ub.sikap.ui.components.InfoRow
import id.ac.ub.sikap.ui.components.LoadingBox
import id.ac.ub.sikap.ui.components.MessageEffect
import id.ac.ub.sikap.ui.components.Pill
import id.ac.ub.sikap.ui.components.ScreenPadding
import id.ac.ub.sikap.ui.components.SikapCard
import id.ac.ub.sikap.ui.theme.Brand
import id.ac.ub.sikap.ui.theme.CreamDim
import id.ac.ub.sikap.ui.theme.Muted
import id.ac.ub.sikap.ui.theme.Success
import id.ac.ub.sikap.util.Formatters
import id.ac.ub.sikap.util.ImageUtils
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun AttendanceScreen(profile: Profile, viewModel: AttendanceViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var previewUrl by remember { mutableStateOf<String?>(null) }
    var toDelete by remember { mutableStateOf<AttendanceRecord?>(null) }
    MessageEffect(state.message, snackbar, viewModel::messageShown)

    Scaffold(
        topBar = { TopAppBar(title = { Text(if (profile.isManager) "Absensi Karyawan" else "Absensi", fontWeight = FontWeight.Bold) }) },
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.records.isNotEmpty(),
            onRefresh = viewModel::load,
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { TodayCard(state) }
                item { CheckInForm(state, viewModel::selectPhoto, viewModel::submit) }
                item {
                    Text(
                        if (profile.isManager) "Riwayat absensi semua karyawan" else "Riwayat absensi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                when {
                    state.isLoading && state.records.isEmpty() -> item { LoadingBox() }
                    state.records.isEmpty() -> item {
                        EmptyState(Icons.AutoMirrored.Outlined.FactCheck, "Belum ada absensi", "Absen masuk pertamamu akan muncul di sini.")
                    }
                    else -> items(state.records, key = { it.id }) { record ->
                        AttendanceItem(
                            record = record,
                            photoUrl = record.photoPath?.let { state.photoUrls[it] },
                            showName = profile.isManager,
                            canDelete = record.userId == profile.id,
                            onPhotoClick = { previewUrl = it },
                            onDelete = { toDelete = record },
                        )
                    }
                }
            }
        }
    }

    previewUrl?.let { url ->
        Dialog(onDismissRequest = { previewUrl = null }) {
            AsyncImage(
                model = url,
                contentDescription = "Foto absensi",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { previewUrl = null },
            )
        }
    }
    toDelete?.let { record ->
        ConfirmDialog(
            title = "Hapus absensi?",
            text = "Data absensi ${Formatters.dateTime(record.recordedAt)} beserta fotonya akan dihapus.",
            confirmLabel = "Hapus",
            onConfirm = { viewModel.delete(record) },
            onDismiss = { toDelete = null },
        )
    }
}

@Composable
private fun TodayCard(state: AttendanceUiState) {
    val now by produceState(LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(1_000)
        }
    }
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brand).padding(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(Formatters.date(LocalDate.now().toString()), color = Color.White.copy(alpha = 0.85f))
            Text(Formatters.time(now), color = Color.White, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 8.dp)) {
                TodayStat("Masuk", state.todayCheckIn?.let { Formatters.dateTime(it.recordedAt).substringAfter("• ") } ?: "--:--")
                TodayStat("Pulang", state.todayCheckOut?.let { Formatters.dateTime(it.recordedAt).substringAfter("• ") } ?: "--:--")
            }
        }
    }
}

@Composable
private fun TodayStat(label: String, value: String) {
    Column(
        Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.16f)).padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(label, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
        Text(value, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CheckInForm(state: AttendanceUiState, onPhoto: (Uri?) -> Unit, onSubmit: (String, String) -> Unit) {
    val context = LocalContext.current
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var status by rememberSaveable(state.suggestedStatus) { mutableStateOf(state.suggestedStatus) }
    var note by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(state.selectedPhoto) { if (state.selectedPhoto == null) note = "" }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) onPhoto(pendingCameraUri)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPhoto(uri)
    }

    SikapCard {
        Text("Catat kehadiran", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(AttendanceUiState.STATUS_IN to "Masuk", AttendanceUiState.STATUS_OUT to "Pulang").forEachIndexed { i, (value, label) ->
                SegmentedButton(
                    selected = status == value,
                    onClick = { status = value },
                    shape = SegmentedButtonDefaults.itemShape(i, 2),
                    icon = { Icon(if (i == 0) Icons.AutoMirrored.Outlined.Login else Icons.AutoMirrored.Outlined.Logout, null, Modifier.size(18.dp)) },
                ) { Text(label) }
            }
        }
        Box(
            Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(16.dp)).background(CreamDim.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center,
        ) {
            if (state.selectedPhoto != null) {
                AsyncImage(
                    model = state.selectedPhoto,
                    contentDescription = "Foto selfie terpilih",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.CameraAlt, null, tint = Muted, modifier = Modifier.size(40.dp))
                    Text("Belum ada foto", color = Muted)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val uri = ImageUtils.newCameraUri(context)
                    pendingCameraUri = uri
                    camera.launch(uri)
                },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Outlined.CameraAlt, null, Modifier.size(18.dp))
                Text("  Kamera")
            }
            OutlinedButton(
                onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Outlined.Image, null, Modifier.size(18.dp))
                Text("  Galeri")
            }
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it.take(200) },
            label = { Text("Catatan (opsional)") },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onSubmit(status, note) },
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
            if (state.isSaving) {
                CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                Text("  Mengunggah foto…")
            } else {
                Text(if (status == AttendanceUiState.STATUS_IN) "Absen Masuk" else "Absen Pulang", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun AttendanceItem(
    record: AttendanceRecord,
    photoUrl: String?,
    showName: Boolean,
    canDelete: Boolean,
    onPhotoClick: (String) -> Unit,
    onDelete: () -> Unit,
) {
    SikapCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(CreamDim)
                    .clickable(enabled = photoUrl != null) { photoUrl?.let(onPhotoClick) },
                contentAlignment = Alignment.Center,
            ) {
                if (photoUrl != null) {
                    AsyncImage(photoUrl, "Foto absensi", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Outlined.Image, null, tint = Muted)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val isIn = record.status == AttendanceUiState.STATUS_IN
                Pill(if (isIn) "Masuk" else "Pulang", if (isIn) Success else Brand)
                if (showName) InfoRow(Icons.Outlined.Person, record.employee?.fullName ?: "-")
                InfoRow(Icons.Outlined.AccessTime, Formatters.dateTime(record.recordedAt))
                record.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
            if (canDelete) {
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, "Hapus", tint = Muted) }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFFF5EEE0)
@Composable
private fun AttendanceItemPreview() = id.ac.ub.sikap.ui.theme.SikapTheme {
    AttendanceItem(
        record = AttendanceRecord(
            id = 1, userId = "u1", status = AttendanceUiState.STATUS_IN,
            recordedAt = "2026-11-26T08:01:00+07:00", note = "Shift pagi",
            employee = id.ac.ub.sikap.data.model.ProfileName("Budi Santoso"),
        ),
        photoUrl = null, showName = true, canDelete = true, onPhotoClick = {}, onDelete = {},
    )
}
