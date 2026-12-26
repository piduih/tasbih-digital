package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.reminder.ReminderHelper
import com.example.ui.i18n.AppStrings
import com.example.ui.viewmodel.TasbihUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: TasbihUiState,
    strings: AppStrings,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onUpdateDailyTarget: (Int) -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onUpdateReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String, onSuccess: (Int) -> Unit, onError: () -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showTargetDialog by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }

    val formattedTime = remember(uiState.settings.reminderHour, uiState.settings.reminderMinute) {
        String.format(Locale.US, "%02d:%02d", uiState.settings.reminderHour, uiState.settings.reminderMinute)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateReminder(true, uiState.settings.reminderHour, uiState.settings.reminderMinute)
            ReminderHelper.scheduleDailyReminder(
                context,
                uiState.settings.reminderHour,
                uiState.settings.reminderMinute,
                uiState.settings.language
            )
        } else {
            onUpdateReminder(false, uiState.settings.reminderHour, uiState.settings.reminderMinute)
            onShowMessage(strings.permissionNeededMsg)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val json = onExportJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open output stream")
                    }
                }.isSuccess
                onShowMessage(if (ok) strings.backupSuccess else strings.backupFailed)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            ?: error("Cannot open input stream")
                    }
                }.getOrNull()
                if (raw.isNullOrBlank()) {
                    onShowMessage(strings.restoreFailed)
                } else {
                    onImportJson(
                        raw,
                        { count -> onShowMessage(strings.restoreSuccess(count)) },
                        { onShowMessage(strings.restoreFailed) }
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = strings.navSettings,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Appearance & Language
            item {
                SettingsSectionCard(title = strings.sectionAppearance) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.DarkMode,
                        title = strings.darkModeLabel,
                        subtitle = strings.darkModeSub,
                        checked = uiState.settings.isDarkMode,
                        onCheckedChange = onToggleDarkMode,
                        tag = "settings_dark_mode_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.languageLabel,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = uiState.settings.language != "en",
                                onClick = { onSelectLanguage("ms") },
                                label = { Text(strings.languageMs) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("settings_lang_ms")
                            )
                            FilterChip(
                                selected = uiState.settings.language == "en",
                                onClick = { onSelectLanguage("en") },
                                label = { Text(strings.languageEn) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("settings_lang_en")
                            )
                        }
                    }
                }
            }

            // Feedback
            item {
                SettingsSectionCard(title = strings.sectionFeedback) {
                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Outlined.VolumeUp,
                        title = strings.soundLabel,
                        subtitle = strings.soundSub,
                        checked = uiState.settings.soundEnabled,
                        onCheckedChange = onToggleSound,
                        tag = "settings_sound_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Vibration,
                        title = strings.vibrationLabel,
                        subtitle = strings.vibrationSub,
                        checked = uiState.settings.vibrationEnabled,
                        onCheckedChange = onToggleVibration,
                        tag = "settings_vibration_switch"
                    )
                }
            }

            // Routine & Profile
            item {
                SettingsSectionCard(title = strings.sectionRoutine) {
                    SettingsActionRow(
                        icon = Icons.Outlined.Person,
                        title = strings.profileNameLabel,
                        subtitle = uiState.user.displayName,
                        onClick = { showNameDialog = true },
                        tag = "settings_profile_name_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        icon = Icons.Outlined.Flag,
                        title = strings.dailyTargetLabel,
                        subtitle = strings.dailyTargetSettingSub(uiState.settings.dailyTarget),
                        onClick = { showTargetDialog = true },
                        tag = "settings_daily_target_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = strings.reminderLabel,
                        subtitle = if (uiState.settings.reminderEnabled) {
                            strings.reminderSubOn(formattedTime)
                        } else {
                            strings.reminderSubOff
                        },
                        checked = uiState.settings.reminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ReminderHelper.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onUpdateReminder(true, uiState.settings.reminderHour, uiState.settings.reminderMinute)
                                    ReminderHelper.scheduleDailyReminder(
                                        context,
                                        uiState.settings.reminderHour,
                                        uiState.settings.reminderMinute,
                                        uiState.settings.language
                                    )
                                }
                            } else {
                                onUpdateReminder(false, uiState.settings.reminderHour, uiState.settings.reminderMinute)
                                ReminderHelper.cancelDailyReminder(context)
                            }
                        },
                        tag = "settings_reminder_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        icon = Icons.Outlined.Schedule,
                        title = strings.reminderTimeLabel,
                        subtitle = formattedTime,
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    onUpdateReminder(uiState.settings.reminderEnabled, hour, minute)
                                    if (uiState.settings.reminderEnabled) {
                                        ReminderHelper.scheduleDailyReminder(
                                            context,
                                            hour,
                                            minute,
                                            uiState.settings.language
                                        )
                                    }
                                },
                                uiState.settings.reminderHour,
                                uiState.settings.reminderMinute,
                                true
                            ).show()
                        },
                        tag = "settings_reminder_time_row"
                    )
                }
            }

            // Data Backup & Restore (Zero-Permission SAF)
            item {
                SettingsSectionCard(title = strings.sectionData) {
                    SettingsActionRow(
                        icon = Icons.Outlined.CloudUpload,
                        title = strings.backupLabel,
                        subtitle = strings.backupSub,
                        onClick = { exportLauncher.launch("tasbih_digital_backup.json") },
                        tag = "settings_backup_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        icon = Icons.Outlined.CloudDownload,
                        title = strings.restoreLabel,
                        subtitle = strings.restoreSub,
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        tag = "settings_restore_row"
                    )
                }
            }

            // About
            item {
                SettingsSectionCard(title = strings.sectionAbout) {
                    SettingsActionRow(
                        icon = Icons.Outlined.Info,
                        title = strings.appTitle,
                        subtitle = strings.aboutSubtitle,
                        onClick = {},
                        tag = "settings_about_row"
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showTargetDialog) {
        var input by remember { mutableStateOf(uiState.settings.dailyTarget.toString()) }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showTargetDialog = false },
            title = { Text(strings.dailyTargetLabel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it.filter { c -> c.isDigit() }.take(6); error = null },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val value = input.toIntOrNull()
                        if (value == null || value <= 0) {
                            error = strings.validationPositiveNumber
                        } else {
                            onUpdateDailyTarget(value)
                            showTargetDialog = false
                        }
                    }
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showTargetDialog = false }) { Text(strings.cancelLabel) }
            }
        )
    }

    if (showNameDialog) {
        var name by remember { mutableStateOf(uiState.user.displayName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text(strings.profileNameDialogTitle) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateDisplayName(name)
                        showNameDialog = false
                    }
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text(strings.cancelLabel) }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
