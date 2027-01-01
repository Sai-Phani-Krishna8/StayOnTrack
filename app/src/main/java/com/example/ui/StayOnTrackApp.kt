package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.backup.BackupPayload
import com.example.data.local.HabitEntity
import com.example.ui.components.HabitEditorSheet
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.StayOnTrackDefaults
import com.example.util.DateUtils
import kotlinx.coroutines.launch

@Composable
fun StayOnTrackApp(viewModel: StayOnTrackViewModel) {
    val todayState by viewModel.todayState.collectAsStateWithLifecycle()
    val insightsState by viewModel.insightsState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.TODAY) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var pendingImport by remember { mutableStateOf<BackupPayload?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val undoLabel = stringResource(R.string.today_undo)

    // System back from secondary tabs returns to Today
    BackHandler(enabled = currentTab != AppTab.TODAY) {
        currentTab = AppTab.TODAY
    }

    // SAF zero-permission export/import launchers
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.inspectBackupFile(uri)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = event.text,
                        duration = SnackbarDuration.Short
                    )
                }

                is UiEvent.ShowUndoLog -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoLogChange(
                            habitId = event.habitId,
                            dateEpochDay = event.dateEpochDay,
                            previousLog = event.previousLog
                        )
                    }
                }

                is UiEvent.PendingBackupImport -> {
                    pendingImport = event.payload
                }
            }
        }
    }

    val navItems = listOf(
        Triple(AppTab.TODAY, R.string.nav_today, Pair(Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle)),
        Triple(AppTab.INSIGHTS, R.string.nav_insights, Pair(Icons.Rounded.BarChart, Icons.Outlined.BarChart)),
        Triple(AppTab.SETTINGS, R.string.nav_settings, Pair(Icons.Rounded.Settings, Icons.Outlined.Settings))
    )

    val borderColor = StayOnTrackDefaults.colors.cardBorder
    val mintColor = StayOnTrackDefaults.colors.mint

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (currentTab == AppTab.TODAY) {
                    FloatingActionButton(
                        onClick = {
                            editingHabit = null
                            showEditorSheet = true
                        },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 2.dp,
                            pressedElevation = 4.dp
                        ),
                        modifier = Modifier.testTag("add_habit_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.today_add_habit)
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        modifier = Modifier.drawBehind {
                            drawLine(
                                color = borderColor,
                                start = Offset(0f, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                    ) {
                        navItems.forEach { (tab, labelRes, icons) ->
                            val selected = tab == currentTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = stringResource(labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = mintColor.copy(alpha = 0.18f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .drawBehind {
                                drawLine(
                                    color = borderColor,
                                    start = Offset(size.width, 0f),
                                    end = Offset(size.width, size.height),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                    ) {
                        Spacer(Modifier.weight(1f))
                        navItems.forEach { (tab, labelRes, icons) ->
                            val selected = tab == currentTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = stringResource(labelRes)
                                    )
                                },
                                label = { Text(stringResource(labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = mintColor.copy(alpha = 0.18f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        AppTab.TODAY -> TodayScreen(
                            state = todayState,
                            hapticsEnabled = preferences.hapticsEnabled,
                            onSelectDate = viewModel::selectDate,
                            onShiftWeek = viewModel::shiftWeek,
                            onJumpToToday = viewModel::jumpToToday,
                            onSelectSlotFilter = viewModel::selectSlotFilter,
                            onToggleDone = viewModel::toggleHabitDone,
                            onToggleMissed = viewModel::toggleHabitMissed,
                            onAddHabitClick = {
                                editingHabit = null
                                showEditorSheet = true
                            },
                            onEditHabitClick = { habit ->
                                editingHabit = habit
                                showEditorSheet = true
                            }
                        )

                        AppTab.INSIGHTS -> InsightsScreen(
                            state = insightsState,
                            onSelectRange = viewModel::setInsightsRange,
                            onShiftPeriod = viewModel::shiftInsightsPeriod
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            preferences = preferences,
                            onSelectTheme = viewModel::setThemeMode,
                            onToggleReminders = viewModel::setMasterRemindersEnabled,
                            onToggleHaptics = viewModel::setHapticsEnabled,
                            onExportClick = {
                                val today = DateUtils.fromEpochDay(DateUtils.todayEpochDay())
                                val name = "stayontrack_backup_${today.year}-${today.month}-${today.day}.json"
                                exportLauncher.launch(name)
                            },
                            onImportClick = {
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onClearAllData = viewModel::clearAllLocalData,
                            onPermissionDeniedMessage = { msg ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(msg)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        HabitEditorSheet(
            existingHabit = editingHabit,
            onDismiss = {
                showEditorSheet = false
                editingHabit = null
            },
            onSave = { habit ->
                viewModel.saveHabit(habit)
                showEditorSheet = false
                editingHabit = null
            },
            onDelete = if (editingHabit != null) {
                { habit ->
                    viewModel.deleteHabit(habit)
                    showEditorSheet = false
                    editingHabit = null
                }
            } else null,
            onPermissionDeniedMessage = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    pendingImport?.let { payload ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(stringResource(R.string.dialog_import_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.dialog_import_message,
                        payload.habits.size,
                        payload.logs.size
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.applyBackupImport(payload, replaceAll = false)
                        pendingImport = null
                    }
                ) { Text(stringResource(R.string.dialog_import_merge)) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { pendingImport = null }) {
                        Text(stringResource(R.string.sheet_cancel))
                    }
                    TextButton(
                        onClick = {
                            viewModel.applyBackupImport(payload, replaceAll = true)
                            pendingImport = null
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) { Text(stringResource(R.string.dialog_import_replace)) }
                }
            }
        )
    }
}
