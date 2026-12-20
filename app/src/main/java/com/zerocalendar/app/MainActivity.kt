package com.zerocalendar.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zerocalendar.app.data.model.EventEntity
import com.zerocalendar.app.ui.MainViewModel
import com.zerocalendar.app.ui.screens.AddEditEventSheet
import com.zerocalendar.app.ui.screens.AgendaScreen
import com.zerocalendar.app.ui.screens.AnalyticsScreen
import com.zerocalendar.app.ui.screens.CalendarScreen
import com.zerocalendar.app.ui.screens.FocusScreen
import com.zerocalendar.app.ui.screens.HomeScreen
import com.zerocalendar.app.ui.screens.SettingsScreen
import com.zerocalendar.app.ui.screens.TasksScreen
import com.zerocalendar.app.ui.theme.LocalGlassTokens
import com.zerocalendar.app.ui.theme.ZeroCalendarTheme

private enum class AppRoute {
    HOME, CALENDAR, TASKS, SETTINGS, AGENDA, FOCUS, ANALYTICS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val prefs by vm.prefs.collectAsState()
            ZeroCalendarTheme(themeMode = prefs.themeMode) {
                ZeroCalendarRoot(vm = vm)
            }
        }
    }
}

@Composable
private fun ZeroCalendarRoot(vm: MainViewModel) {
    val g = LocalGlassTokens.current
    val context = LocalContext.current
    val prefs by vm.prefs.collectAsState()
    val events by vm.events.collectAsState()
    val tasks by vm.tasks.collectAsState()
    val focusSessions by vm.focusSessions.collectAsState()
    val selectedDate by vm.selectedDate.collectAsState()
    val statusMessage by vm.statusMessage.collectAsState()

    var route by remember { mutableStateOf(AppRoute.HOME) }
    var showEventSheet by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<EventEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearStatusMessage()
        }
    }

    val showBottomBar = route in listOf(
        AppRoute.HOME, AppRoute.CALENDAR, AppRoute.TASKS, AppRoute.SETTINGS
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(g.canvasBackground)
            .statusBarsPadding()
    ) {
        when (route) {
            AppRoute.HOME -> HomeScreen(
                events = events,
                tasks = tasks,
                focusSessions = focusSessions,
                selectedDate = selectedDate,
                weekStartDay = prefs.weekStartDay,
                onSelectDate = { vm.selectDate(it) },
                onQuickAddEvent = { editingEvent = null; showEventSheet = true },
                onEditEvent = { editingEvent = it; showEventSheet = true },
                onOpenAgenda = { route = AppRoute.AGENDA },
                onOpenFocus = { route = AppRoute.FOCUS },
                onOpenAnalytics = { route = AppRoute.ANALYTICS },
                onOpenTasks = { route = AppRoute.TASKS },
                expandEvents = { s, e -> vm.expandEvents(s, e) }
            )
            AppRoute.CALENDAR -> CalendarScreen(
                events = events,
                selectedDate = selectedDate,
                weekStartDay = prefs.weekStartDay,
                onSelectDate = { vm.selectDate(it) },
                onEditEvent = { editingEvent = it; showEventSheet = true },
                expandEvents = { s, e -> vm.expandEvents(s, e) }
            )
            AppRoute.TASKS -> TasksScreen(
                tasks = tasks,
                onSaveTask = { vm.saveTask(it) },
                onToggleTask = { vm.toggleTask(it) },
                onDeleteTask = { vm.deleteTask(it) }
            )
            AppRoute.SETTINGS -> SettingsScreen(
                prefs = prefs,
                onSetThemeMode = { vm.setThemeMode(it) },
                onSetNotificationsEnabled = { vm.setNotificationsEnabled(it) },
                onSetWeekStartDay = { vm.setWeekStartDay(it) },
                onSetDefaultReminderMinutes = { vm.setDefaultReminderMinutes(it) },
                onExportBackupJson = { vm.exportBackupJson() },
                onRestoreBackupJson = { vm.restoreBackupJson(it) },
                onExportIcs = { vm.exportIcs() }
            )
            AppRoute.AGENDA -> AgendaScreen(
                events = events,
                expandEvents = { s, e -> vm.expandEvents(s, e) },
                onEditEvent = { editingEvent = it; showEventSheet = true },
                onBack = { route = AppRoute.HOME }
            )
            AppRoute.FOCUS -> FocusScreen(
                focusSessions = focusSessions,
                onSessionComplete = { lbl, mins, brk -> vm.logFocusSession(lbl, mins, brk) },
                onBack = { route = AppRoute.HOME }
            )
            AppRoute.ANALYTICS -> AnalyticsScreen(
                events = events,
                tasks = tasks,
                focusSessions = focusSessions,
                onBack = { route = AppRoute.HOME }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (showBottomBar) 96.dp else 16.dp)
        )

        if (showBottomBar) {
            GlassBottomBar(
                current = route,
                onSelect = { route = it },
                onAddClick = { editingEvent = null; showEventSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }

        if (showEventSheet) {
            AddEditEventSheet(
                initialEvent = editingEvent,
                defaultDate = selectedDate,
                defaultReminderMinutes = prefs.defaultReminderMinutes,
                onDismiss = { showEventSheet = false; editingEvent = null },
                onSave = { vm.saveEvent(it) },
                onDelete = { vm.deleteEvent(it) }
            )
        }
    }
}

@Composable
private fun GlassBottomBar(
    current: AppRoute,
    onSelect: (AppRoute) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalGlassTokens.current
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            color = g.surfaceGlassStrong,
            border = BorderStroke(1.dp, g.borderGlass),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem("Home", Icons.Rounded.Home, current == AppRoute.HOME) { onSelect(AppRoute.HOME) }
                BottomNavItem("Calendar", Icons.Rounded.CalendarMonth, current == AppRoute.CALENDAR) { onSelect(AppRoute.CALENDAR) }
                Box(modifier = Modifier.size(52.dp)) // Space for floating center Add button
                BottomNavItem("Tasks", Icons.Rounded.CheckCircleOutline, current == AppRoute.TASKS) { onSelect(AppRoute.TASKS) }
                BottomNavItem("Settings", Icons.Rounded.Settings, current == AppRoute.SETTINGS) { onSelect(AppRoute.SETTINGS) }
            }
        }

        FloatingActionButton(
            onClick = onAddClick,
            shape = CircleShape,
            containerColor = g.accent,
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
            modifier = Modifier
                .size(56.dp)
                .offset(y = (-14).dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add event", modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val g = LocalGlassTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) g.accent else g.textTertiary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) g.accent else g.textTertiary
        )
    }
}
