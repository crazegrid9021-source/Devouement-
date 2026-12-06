package com.example.ui.screens.alarms

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AlarmEntity
import com.example.data.model.DateTimeUtils
import com.example.system.NotificationHelper
import com.example.ui.DevouementViewModel
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassFab
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.components.LiquidGlassTopBar
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoTypography

@Composable
fun AlarmsScreen(
    viewModel: DevouementViewModel,
    onOpenDrawer: () -> Unit,
    showDrawerButton: Boolean
) {
    val glass = LocalGlassPalette.current
    val context = LocalContext.current
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val use24Hour = prefs?.use24HourFormat ?: false

    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        if (granted) viewModel.showMessage("Alarm notifications enabled")
    }

    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val enabledCount = alarms.count { it.isEnabled }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            LiquidGlassTopBar(
                title = "Alarms",
                subtitle = "$enabledCount active · ${alarms.size} total",
                onOpenDrawer = onOpenDrawer,
                showDrawerButton = showDrawerButton
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    item {
                        LiquidGlassCard(tintColor = glass.accentSoft) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = glass.accent
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            "Enable Notifications",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = glass.textPrimary
                                        )
                                        Text(
                                            "Required so Android can ring and show snooze controls.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = glass.textSecondary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                LiquidGlassPill(
                                    text = "Allow",
                                    selected = true,
                                    onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                                )
                            }
                        }
                    }
                }

                if (!viewModel.canScheduleExactAlarms() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    item {
                        LiquidGlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Exact Alarm Precision",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = glass.textPrimary
                                    )
                                    Text(
                                        "Grant exact alarm permission in system settings for down-to-the-second delivery.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = glass.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                LiquidGlassPill(
                                    text = "Settings",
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

                if (alarms.isEmpty()) {
                    item {
                        EmptyGlassState(
                            icon = Icons.Rounded.Alarm,
                            title = "No alarms yet",
                            subtitle = "Create precision alarms with custom repeat days, vibration, and snooze.",
                            actionLabel = "Create Alarm",
                            onAction = {
                                editingAlarm = null
                                showEditor = true
                            }
                        )
                    }
                } else {
                    items(alarms, key = { it.id }) { alarm ->
                        AlarmGlassCard(
                            alarm = alarm,
                            use24Hour = use24Hour,
                            onToggle = { viewModel.toggleAlarm(alarm) },
                            onEdit = {
                                editingAlarm = alarm
                                showEditor = true
                            },
                            onDelete = { viewModel.deleteAlarm(alarm.id) }
                        )
                    }
                }
            }
        }

        LiquidGlassFab(
            onClick = {
                editingAlarm = null
                showEditor = true
            },
            icon = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_add_item),
            label = "Alarm",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("add_alarm_fab")
        )
    }

    if (showEditor) {
        AlarmEditorDialog(
            initial = editingAlarm,
            defaultVibrate = prefs?.alarmVibrationDefault ?: true,
            use24Hour = use24Hour,
            onDismiss = { showEditor = false },
            onSave = {
                viewModel.saveAlarm(it)
                showEditor = false
            }
        )
    }
}

@Composable
private fun AlarmGlassCard(
    alarm: AlarmEntity,
    use24Hour: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val glass = LocalGlassPalette.current
    LiquidGlassCard(onClick = onEdit, elevated = alarm.isEnabled) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = DateTimeUtils.formatTime(alarm.hour * 60 + alarm.minute, use24Hour),
                    style = MonoTypography.hero,
                    color = if (alarm.isEnabled) glass.textPrimary else glass.textTertiary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = alarm.label.ifBlank { "Alarm" },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (alarm.isEnabled) glass.textPrimary else glass.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = DateTimeUtils.formatRepeatMask(alarm.repeatDaysMask),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (alarm.isEnabled) glass.accent else glass.textTertiary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Snooze,
                            contentDescription = null,
                            tint = glass.textTertiary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${alarm.snoozeMinutes}m",
                            style = MonoTypography.small,
                            color = glass.textTertiary
                        )
                    }
                    if (alarm.vibrate) {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = "Vibration enabled",
                            tint = glass.textTertiary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                LiquidGlassSwitch(
                    checked = alarm.isEnabled,
                    onCheckedChange = { onToggle() },
                    activeColor = glass.accent,
                    modifier = Modifier.testTag("alarm_switch_${alarm.id}")
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete),
                        tint = glass.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AlarmEditorDialog(
    initial: AlarmEntity?,
    defaultVibrate: Boolean,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity) -> Unit
) {
    val glass = LocalGlassPalette.current
    var hour by remember { mutableIntStateOf(initial?.hour ?: 7) }
    var minute by remember { mutableIntStateOf(initial?.minute ?: 0) }
    var label by remember { mutableStateOf(initial?.label ?: "Morning Wake") }
    var repeatMask by remember { mutableIntStateOf(initial?.repeatDaysMask ?: 0b0011111) }
    var snoozeMinutes by remember { mutableIntStateOf(initial?.snoozeMinutes ?: 9) }
    var vibrate by remember { mutableStateOf(initial?.vibrate ?: defaultVibrate) }

    val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glass.glassDrawerSurface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                if (initial == null) "New Alarm" else "Edit Alarm",
                style = MaterialTheme.typography.headlineSmall,
                color = glass.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Time Display + Steppers
                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = DateTimeUtils.formatTime(hour * 60 + minute, use24Hour),
                            style = MonoTypography.hero,
                            color = glass.accent
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassPill("-1h", false, { hour = (hour + 23) % 24 })
                            LiquidGlassPill("+1h", false, { hour = (hour + 1) % 24 })
                            LiquidGlassPill("-5m", false, {
                                val total = (hour * 60 + minute + 1435) % 1440
                                hour = total / 60
                                minute = total % 60
                            })
                            LiquidGlassPill("+5m", false, {
                                val total = (hour * 60 + minute + 5) % 1440
                                hour = total / 60
                                minute = total % 60
                            })
                        }
                    }
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Alarm label") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("alarm_label_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Repeat Days", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        dayLabels.forEachIndexed { idx, letter ->
                            val selected = (repeatMask and (1 shl idx)) != 0
                            Surface(
                                onClick = { repeatMask = repeatMask xor (1 shl idx) },
                                shape = CircleShape,
                                color = if (selected) glass.accent else glass.glassSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) glass.accent else glass.specularTopBorder
                                ),
                                modifier = Modifier.defaultMinSize(minWidth = 36.dp, minHeight = 36.dp).size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = letter,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else glass.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Snooze Duration", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 9, 10, 15).forEach { mins ->
                            LiquidGlassPill(
                                text = "${mins}m",
                                selected = snoozeMinutes == mins,
                                onClick = { snoozeMinutes = mins }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vibrate", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    LiquidGlassSwitch(
                        checked = vibrate,
                        onCheckedChange = { vibrate = it },
                        activeColor = glass.accent
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val entity = (initial ?: AlarmEntity(hour = hour, minute = minute)).copy(
                        hour = hour,
                        minute = minute,
                        label = label.trim().ifEmpty { "Alarm" },
                        repeatDaysMask = repeatMask,
                        snoozeMinutes = snoozeMinutes,
                        vibrate = vibrate,
                        isEnabled = true
                    )
                    onSave(entity)
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                modifier = Modifier.testTag("save_alarm_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = glass.textSecondary)
            }
        }
    )
}
