package id.ac.ub.sikap.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import id.ac.ub.sikap.data.model.Profile
import id.ac.ub.sikap.ui.components.AvatarImage
import id.ac.ub.sikap.ui.components.ConfirmDialog
import id.ac.ub.sikap.ui.components.MessageEffect
import id.ac.ub.sikap.ui.components.Pill
import id.ac.ub.sikap.ui.components.SikapCard
import id.ac.ub.sikap.ui.theme.Brand
import id.ac.ub.sikap.ui.theme.Muted

@Composable
fun ProfileScreen(
    profile: Profile,
    avatarUrl: String?,
    onProfileChanged: () -> Unit,
    onLogout: () -> Unit,
    viewModel: ProfileViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var name by rememberSaveable(profile.fullName) { mutableStateOf(profile.fullName) }
    var phone by rememberSaveable(profile.phone) { mutableStateOf(profile.phone.orEmpty()) }
    var confirmLogout by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.uploadAvatar(uri)
    }
    LaunchedEffect(state.changeVersion) { if (state.changeVersion > 0) onProfileChanged() }
    MessageEffect(state.message, snackbar, viewModel::messageShown)

    Scaffold(
        topBar = { TopAppBar(title = { Text("Profil", fontWeight = FontWeight.Bold) }) },
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                AvatarImage(
                    url = avatarUrl,
                    name = profile.fullName,
                    size = 112.dp,
                    modifier = Modifier.border(3.dp, Brand, CircleShape),
                )
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(Brand)
                        .clickable(enabled = !state.isUploading) {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.isUploading) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.CameraAlt, "Ganti foto profil", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(profile.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                state.email?.let { Text(it, color = Muted) }
                Pill(if (profile.isManager) "Manager" else "Karyawan", Brand)
            }

            SikapCard {
                Text("Edit profil", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Nama lengkap") },
                    leadingIcon = { Icon(Icons.Outlined.Person, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(16) },
                    label = { Text("Nomor HP (opsional)") },
                    leadingIcon = { Icon(Icons.Outlined.Phone, null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { viewModel.save(name, phone) },
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth().height(50.dp).padding(top = 4.dp),
                ) { Text(if (state.isSaving) "Menyimpan…" else "Simpan perubahan", fontWeight = FontWeight.SemiBold) }
            }

            OutlinedButton(onClick = { confirmLogout = true }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Icon(Icons.AutoMirrored.Outlined.Logout, null)
                Text("  Keluar", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (confirmLogout) {
        ConfirmDialog("Keluar dari SIKAP?", "Kamu perlu login lagi untuk memakai aplikasi.", "Keluar", onLogout) { confirmLogout = false }
    }
}
