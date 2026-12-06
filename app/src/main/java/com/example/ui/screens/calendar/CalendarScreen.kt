package com.example.ui.screens.calendar

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DateTimeUtils
import com.example.ui.DevouementViewModel
import com.example.ui.components.AppleSegmentedControl
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSectionHeader
import com.example.ui.components.LiquidGlassTopBar
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoTypography

@Composable
fun CalendarScreen(
    viewModel: DevouementViewModel,
    onOpenDrawer: () -> Unit,
    showDrawerButton: Boolean,
    onOpenDateInTimeline: (Long) -> Unit
) {
    val glass = LocalGlassPalette.current
    val selectedDate by viewModel.selectedDateEpochDay.collectAsStateWithLifecycle()
    val activities by viewModel.activities.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val habitLogs by viewModel.habitLogs.collectAsStateWithLifecycle()
    val countdowns by viewModel.countdowns.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val use24Hour = prefs?.use24HourFormat ?: false

    val today = remember { DateTimeUtils.todayEpochDay() }
    var viewMode by remember { mutableStateOf("Month") }

    val (initYear, initMonth) = remember(selectedDate) { DateTimeUtils.yearMonthOf(selectedDate) }
    var displayYear by remember { mutableIntStateOf(initYear) }
    var displayMonth by remember { mutableIntStateOf(initMonth) }

    val dayActivities = remember(activities, selectedDate) {
        activities.filter { DateTimeUtils.matchesRecurrence(it, selectedDate) }.sortedBy { it.startMinute }
    }
    val dayTasks = remember(tasks, selectedDate) {
        tasks.filter { it.dueDateEpochDay == selectedDate }
    }
    val dayHabitsCompleted = remember(habits, habitLogs, selectedDate) {
        val doneIds = habitLogs.filter { it.dateEpochDay == selectedDate && it.isCompleted }.map { it.habitId }.toSet()
        habits.filter { it.id in doneIds }
    }
    val dayCountdowns = remember(countdowns, selectedDate) {
        countdowns.filter { it.targetDateEpochDay == selectedDate }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LiquidGlassTopBar(
            title = "Calendar",
            subtitle = DateTimeUtils.formatMonthYear(displayYear, displayMonth),
            onOpenDrawer = onOpenDrawer,
            showDrawerButton = showDrawerButton
        )

        AppleSegmentedControl(
            items = listOf("Month", "Week", "Day"),
            selectedItem = viewMode,
            itemLabel = { it },
            onSelect = { viewMode = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (viewMode == "Month") {
                item {
                    MonthGridCard(
                        year = displayYear,
                        month = displayMonth,
                        selectedDate = selectedDate,
                        today = today,
                        hasMarkers = { epochDay ->
                            val hasAct = activities.any { DateTimeUtils.matchesRecurrence(it, epochDay) }
                            val hasTask = tasks.any { it.dueDateEpochDay == epochDay }
                            val hasEvent = countdowns.any { it.targetDateEpochDay == epochDay }
                            val hasHabit = habitLogs.any { it.dateEpochDay == epochDay && it.isCompleted }
                            Triple(hasAct, hasTask || hasEvent, hasHabit)
                        },
                        onPrevMonth = {
                            if (displayMonth == 0) {
                                displayMonth = 11; displayYear--
                            } else displayMonth--
                        },
                        onNextMonth = {
                            if (displayMonth == 11) {
                                displayMonth = 0; displayYear++
                            } else displayMonth++
                        },
                        onSelectDate = { day -> viewModel.selectDate(day) }
                    )
                }
            } else if (viewMode == "Week") {
                item {
                    val dow = DateTimeUtils.dayOfWeekIndex(selectedDate)
                    val weekStart = selectedDate - dow
                    LiquidGlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.selectDate(selectedDate - 7) }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.cd_previous), tint = glass.textSecondary)
                            }
                            Text(
                                "${DateTimeUtils.formatDateShort(weekStart)} – ${DateTimeUtils.formatDateShort(weekStart + 6)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary
                            )
                            IconButton(onClick = { viewModel.selectDate(selectedDate + 7) }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.cd_next), tint = glass.textSecondary)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            for (i in 0..6) {
                                val day = weekStart + i
                                val count = activities.count { DateTimeUtils.matchesRecurrence(it, day) } +
                                    tasks.count { it.dueDateEpochDay == day }
                                val isSelected = day == selectedDate
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSelected) glass.accent else glass.subtleFill)
                                        .clickable { viewModel.selectDate(day) }
                                        .padding(horizontal = 9.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        DateTimeUtils.formatDayOfWeekShort(day).take(2),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else glass.textTertiary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        DateTimeUtils.dayOfMonth(day).toString(),
                                        style = MonoTypography.medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else glass.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "${count}",
                                        style = MonoTypography.small,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else glass.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Selected Day Summary + Direct Open in Timeline CTA
            item {
                LiquidGlassCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = DateTimeUtils.formatDateFull(selectedDate),
                                style = MaterialTheme.typography.titleLarge,
                                color = glass.textPrimary
                            )
                            Text(
                                text = "${dayActivities.size} activities · ${dayTasks.size} tasks · ${dayHabitsCompleted.size} habits",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                        }
                        LiquidGlassPill(
                            text = "Open Timeline",
                            selected = true,
                            leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                            onClick = { onOpenDateInTimeline(selectedDate) },
                            modifier = Modifier.testTag("calendar_open_timeline_button")
                        )
                    }
                }
            }

            // Unified Aggregated Agenda (No record duplication)
            item {
                LiquidGlassSectionHeader(title = "Unified Day Overview")
            }

            if (dayActivities.isEmpty() && dayTasks.isEmpty() && dayHabitsCompleted.isEmpty() && dayCountdowns.isEmpty()) {
                item {
                    LiquidGlassCard {
                        Text(
                            text = "Nothing scheduled on ${DateTimeUtils.formatDateShort(selectedDate)} yet. Open the Timeline to block time for this day.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                    }
                }
            } else {
                item {
                    LiquidGlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            dayCountdowns.forEach { ev ->
                                CalendarAgendaRow(
                                    icon = Icons.Rounded.HourglassTop,
                                    tint = Color(ev.colorHex),
                                    title = ev.title,
                                    meta = "Countdown · ${DateTimeUtils.formatTime(ev.targetMinute, use24Hour)}"
                                )
                            }
                            dayActivities.forEach { act ->
                                CalendarAgendaRow(
                                    icon = Icons.Rounded.Schedule,
                                    tint = Color(act.colorHex),
                                    title = act.title,
                                    meta = "${DateTimeUtils.formatTime(act.startMinute, use24Hour)} · ${DateTimeUtils.formatDuration(act.durationMinutes)}"
                                )
                            }
                            dayTasks.forEach { task ->
                                CalendarAgendaRow(
                                    icon = Icons.Rounded.CheckCircle,
                                    tint = if (task.isCompleted) glass.positive else glass.warning,
                                    title = task.title,
                                    meta = if (task.isCompleted) "Task completed" else "Task deadline"
                                )
                            }
                            dayHabitsCompleted.forEach { habit ->
                                CalendarAgendaRow(
                                    icon = Icons.Rounded.Loop,
                                    tint = Color(habit.colorHex),
                                    title = habit.title,
                                    meta = "Habit completed"
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
private fun CalendarAgendaRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    meta: String
) {
    val glass = LocalGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
            Text(meta, style = MonoTypography.small, color = glass.textSecondary)
        }
    }
}

@Composable
private fun MonthGridCard(
    year: Int,
    month: Int,
    selectedDate: Long,
    today: Long,
    hasMarkers: (Long) -> Triple<Boolean, Boolean, Boolean>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (Long) -> Unit
) {
    val glass = LocalGlassPalette.current
    val firstDayEpoch = DateTimeUtils.toEpochDay(year, month, 1)
    val startOffset = DateTimeUtils.dayOfWeekIndex(firstDayEpoch) // 0=Mon..6=Sun
    val daysCount = DateTimeUtils.daysInMonth(year, month)
    val totalCells = ((startOffset + daysCount + 6) / 7) * 7
    val headers = listOf("M", "T", "W", "T", "F", "S", "S")

    LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevMonth) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.cd_previous), tint = glass.textPrimary)
            }
            Text(
                text = DateTimeUtils.formatMonthYear(year, month),
                style = MaterialTheme.typography.titleLarge,
                color = glass.textPrimary
            )
            IconButton(onClick = onNextMonth) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.cd_next), tint = glass.textPrimary)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            headers.forEach { h ->
                Text(
                    text = h,
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        for (row in 0 until (totalCells / 7)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (col in 0..6) {
                    val idx = row * 7 + col
                    val dayNum = idx - startOffset + 1
                    if (dayNum in 1..daysCount) {
                        val epochDay = firstDayEpoch + (dayNum - 1)
                        val isSelected = epochDay == selectedDate
                        val isToday = epochDay == today
                        val (hasAct, hasTask, hasHabit) = hasMarkers(epochDay)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isSelected -> glass.accent
                                        isToday -> glass.accentSoft
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { onSelectDate(epochDay) }
                                .padding(vertical = 7.dp)
                        ) {
                            Text(
                                text = dayNum.toString(),
                                style = MonoTypography.small,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    isToday -> glass.accent
                                    else -> glass.textPrimary
                                }
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (hasAct) DotIndicator(if (isSelected) MaterialTheme.colorScheme.onPrimary else glass.accent)
                                if (hasTask) DotIndicator(if (isSelected) MaterialTheme.colorScheme.onPrimary else glass.warning)
                                if (hasHabit) DotIndicator(if (isSelected) MaterialTheme.colorScheme.onPrimary else glass.positive)
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DotIndicator(color: Color) {
    Box(
        modifier = Modifier
            .size(4.dp)
            .clip(CircleShape)
            .background(color)
    )
}
