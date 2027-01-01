package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.preferences.AppPreferences
import com.example.ui.components.CrispCard
import com.example.ui.components.PopIconBadge
import com.example.ui.components.SegmentedPillSwitch
import com.example.ui.theme.HabitAccent
import com.example.ui.theme.StayOnTrackDefaults
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onClearAllData: () -> Unit,
    onPermissionDeniedMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = StayOnTrackDefaults.colors
    val isDark = colors.isDark
    var showResetConfirm by remember { mutableStateOf(false) }

    val permissionDeniedMsg = stringResource(R.string.settings_permission_denied)
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleReminders(true)
        } else {
            onPermissionDeniedMessage(permissionDeniedMsg)
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "settings_header") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Appearance Section
            item(key = "appearance") {
                SectionBlock(title = stringResource(R.string.settings_appearance_section)) {
                    CrispCard(cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_theme_label),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            SegmentedPillSwitch(
                                options = listOf(
                                    ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                                    ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                                    ThemeMode.DARK to stringResource(R.string.settings_theme_dark)
                                ),
                                selected = preferences.themeMode,
                                onSelect = onSelectTheme,
                                testTagPrefix = "theme"
                            )
                        }
                    }
                }
            }

            // Preferences Section
            item(key = "preferences") {
                SectionBlock(title = stringResource(R.string.settings_preferences_section)) {
                    CrispCard(cornerRadius = 22.dp) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Alarm,
                            accent = HabitAccent.SKY,
                            isDark = isDark,
                            title = stringResource(R.string.settings_reminders_label),
                            subtitle = stringResource(R.string.settings_reminders_desc),
                            checked = preferences.masterRemindersEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        onToggleReminders(true)
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    onToggleReminders(enable)
                                }
                            },
                            testTag = "master_reminders_switch"
                        )
                        HorizontalDivider(
                            color = colors.cardBorder,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        SettingsSwitchRow(
                            icon = Icons.Rounded.TouchApp,
                            accent = HabitAccent.VIOLET,
                            isDark = isDark,
                            title = stringResource(R.string.settings_haptics_label),
                            subtitle = stringResource(R.string.settings_haptics_desc),
                            checked = preferences.hapticsEnabled,
                            onCheckedChange = onToggleHaptics,
                            testTag = "haptics_switch"
                        )
                    }
                }
            }

            // Offline Backup & Sync Section
            item(key = "backup") {
                SectionBlock(title = stringResource(R.string.settings_backup_section)) {
                    CrispCard(cornerRadius = 22.dp) {
                        SettingsActionRow(
                            icon = Icons.Rounded.FileUpload,
                            accent = HabitAccent.MINT,
                            isDark = isDark,
                            title = stringResource(R.string.settings_export_title),
                            subtitle = stringResource(R.string.settings_export_desc),
                            onClick = onExportClick,
                            testTag = "export_backup_row"
                        )
                        HorizontalDivider(
                            color = colors.cardBorder,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.FileDownload,
                            accent = HabitAccent.TANGERINE,
                            isDark = isDark,
                            title = stringResource(R.string.settings_import_title),
                            subtitle = stringResource(R.string.settings_import_desc),
                            onClick = onImportClick,
                            testTag = "import_backup_row"
                        )
                        HorizontalDivider(
                            color = colors.cardBorder,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.DeleteSweep,
                            accent = HabitAccent.CORAL,
                            isDark = isDark,
                            title = stringResource(R.string.settings_reset_title),
                            subtitle = stringResource(R.string.settings_reset_desc),
                            titleColor = MaterialTheme.colorScheme.error,
                            onClick = { showResetConfirm = true },
                            testTag = "clear_data_row"
                        )
                    }
                }
            }

            // Privacy & About Card
            item(key = "about") {
                SectionBlock(title = stringResource(R.string.settings_about_section)) {
                    CrispCard(cornerRadius = 22.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            PopIconBadge(
                                icon = Icons.Rounded.CloudOff,
                                accentColor = colors.mint,
                                containerColor = colors.mintSoft,
                                size = 40.dp,
                                iconSize = 20.dp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_version),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.settings_privacy_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.dialog_reset_title)) },
            text = { Text(stringResource(R.string.dialog_reset_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) { Text(stringResource(R.string.dialog_reset_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.sheet_cancel))
                }
            }
        )
    }
}

@Composable
private fun SectionBlock(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp)
        )
        content()
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    accent: HabitAccent,
    isDark: Boolean,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PopIconBadge(
            icon = icon,
            accentColor = accent.color,
            containerColor = accent.containerColor(isDark),
            size = 40.dp,
            iconSize = 20.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent.color
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    accent: HabitAccent,
    isDark: Boolean,
    title: String,
    subtitle: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PopIconBadge(
            icon = icon,
            accentColor = accent.color,
            containerColor = accent.containerColor(isDark),
            size = 40.dp,
            iconSize = 20.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
