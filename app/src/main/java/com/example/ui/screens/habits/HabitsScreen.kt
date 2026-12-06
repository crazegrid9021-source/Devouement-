package com.example.ui.screens.habits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DateTimeUtils
import com.example.data.model.GoalEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.ui.DevouementViewModel
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassFab
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.components.LiquidGlassTopBar
import com.example.ui.theme.ActivityCategory
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoTypography

@Composable
fun HabitsScreen(
    viewModel: DevouementViewModel,
    onOpenDrawer: () -> Unit,
    showDrawerButton: Boolean
) {
    val glass = LocalGlassPalette.current
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val logs by viewModel.habitLogs.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val use24Hour = prefs?.use24HourFormat ?: false

    val today = remember { DateTimeUtils.todayEpochDay() }
    val last7Days = remember(today) { (6 downTo 0).map { today - it } }

    val completedToday = remember(habits, logs, today) {
        habits.count { h -> logs.any { it.habitId == h.id && it.dateEpochDay == today && it.isCompleted } }
    }
    val bestStreak = remember(habits, logs) {
        habits.maxOfOrNull { viewModel.repository.calculateHabitStreak(it.id, logs) } ?: 0
    }

    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            LiquidGlassTopBar(
                title = "Habits",
                subtitle = "$completedToday of ${habits.size} completed today",
                onOpenDrawer = onOpenDrawer,
                showDrawerButton = showDrawerButton
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (habits.isNotEmpty()) {
                    item {
                        LiquidGlassCard(elevated = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Today's Consistency", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val pct = if (habits.isEmpty()) 0 else (completedToday * 100 / habits.size)
                                    Text("$pct% daily habits checked in", style = MaterialTheme.typography.bodySmall, color = glass.textSecondary)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(glass.accentSoft)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = glass.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${bestStreak}d streak",
                                        style = MonoTypography.small,
                                        color = glass.accent
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { if (habits.isEmpty()) 0f else completedToday.toFloat() / habits.size },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                                color = glass.accent,
                                trackColor = glass.subtleFill,
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                }

                if (habits.isEmpty()) {
                    item {
                        EmptyGlassState(
                            icon = Icons.Rounded.Loop,
                            title = "Build lasting habits",
                            subtitle = "Track daily streaks, connect habits to your goals, and schedule them directly onto your timeline.",
                            actionLabel = "Create Habit",
                            onAction = {
                                editingHabit = null
                                showEditor = true
                            }
                        )
                    }
                } else {
                    items(habits, key = { it.id }) { habit ->
                        val streak = viewModel.repository.calculateHabitStreak(habit.id, logs)
                        val goalName = goals.firstOrNull { it.id == habit.linkedGoalId }?.title
                        HabitGlassCard(
                            habit = habit,
                            logs = logs,
                            last7Days = last7Days,
                            streak = streak,
                            linkedGoalTitle = goalName,
                            use24Hour = use24Hour,
                            onToggleDay = { day -> viewModel.toggleHabitOnDate(habit.id, day) },
                            onEdit = {
                                editingHabit = habit
                                showEditor = true
                            },
                            onScheduleToTimeline = {
                                val defaultStart = (habit.reminderHour ?: 8) * 60 + (habit.reminderMinute ?: 0)
                                viewModel.scheduleHabitOnTimeline(habit, today, defaultStart)
                            }
                        )
                    }
                }
            }
        }

        LiquidGlassFab(
            onClick = {
                editingHabit = null
                showEditor = true
            },
            icon = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_add_item),
            label = "Habit",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("add_habit_fab")
        )
    }

    if (showEditor) {
        HabitEditorDialog(
            initial = editingHabit,
            goals = goals,
            use24Hour = use24Hour,
            onDismiss = { showEditor = false },
            onSave = {
                viewModel.saveHabit(it)
                showEditor = false
            },
            onDelete = editingHabit?.let { h ->
                {
                    viewModel.deleteHabit(h.id)
                    showEditor = false
                }
            }
        )
    }
}

@Composable
private fun HabitGlassCard(
    habit: HabitEntity,
    logs: List<HabitLogEntity>,
    last7Days: List<Long>,
    streak: Int,
    linkedGoalTitle: String?,
    use24Hour: Boolean,
    onToggleDay: (Long) -> Unit,
    onEdit: () -> Unit,
    onScheduleToTimeline: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val color = Color(habit.colorHex)
    val completedInWeek = last7Days.count { day ->
        logs.any { it.habitId == habit.id && it.dateEpochDay == day && it.isCompleted }
    }
    val weekProgress = (completedInWeek.toFloat() / habit.targetDaysPerWeek.coerceAtLeast(1)).coerceIn(0f, 1f)

    LiquidGlassCard(onClick = onEdit) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(habit.title, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    if (habit.description.isNotBlank()) {
                        Text(habit.description, style = MaterialTheme.typography.bodySmall, color = glass.textSecondary)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = if (streak > 0) color else glass.textTertiary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "${streak}d",
                    style = MonoTypography.medium,
                    color = if (streak > 0) glass.textPrimary else glass.textTertiary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 7-day interactive completion history strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            last7Days.forEach { day ->
                val done = logs.any { it.habitId == habit.id && it.dateEpochDay == day && it.isCompleted }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleDay(day) }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = DateTimeUtils.formatDayOfWeekShort(day).take(1),
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textTertiary
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (done) color else glass.subtleFill,
                        border = BorderStroke(
                            1.dp,
                            if (done) color else glass.hairlineDivider
                        ),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (done) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Completed",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text(
                                    text = DateTimeUtils.dayOfMonth(day).toString(),
                                    style = MonoTypography.small,
                                    color = glass.textTertiary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LinearProgressIndicator(
            progress = { weekProgress },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            color = color,
            trackColor = glass.subtleFill,
            strokeCap = StrokeCap.Round
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "$completedInWeek/${habit.targetDaysPerWeek} wk",
                    style = MonoTypography.small,
                    color = glass.textSecondary
                )
                if (habit.reminderHour != null && habit.reminderMinute != null) {
                    Text(
                        text = DateTimeUtils.formatTime(habit.reminderHour * 60 + habit.reminderMinute, use24Hour),
                        style = MonoTypography.small,
                        color = glass.textTertiary
                    )
                }
                if (linkedGoalTitle != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = glass.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(linkedGoalTitle, style = MaterialTheme.typography.labelSmall, color = glass.accent)
                    }
                }
            }

            LiquidGlassPill(
                text = "Schedule",
                selected = false,
                leadingIcon = Icons.Rounded.Schedule,
                onClick = onScheduleToTimeline
            )
        }
    }
}

@Composable
private fun HabitEditorDialog(
    initial: HabitEntity?,
    goals: List<GoalEntity>,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
    onSave: (HabitEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    val glass = LocalGlassPalette.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(ActivityCategory.fromName(initial?.category ?: "HEALTH")) }
    var targetDays by remember { mutableIntStateOf(initial?.targetDaysPerWeek ?: 7) }
    var durationMinutes by remember { mutableIntStateOf(initial?.durationMinutes ?: 30) }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderHour != null) }
    var reminderHour by remember { mutableIntStateOf(initial?.reminderHour ?: 8) }
    var reminderMinute by remember { mutableIntStateOf(initial?.reminderMinute ?: 0) }
    var linkedGoalId by remember { mutableStateOf(initial?.linkedGoalId) }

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
                Text(if (initial == null) "New Habit" else "Edit Habit", color = glass.textPrimary)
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
                    label = { Text("Habit name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("habit_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Cue or note (optional)") },
                    maxLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Category", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ActivityCategory.entries.forEach { cat ->
                            LiquidGlassPill(
                                text = cat.displayName,
                                selected = category == cat,
                                accentOverride = cat.color,
                                onClick = { category = cat }
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Weekly Target ($targetDays days/week)", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3, 4, 5, 6, 7).forEach { d ->
                            LiquidGlassPill("${d}d", targetDays == d, { targetDays = d })
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Timeline Duration", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 45, 60).forEach { m ->
                            LiquidGlassPill("${m}m", durationMinutes == m, { durationMinutes = m })
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Daily Reminder", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    LiquidGlassSwitch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        activeColor = glass.accent
                    )
                }
                if (reminderEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            DateTimeUtils.formatTime(reminderHour * 60 + reminderMinute, use24Hour),
                            style = MonoTypography.medium,
                            color = glass.accent
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LiquidGlassPill("-30m", false, {
                                val t = (reminderHour * 60 + reminderMinute + 1410) % 1440
                                reminderHour = t / 60; reminderMinute = t % 60
                            })
                            LiquidGlassPill("+30m", false, {
                                val t = (reminderHour * 60 + reminderMinute + 30) % 1440
                                reminderHour = t / 60; reminderMinute = t % 60
                            })
                        }
                    }
                }
                if (goals.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Link to Goal", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LiquidGlassPill("None", linkedGoalId == null, { linkedGoalId = null })
                            goals.forEach { g ->
                                LiquidGlassPill(g.title, linkedGoalId == g.id, { linkedGoalId = g.id })
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeTitle = title.trim().ifEmpty { "Daily Habit" }
                    val entity = (initial ?: HabitEntity(title = safeTitle)).copy(
                        title = safeTitle,
                        description = description.trim(),
                        category = category.name,
                        colorHex = category.colorLong,
                        targetDaysPerWeek = targetDays,
                        durationMinutes = durationMinutes,
                        reminderHour = if (reminderEnabled) reminderHour else null,
                        reminderMinute = if (reminderEnabled) reminderMinute else null,
                        linkedGoalId = linkedGoalId
                    )
                    onSave(entity)
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                modifier = Modifier.testTag("save_habit_button")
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
