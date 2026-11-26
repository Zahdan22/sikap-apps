package id.ac.ub.sikap.ui.overtime

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.ac.ub.sikap.data.model.OvertimeRequest
import id.ac.ub.sikap.data.model.Profile
import id.ac.ub.sikap.data.model.RequestStatus
import id.ac.ub.sikap.ui.components.CancelAction
import id.ac.ub.sikap.ui.components.DateField
import id.ac.ub.sikap.ui.components.EmptyState
import id.ac.ub.sikap.ui.components.InfoRow
import id.ac.ub.sikap.ui.components.LoadingBox
import id.ac.ub.sikap.ui.components.MessageEffect
import id.ac.ub.sikap.ui.components.ReviewActions
import id.ac.ub.sikap.ui.components.ScreenPadding
import id.ac.ub.sikap.ui.components.SikapCard
import id.ac.ub.sikap.ui.components.StatusChip
import id.ac.ub.sikap.ui.components.StatusFilterRow
import id.ac.ub.sikap.ui.theme.Brand
import id.ac.ub.sikap.ui.theme.Muted
import id.ac.ub.sikap.util.Formatters
import java.time.LocalDate

@Composable
fun OvertimeScreen(profile: Profile, viewModel: OvertimeViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showForm by remember { mutableStateOf(false) }

    LaunchedEffect(state.saved) { if (state.saved) { showForm = false; viewModel.savedHandled() } }
    MessageEffect(state.message, snackbar, viewModel::messageShown)

    Scaffold(
        topBar = { TopAppBar(title = { Text(if (profile.isManager) "Persetujuan Lembur" else "Pengajuan Lembur", fontWeight = FontWeight.Bold) }) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showForm = true },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text("Ajukan lembur") },
                containerColor = Brand,
                contentColor = Color.White,
            )
        },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.requests.isNotEmpty(),
            onRefresh = viewModel::load,
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { SummaryCard(state, profile.isManager) }
                item { StatusFilterRow(state.statusFilter, viewModel::setFilter) }
                when {
                    state.isLoading && state.requests.isEmpty() -> item { LoadingBox() }
                    state.visibleRequests.isEmpty() -> item {
                        EmptyState(Icons.Outlined.MoreTime, "Belum ada pengajuan lembur", "Ajukan lembur setelah bekerja melebihi jam shift.")
                    }
                    else -> items(state.visibleRequests, key = { it.id }) { request ->
                        OvertimeItem(
                            request = request,
                            isManager = profile.isManager,
                            isMine = request.userId == profile.id,
                            onReview = { approve -> viewModel.review(request.id, approve) },
                            onCancel = { viewModel.cancel(request.id) },
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        OvertimeFormSheet(isSaving = state.isSaving, onDismiss = { showForm = false }, onSubmit = viewModel::submit)
    }
}

@Composable
private fun SummaryCard(state: OvertimeUiState, isManager: Boolean) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brand).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (isManager) "Total lembur disetujui bulan ini" else "Lembur disetujui bulan ini",
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(formatHours(state.approvedHoursThisMonth), color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("Menunggu", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
            Text("${state.pendingCount}", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }
}

private fun formatHours(hours: Double): String =
    (if (hours % 1.0 == 0.0) hours.toInt().toString() else "%.1f".format(hours).replace('.', ',')) + " jam"

@Composable
private fun OvertimeItem(request: OvertimeRequest, isManager: Boolean, isMine: Boolean, onReview: (Boolean) -> Unit, onCancel: () -> Unit) {
    val pending = request.status == RequestStatus.PENDING
    SikapCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Formatters.date(request.overtimeDate), style = MaterialTheme.typography.labelLarge, color = Muted)
                Text(formatHours(request.hours), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            StatusChip(request.status)
        }
        if (isManager) InfoRow(Icons.Outlined.Person, request.employee?.fullName ?: "-")
        Text(request.reason, style = MaterialTheme.typography.bodyLarge)
        if (pending && isManager && !isMine) ReviewActions(onApprove = { onReview(true) }, onReject = { onReview(false) })
        if (pending && isMine) CancelAction(onCancel)
    }
}

@Composable
private fun OvertimeFormSheet(isSaving: Boolean, onDismiss: () -> Unit, onSubmit: (LocalDate?, String, String) -> Unit) {
    var date by remember { mutableStateOf<LocalDate?>(LocalDate.now()) }
    var hours by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)
                .navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Ajukan lembur", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            DateField("Tanggal lembur", date, { date = it }, Modifier.fillMaxWidth())
            OutlinedTextField(
                value = hours,
                onValueChange = { v -> hours = v.filter { it.isDigit() || it == '.' || it == ',' }.take(5) },
                label = { Text("Jumlah jam (mis. 2 atau 1,5)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it.take(300) },
                label = { Text("Pekerjaan yang dilakukan") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onSubmit(date, hours, reason) },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text(if (isSaving) "Mengirim…" else "Kirim pengajuan", fontWeight = FontWeight.SemiBold) }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFFF5EEE0)
@Composable
private fun OvertimeItemPreview() = id.ac.ub.sikap.ui.theme.SikapTheme {
    OvertimeItem(
        request = OvertimeRequest(
            id = 1, userId = "u1", overtimeDate = "2026-11-26", hours = 2.5, reason = "Stok opname akhir bulan",
            status = RequestStatus.PENDING, createdAt = "2026-11-26T19:21:00+07:00",
            employee = id.ac.ub.sikap.data.model.ProfileName("Budi Santoso"),
        ),
        isManager = true, isMine = false, onReview = {}, onCancel = {},
    )
}
