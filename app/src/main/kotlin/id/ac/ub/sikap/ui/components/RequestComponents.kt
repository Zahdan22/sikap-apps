package id.ac.ub.sikap.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.ac.ub.sikap.data.model.RequestStatus
import id.ac.ub.sikap.ui.theme.Muted
import id.ac.ub.sikap.ui.theme.Success

/** Filter status pengajuan; null = semua. */
val StatusFilters = listOf(null to "Semua", RequestStatus.PENDING to "Menunggu", RequestStatus.APPROVED to "Disetujui", RequestStatus.REJECTED to "Ditolak")

@Composable
fun StatusFilterRow(selected: String?, onSelect: (String?) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(StatusFilters) { (value, label) ->
            FilterChip(selected == value, { onSelect(value) }, label = { Text(label) })
        }
    }
}

/** Tombol Setujui / Tolak untuk manager. */
@Composable
fun ReviewActions(onApprove: () -> Unit, onReject: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onReject, modifier = Modifier.weight(1f)) {
            Icon(Icons.Outlined.Close, null)
            Text(" Tolak")
        }
        Button(
            onClick = onApprove,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = Success),
        ) {
            Icon(Icons.Outlined.Check, null)
            Text(" Setujui")
        }
    }
}

@Composable
fun CancelAction(onCancel: () -> Unit) {
    TextButton(onClick = onCancel) { Text("Batalkan pengajuan", color = Muted) }
}
