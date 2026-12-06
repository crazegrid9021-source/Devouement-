package com.example.ui.screens.countdowns

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.CountdownEntity
import com.example.data.model.CountdownRecurrence
import com.example.data.model.DateTimeUtils
import com.example.ui.DevouementViewModel
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassFab
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassTopBar
import com.example.ui.theme.ActivityCategory
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoTypography
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun CountdownsScreen(
    viewModel: DevouementViewModel,
    onOpenDrawer: () -> Unit,
    showDrawerButton: Boolean
) {
    val countdowns by viewModel.countdowns.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val use24Hour = prefs?.use24HourFormat ?: false

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    var editing by remember { mutableStateOf<CountdownEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            LiquidGlassTopBar(
                title = "Countdowns",
                subtitle = "${countdowns.size} tracked milestones & events",
                onOpenDrawer = onOpenDrawer,
                showDrawerButton = showDrawerButton
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (countdowns.isEmpty()) {
                    item {
                        EmptyGlassState(
                            icon = Icons.Rounded.HourglassTop,
                            title = "No live countdowns",
                            subtitle = "Track launches, exams, trips, anniversaries, or recurring events with live second-by-second precision.",
                            actionLabel = "Add Countdown",
                            onAction = {
                                editing = null
                                showEditor = true
                            }
                        )
                    }
                } else {
                    items(countdowns, key = { it.id }) { item ->
                        CountdownGlassCard(
                            countdown = item,
                            nowMillis = nowMillis,
                            use24Hour = use24Hour,
                            onEdit = {
                                editing = item
                                showEditor = true
                            }
                        )
                    }
                }
            }
        }

        LiquidGlassFab(
            onClick = {
                editing = null
                showEditor = true
            },
            icon = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_add_item),
            label = "Event",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("add_countdown_fab")
        )
    }

    if (showEditor) {
        CountdownEditorDialog(
            initial = editing,
            use24Hour = use24Hour,
            onDismiss = { showEditor = false },
            onSave = {
                viewModel.saveCountdown(it)
                showEditor = false
            },
            onDelete = editing?.let { c ->
                {
                    viewModel.deleteCountdown(c.id)
                    showEditor = false
                }
            }
        )
    }
}

@Composable
private fun CountdownGlassCard(
    countdown: CountdownEntity,
    nowMillis: Long,
    use24Hour: Boolean,
    onEdit: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val color = Color(countdown.colorHex)
    val targetMillis = DateTimeUtils.computeNextCountdownTargetMillis(countdown, nowMillis)
    val diffSec = ((targetMillis - nowMillis) / 1000L).coerceAtLeast(0L)
    val isPast = targetMillis <= nowMillis

    val days = diffSec / 86_400
    val hours = (diffSec % 86_400) / 3_600
    val mins = (diffSec % 3_600) / 60
    val secs = diffSec % 60

    LiquidGlassCard(onClick = onEdit, elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(countdown.title, style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${DateTimeUtils.formatDateMedium(countdown.targetDateEpochDay)} · ${DateTimeUtils.formatTime(countdown.targetMinute, use24Hour)}",
                    style = MonoTypography.small,
                    color = glass.textSecondary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(color.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = CountdownRecurrence.label(countdown.recurrence),
                    style = MaterialTheme.typography.labelSmall,
                    color = color
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (isPast) {
            Text("Event reached", style = MaterialTheme.typography.titleMedium, color = glass.positive)
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CountdownUnitTile(days.toString(), "DAYS", color, Modifier.weight(1f))
                Spacer(modifier = Modifier.width(8.dp))
                CountdownUnitTile(String.format(Locale.getDefault(), "%02d", hours), "HRS", color, Modifier.weight(1f))
                Spacer(modifier = Modifier.width(8.dp))
                CountdownUnitTile(String.format(Locale.getDefault(), "%02d", mins), "MIN", color, Modifier.weight(1f))
                Spacer(modifier = Modifier.width(8.dp))
                CountdownUnitTile(String.format(Locale.getDefault(), "%02d", secs), "SEC", color, Modifier.weight(1f))
            }
        }

        if (countdown.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(countdown.notes, style = MaterialTheme.typography.bodySmall, color = glass.textSecondary)
        }
    }
}

@Composable
private fun CountdownUnitTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(glass.subtleFill)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MonoTypography.large, color = glass.textPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
    }
}

@Composable
private fun CountdownEditorDialog(
    initial: CountdownEntity?,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
    onSave: (CountdownEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    val glass = LocalGlassPalette.current
    val today = remember { DateTimeUtils.todayEpochDay() }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var targetDate by remember { mutableLongStateOf(initial?.targetDateEpochDay ?: (today + 14)) }
    var targetMinute by remember { mutableIntStateOf(initial?.targetMinute ?: 540) }
    var recurrence by remember { mutableStateOf(initial?.recurrence ?: CountdownRecurrence.NONE) }
    var category by remember { mutableStateOf(ActivityCategory.fromName(initial?.category ?: "PERSONAL")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glass.glassDrawerSurface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (initial == null) "New Countdown" else "Edit Countdown", color = glass.textPrimary)
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.cd_delete), tint = glass.danger)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Event name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("countdown_title_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Target Date: ${DateTimeUtils.formatDateMedium(targetDate)}",
                        style = MonoTypography.medium,
                        color = glass.textPrimary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LiquidGlassPill("-7d", false, { targetDate -= 7 })
                        LiquidGlassPill("-1d", false, { targetDate -= 1 })
                        LiquidGlassPill("+1d", false, { targetDate += 1 })
                        LiquidGlassPill("+7d", false, { targetDate += 7 })
                        LiquidGlassPill("+30d", false, { targetDate += 30 })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Time: ${DateTimeUtils.formatTime(targetMinute, use24Hour)}",
                        style = MonoTypography.medium,
                        color = glass.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LiquidGlassPill("-1h", false, { targetMinute = (targetMinute + 1380) % 1440 })
                        LiquidGlassPill("+1h", false, { targetMinute = (targetMinute + 60) % 1440 })
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Recurrence", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CountdownRecurrence.all.forEach { rule ->
                            LiquidGlassPill(CountdownRecurrence.label(rule), recurrence == rule, { recurrence = rule })
                        }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActivityCategory.entries.forEach { cat ->
                        LiquidGlassPill(cat.displayName, category == cat, { category = cat }, accentOverride = cat.color)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeTitle = title.trim().ifEmpty { "Milestone Event" }
                    val entity = (initial ?: CountdownEntity(title = safeTitle, targetDateEpochDay = targetDate)).copy(
                        title = safeTitle,
                        notes = notes.trim(),
                        targetDateEpochDay = targetDate,
                        targetMinute = targetMinute,
                        recurrence = recurrence,
                        category = category.name,
                        colorHex = category.colorLong
                    )
                    onSave(entity)
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                modifier = Modifier.testTag("save_countdown_button")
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
