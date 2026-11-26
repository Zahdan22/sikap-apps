package id.ac.ub.sikap.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.ac.ub.sikap.data.SupabaseProvider
import id.ac.ub.sikap.ui.attendance.AttendanceScreen
import id.ac.ub.sikap.ui.auth.LoginScreen
import id.ac.ub.sikap.ui.auth.RegisterScreen
import id.ac.ub.sikap.ui.auth.SessionState
import id.ac.ub.sikap.ui.auth.SessionViewModel
import id.ac.ub.sikap.ui.leave.LeaveScreen
import id.ac.ub.sikap.ui.overtime.OvertimeScreen
import id.ac.ub.sikap.ui.profile.ProfileScreen
import id.ac.ub.sikap.ui.schedule.ScheduleScreen
import id.ac.ub.sikap.ui.theme.Brand
import id.ac.ub.sikap.ui.theme.Muted

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Attendance("absensi", "Absensi", Icons.AutoMirrored.Outlined.FactCheck),
    Schedule("jadwal", "Jadwal", Icons.Outlined.CalendarMonth),
    Leave("izin", "Izin", Icons.AutoMirrored.Outlined.EventNote),
    Overtime("lembur", "Lembur", Icons.Outlined.MoreTime),
    Profile("profil", "Profil", Icons.Outlined.AccountCircle),
}

/** Akar aplikasi: pilih layar berdasarkan status sesi. */
@Composable
fun SikapRoot() {
    if (!SupabaseProvider.isConfigured) return MissingConfigScreen()

    val session: SessionViewModel = viewModel()
    val state by session.state.collectAsStateWithLifecycle()
    when (val s = state) {
        SessionState.Loading -> CenterBox { CircularProgressIndicator(color = Brand) }
        SessionState.LoggedOut -> AuthNavHost()
        is SessionState.Error -> CenterBox {
            Icon(Icons.Outlined.CloudOff, null, tint = Muted, modifier = Modifier.size(48.dp))
            Text(s.message, textAlign = TextAlign.Center)
            Button(onClick = session::refreshProfile) { Text("Coba lagi") }
            OutlinedButton(onClick = session::signOut) { Text("Keluar") }
        }
        is SessionState.LoggedIn -> MainScreen(s, onProfileChanged = session::refreshProfile, onLogout = session::signOut)
    }
}

@Composable
private fun AuthNavHost() {
    val nav = rememberNavController()
    NavHost(nav, startDestination = "login") {
        composable("login") {
            LoginScreen(onGoToRegister = { nav.navigate("register") })
        }
        composable("register") {
            RegisterScreen(onGoToLogin = { nav.popBackStack("login", inclusive = false) })
        }
    }
}

@Composable
private fun MainScreen(session: SessionState.LoggedIn, onProfileChanged: () -> Unit, onLogout: () -> Unit) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val profile = session.profile

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, null) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Brand,
                            selectedTextColor = Brand,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Tab.Attendance.route, modifier = Modifier.padding(padding)) {
            composable(Tab.Attendance.route) { AttendanceScreen(profile) }
            composable(Tab.Schedule.route) { ScheduleScreen(profile) }
            composable(Tab.Leave.route) { LeaveScreen(profile) }
            composable(Tab.Overtime.route) { OvertimeScreen(profile) }
            composable(Tab.Profile.route) {
                ProfileScreen(profile, session.avatarUrl, onProfileChanged = onProfileChanged, onLogout = onLogout)
            }
        }
    }
}

@Composable
private fun MissingConfigScreen() = CenterBox {
    Icon(Icons.Outlined.SettingsSuggest, null, tint = Brand, modifier = Modifier.size(48.dp))
    Text("Supabase belum dikonfigurasi", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    Text(
        "Isi SUPABASE_URL dan SUPABASE_PUBLISHABLE_KEY di file local.properties, lalu build ulang aplikasi.",
        textAlign = TextAlign.Center,
        color = Muted,
    )
}

@Composable
private fun CenterBox(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}
