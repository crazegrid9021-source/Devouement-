package com.example.ui.screens.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.UserPreferences
import com.example.system.NotificationHelper
import com.example.ui.DevouementViewModel
import com.example.ui.components.AppleSegmentedControl
import com.example.ui.components.DevouementBrandEmblem
import com.example.ui.components.DevouementWordmark
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSectionHeader
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.components.LiquidGlassTopBar
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    viewModel: DevouementViewModel,
    onOpenDrawer: () -> Unit,
    showDrawerButton: Boolean,
    onReplayIntro: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsState by viewModel.preferences.collectAsStateWithLifecycle()
    val prefs = prefsState ?: UserPreferences()

    // Zero-permission SAF JSON Backup Export
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.buildBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    viewModel.showMessage("Backup exported successfully")
                }.onFailure {
                    viewModel.showMessage("Export failed: ${it.localizedMessage ?: "Error"}")
                }
            }
        }
    }

    // Zero-permission SAF JSON Backup Restore
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Empty file")
                    }
                    viewModel.restoreFromJson(json)
                }.onFailure {
                    viewModel.showMessage("Could not read backup file")
                }
            }
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setNotificationsEnabled(granted)
        viewModel.showMessage(if (granted) "Notifications granted" else "Notification permission denied")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LiquidGlassTopBar(
            title = "Settings",
            subtitle = "Personalize your Liquid Glass experience",
            onOpenDrawer = onOpenDrawer,
            showDrawerButton = showDrawerButton
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Theme & Accent
            item { LiquidGlassSectionHeader(title = "Appearance") }
            item {
                LiquidGlassCard(elevated = true) {
                    Text("Theme Mode", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    AppleSegmentedControl(
                        items = ThemeMode.entries,
                        selectedItem = prefs.themeMode,
                        itemLabel = { it.label },
                        onSelect = { viewModel.setThemeMode(it) },
                        itemTestTag = { "theme_mode_${it.name.lowercase()}" },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = glass.hairlineDivider)
                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Accent Color", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AccentPreset.entries.forEach { preset ->
                            val swatch = if (glass.isDark) preset.darkPrimary else preset.lightPrimary
                            val selected = prefs.accentPreset == preset
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.setAccentPreset(preset) }
                                    .padding(4.dp)
                                    .testTag("accent_${preset.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) glass.textPrimary else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = preset.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) glass.textPrimary else glass.textTertiary
                                )
                            }
                        }
                    }
                }
            }

            // Timeline & Time Format
            item { LiquidGlassSectionHeader(title = "Timeline & Time") }
            item {
                LiquidGlassCard {
                    Text("Timeline Snapping Interval", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Controls drag and resize precision on the 24-hour timeline.", style = MaterialTheme.typography.bodySmall, color = glass.textSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    AppleSegmentedControl(
                        items = listOf(15, 30, 60),
                        selectedItem = prefs.snapIntervalMinutes,
                        itemLabel = { "$it min" },
                        onSelect = { viewModel.setSnapInterval(it) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = glass.hairlineDivider)
                    Spacer(modifier = Modifier.height(10.dp))

                    SettingsSwitchRow(
                        title = "24-Hour Time Format",
                        subtitle = if (prefs.use24HourFormat) "Displaying 14:30" else "Displaying 2:30 PM",
                        checked = prefs.use24HourFormat,
                        onCheckedChange = { viewModel.setUse24HourFormat(it) }
                    )
                }
            }

            // Notifications & Alarms
            item { LiquidGlassSectionHeader(title = "Notifications & Alarms") }
            item {
                LiquidGlassCard {
                    SettingsSwitchRow(
                        title = "Reminders & Notifications",
                        subtitle = "Deliver scheduled activity, habit, and daily focus alerts",
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            ) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.setNotificationsEnabled(enabled)
                            }
                        }
                    )
                    HorizontalDivider(color = glass.hairlineDivider, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsSwitchRow(
                        title = "Vibrate on Alarms by Default",
                        subtitle = "Enable haptic pulse for newly created alarms",
                        checked = prefs.alarmVibrationDefault,
                        onCheckedChange = { viewModel.setAlarmVibrationDefault(it) }
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        HorizontalDivider(color = glass.hairlineDivider, modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Exact Alarm Permission", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                                Text(
                                    if (viewModel.canScheduleExactAlarms()) "Granted for exact delivery" else "Not granted yet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (viewModel.canScheduleExactAlarms()) glass.positive else glass.warning
                                )
                            }
                            LiquidGlassPill(
                                text = "System",
                                selected = false,
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Data Backup & Restoration
            item { LiquidGlassSectionHeader(title = "Data Backup & Restoration") }
            item {
                LiquidGlassCard {
                    Text(
                        text = "Export a complete JSON snapshot of your timeline, alarms, habits, tasks, goals, routines, countdowns, journal, and preferences.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { exportLauncher.launch("devouement_backup.json") },
                            shape = RoundedCornerShape(16.dp),
                            color = glass.accentSoft,
                            border = BorderStroke(1.dp, glass.accent.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f).testTag("export_backup_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Backup, null, tint = glass.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Export JSON", style = MaterialTheme.typography.labelLarge, color = glass.accent)
                            }
                        }

                        Surface(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            shape = RoundedCornerShape(16.dp),
                            color = glass.subtleFill,
                            border = BorderStroke(1.dp, glass.specularTopBorder),
                            modifier = Modifier.weight(1f).testTag("restore_backup_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Restore, null, tint = glass.textPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Restore", style = MaterialTheme.typography.labelLarge, color = glass.textPrimary)
                            }
                        }
                    }
                }
            }

            // Privacy & About
            item { LiquidGlassSectionHeader(title = "Privacy & About") }
            item {
                LiquidGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DevouementBrandEmblem(size = 54.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            DevouementWordmark(fontSizeSp = 16f)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("Version 1.0 · Commit to becoming better.", style = MaterialTheme.typography.bodySmall, color = glass.textSecondary)
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Lock, null, tint = glass.positive, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Offline-first privacy: All records stay encrypted on your device inside Room SQLite & DataStore with zero external tracking or third-party servers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LiquidGlassPill(
                        text = "Replay Introduction",
                        selected = false,
                        onClick = onReplayIntro
                    )
                }
            }

            item { Spacer(modifier = Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val glass = LocalGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = glass.textSecondary)
        }
        LiquidGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            activeColor = glass.accent
        )
    }
}
