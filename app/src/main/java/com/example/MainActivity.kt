package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.alarm.NotificationHelper
import com.example.alarm.PermissionHelper
import com.example.alarm.ScheduleResult
import com.example.ui.DayTaskViewModel
import com.example.ui.navigation.DayTaskRoutes
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CompletedTasksScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PermissionsGuideScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TaskDetailsScreen
import com.example.ui.screens.TaskEditorScreen
import com.example.ui.screens.UpcomingTasksScreen
import com.example.ui.theme.DayTaskTheme
import kotlinx.coroutines.launch

private data class BottomNavItem(
    val route: String,
    val label: String,
    val iconSelected: ImageVector,
    val iconUnselected: ImageVector,
    val testTag: String
)

private val TopLevelDestinations = listOf(
    BottomNavItem(
        route = DayTaskRoutes.DASHBOARD,
        label = "Home",
        iconSelected = Icons.Rounded.Home,
        iconUnselected = Icons.Outlined.Home,
        testTag = "nav_dashboard"
    ),
    BottomNavItem(
        route = DayTaskRoutes.CALENDAR,
        label = "Calendar",
        iconSelected = Icons.Rounded.CalendarMonth,
        iconUnselected = Icons.Outlined.CalendarMonth,
        testTag = "nav_calendar"
    ),
    BottomNavItem(
        route = DayTaskRoutes.UPCOMING,
        label = "Upcoming",
        iconSelected = Icons.Rounded.Schedule,
        iconUnselected = Icons.Outlined.Schedule,
        testTag = "nav_upcoming"
    ),
    BottomNavItem(
        route = DayTaskRoutes.COMPLETED,
        label = "Done",
        iconSelected = Icons.Rounded.CheckCircle,
        iconUnselected = Icons.Outlined.CheckCircle,
        testTag = "nav_completed"
    ),
    BottomNavItem(
        route = DayTaskRoutes.SETTINGS,
        label = "Settings",
        iconSelected = Icons.Rounded.Settings,
        iconUnselected = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

class MainActivity : ComponentActivity() {
    private val pendingTaskIdState = mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        val appContainer = (application as DayTaskApplication).container

        setContent {
            val viewModel: DayTaskViewModel = viewModel(
                factory = DayTaskViewModel.factory(appContainer)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val pendingTaskId by pendingTaskIdState

            DayTaskTheme(darkModeOption = uiState.preferences.darkMode) {
                DayTaskAppShell(
                    viewModel = viewModel,
                    soundPreviewPlayer = appContainer.soundPreviewPlayer,
                    pendingOpenTaskId = pendingTaskId,
                    onConsumePendingTaskId = { pendingTaskIdState.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val taskId = intent?.getLongExtra(NotificationHelper.EXTRA_OPEN_TASK_ID, -1L) ?: -1L
        if (taskId > 0L) {
            pendingTaskIdState.value = taskId
            intent?.removeExtra(NotificationHelper.EXTRA_OPEN_TASK_ID)
        }
    }
}

@Composable
private fun DayTaskAppShell(
    viewModel: DayTaskViewModel,
    soundPreviewPlayer: com.example.alarm.SoundPreviewPlayer,
    pendingOpenTaskId: Long?,
    onConsumePendingTaskId: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelChrome = currentRoute in TopLevelDestinations.map { it.route }
    val showFab = currentRoute in setOf(
        DayTaskRoutes.DASHBOARD,
        DayTaskRoutes.CALENDAR,
        DayTaskRoutes.UPCOMING
    )

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar("Notifications denied. Open Permissions Guide to enable reminders.")
            }
        }
    }

    val isExpandedWidth = LocalConfiguration.current.screenWidthDp >= 720

    // Deep-link straight into Task Details when user taps a reminder notification
    LaunchedEffect(pendingOpenTaskId, currentRoute) {
        val targetId = pendingOpenTaskId
        if (targetId != null && targetId > 0L && currentRoute != null) {
            onConsumePendingTaskId()
            navController.navigate(DayTaskRoutes.taskDetails(targetId)) {
                launchSingleTop = true
            }
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(DayTaskRoutes.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun triggerTestReminder() {
        if (!NotificationHelper.canPostNotifications(context)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                PermissionHelper.openNotificationSettings(context)
            }
            scope.launch {
                snackbarHostState.showSnackbar("Please allow notifications first, then tap Test again.")
            }
            return
        }
        val result = viewModel.scheduleTestReminder(
            delaySeconds = 3,
            soundId = uiState.preferences.defaultSoundId
        )
        scope.launch {
            snackbarHostState.showSnackbar(
                if (result == ScheduleResult.EXACT_SCHEDULED) {
                    "Test reminder scheduled! Lock your screen or switch apps—rings in 3 seconds."
                } else {
                    "Test reminder scheduled (inexact fallback). Enable Exact Alarms for precise timing."
                }
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (showFab) {
                FloatingActionButton(
                    onClick = { navController.navigate(DayTaskRoutes.addTask()) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("main_fab_add_task")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_add_task)
                    )
                }
            }
        },
        bottomBar = {
            if (showTopLevelChrome && !isExpandedWidth) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    TopLevelDestinations.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.iconSelected else item.iconUnselected,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showTopLevelChrome && isExpandedWidth) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                ) {
                    TopLevelDestinations.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.iconSelected else item.iconUnselected,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag("rail_${item.testTag}")
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = if (pendingOpenTaskId != null) {
                        DayTaskRoutes.DASHBOARD
                    } else {
                        DayTaskRoutes.SPLASH
                    }
                ) {
                    composable(DayTaskRoutes.SPLASH) {
                        SplashScreen(
                            onFinished = {
                                navController.navigate(DayTaskRoutes.DASHBOARD) {
                                    popUpTo(DayTaskRoutes.SPLASH) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(DayTaskRoutes.DASHBOARD) {
                        DashboardScreen(
                            uiState = uiState,
                            onAddTask = { navController.navigate(DayTaskRoutes.addTask()) },
                            onOpenCalendar = { navigateTopLevel(DayTaskRoutes.CALENDAR) },
                            onOpenUpcoming = { navigateTopLevel(DayTaskRoutes.UPCOMING) },
                            onOpenCompleted = { navigateTopLevel(DayTaskRoutes.COMPLETED) },
                            onOpenSettings = { navigateTopLevel(DayTaskRoutes.SETTINGS) },
                            onOpenPermissions = { navController.navigate(DayTaskRoutes.PERMISSIONS) },
                            onOpenTaskDetails = { id ->
                                navController.navigate(DayTaskRoutes.taskDetails(id))
                            },
                            onToggleTaskCompleted = { task ->
                                viewModel.toggleTaskCompleted(task) { completed, _ ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (completed) "Task completed • Reminder cancelled"
                                            else "Task reopened"
                                        )
                                    }
                                }
                            }
                        )
                    }

                    composable(DayTaskRoutes.CALENDAR) {
                        CalendarScreen(
                            uiState = uiState,
                            onAddTaskForDate = { epochDay ->
                                navController.navigate(DayTaskRoutes.addTask(epochDay))
                            },
                            onOpenTaskDetails = { id ->
                                navController.navigate(DayTaskRoutes.taskDetails(id))
                            },
                            onToggleTaskCompleted = { task ->
                                viewModel.toggleTaskCompleted(task)
                            },
                            onOpenUpcoming = { navigateTopLevel(DayTaskRoutes.UPCOMING) }
                        )
                    }

                    composable(DayTaskRoutes.UPCOMING) {
                        UpcomingTasksScreen(
                            uiState = uiState,
                            onAddTask = { navController.navigate(DayTaskRoutes.addTask()) },
                            onOpenTaskDetails = { id ->
                                navController.navigate(DayTaskRoutes.taskDetails(id))
                            },
                            onToggleTaskCompleted = { task ->
                                viewModel.toggleTaskCompleted(task)
                            }
                        )
                    }

                    composable(DayTaskRoutes.COMPLETED) {
                        CompletedTasksScreen(
                            uiState = uiState,
                            onOpenTaskDetails = { id ->
                                navController.navigate(DayTaskRoutes.taskDetails(id))
                            },
                            onReopenTask = { task ->
                                viewModel.toggleTaskCompleted(task) { _, _ ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Task reopened & rescheduled")
                                    }
                                }
                            },
                            onDeleteTask = { task ->
                                viewModel.deleteTask(task) {
                                    scope.launch { snackbarHostState.showSnackbar("Task deleted") }
                                }
                            },
                            onClearAllCompleted = {
                                viewModel.deleteAllCompleted {
                                    scope.launch { snackbarHostState.showSnackbar("Completed tasks cleared") }
                                }
                            }
                        )
                    }

                    composable(DayTaskRoutes.SETTINGS) {
                        SettingsScreen(
                            preferences = uiState.preferences,
                            soundPreviewPlayer = soundPreviewPlayer,
                            onSet24HourClock = viewModel::set24HourClock,
                            onSetDefaultSound = viewModel::setDefaultSound,
                            onSetDefaultReminderEnabled = viewModel::setDefaultReminderEnabled,
                            onSetDefaultSnoozeMinutes = viewModel::setDefaultSnoozeMinutes,
                            onSetDarkMode = viewModel::setDarkMode,
                            onOpenPermissions = { navController.navigate(DayTaskRoutes.PERMISSIONS) },
                            onSendTestReminder = ::triggerTestReminder,
                            onRescheduleAll = {
                                viewModel.rescheduleAllAlarms { count ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            "Rescheduled $count pending reminder${if (count == 1) "" else "s"}"
                                        )
                                    }
                                }
                            }
                        )
                    }

                    composable(DayTaskRoutes.PERMISSIONS) {
                        PermissionsGuideScreen(
                            onBack = { navController.popBackStack() },
                            onSendTestReminder = ::triggerTestReminder,
                            onGuideSeen = viewModel::markPermissionsGuideSeen
                        )
                    }

                    composable(
                        route = DayTaskRoutes.ADD_TASK,
                        arguments = listOf(
                            navArgument("epochDay") {
                                type = NavType.LongType
                                defaultValue = -1L
                            }
                        )
                    ) { entry ->
                        val epochDayArg = entry.arguments?.getLong("epochDay") ?: -1L
                        TaskEditorScreen(
                            existingTask = null,
                            initialEpochDay = if (epochDayArg > 0L) epochDayArg else null,
                            preferences = uiState.preferences,
                            soundPreviewPlayer = soundPreviewPlayer,
                            onSave = { task ->
                                viewModel.saveNewTask(task) { _, result ->
                                    if (task.reminderEnabled && !NotificationHelper.canPostNotifications(context)) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                    scope.launch {
                                        val msg = when (result) {
                                            ScheduleResult.EXACT_SCHEDULED -> "Task saved • Exact alarm scheduled"
                                            ScheduleResult.INEXACT_FALLBACK -> "Task saved • Enable Exact Alarms for precision"
                                            else -> "Task saved"
                                        }
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                    navController.popBackStack()
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = DayTaskRoutes.EDIT_TASK,
                        arguments = listOf(navArgument("taskId") { type = NavType.LongType })
                    ) { entry ->
                        val taskId = entry.arguments?.getLong("taskId") ?: -1L
                        val task by viewModel.observeTaskById(taskId).collectAsStateWithLifecycle(initialValue = null)
                        TaskEditorScreen(
                            existingTask = task,
                            initialEpochDay = null,
                            preferences = uiState.preferences,
                            soundPreviewPlayer = soundPreviewPlayer,
                            onSave = { updated ->
                                viewModel.updateTask(updated) { result ->
                                    scope.launch {
                                        val msg = when (result) {
                                            ScheduleResult.EXACT_SCHEDULED -> "Changes saved • Alarm updated"
                                            ScheduleResult.INEXACT_FALLBACK -> "Changes saved • Inexact alarm fallback"
                                            else -> "Changes saved"
                                        }
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                    navController.popBackStack()
                                }
                            },
                            onDelete = { toDelete ->
                                viewModel.deleteTask(toDelete) {
                                    scope.launch { snackbarHostState.showSnackbar("Task deleted") }
                                    navController.popBackStack(DayTaskRoutes.DASHBOARD, inclusive = false)
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = DayTaskRoutes.TASK_DETAILS,
                        arguments = listOf(navArgument("taskId") { type = NavType.LongType })
                    ) { entry ->
                        val taskId = entry.arguments?.getLong("taskId") ?: -1L
                        val task by viewModel.observeTaskById(taskId).collectAsStateWithLifecycle(initialValue = null)
                        TaskDetailsScreen(
                            task = task,
                            is24HourClock = uiState.preferences.is24HourClock,
                            soundPreviewPlayer = soundPreviewPlayer,
                            onBack = { navController.popBackStack() },
                            onEdit = { id -> navController.navigate(DayTaskRoutes.editTask(id)) },
                            onToggleComplete = { t ->
                                viewModel.toggleTaskCompleted(t) { completed, _ ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (completed) "Task completed • Future alarm cancelled"
                                            else "Task reopened"
                                        )
                                    }
                                }
                            },
                            onSnooze = { t, mins ->
                                viewModel.snoozeTask(t, mins) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Snoozed for $mins minutes")
                                    }
                                }
                            },
                            onDelete = { t ->
                                viewModel.deleteTask(t) {
                                    scope.launch { snackbarHostState.showSnackbar("Task deleted") }
                                    navController.popBackStack()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
