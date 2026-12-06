package com.example.ui.screens.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DateTimeUtils
import com.example.ui.DevouementViewModel
import com.example.ui.components.AppleSegmentedControl
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSectionHeader
import com.example.ui.components.LiquidGlassTopBar
import com.example.ui.theme.ActivityCategory
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoTypography
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    viewModel: DevouementViewModel,
    onOpenDrawer: () -> Unit,
    showDrawerButton: Boolean
) {
    val glass = LocalGlassPalette.current
    val activities by viewModel.activities.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val habitLogs by viewModel.habitLogs.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val milestones by viewModel.milestones.collectAsStateWithLifecycle()

    var range by remember { mutableStateOf("Weekly") }
    val today = remember { DateTimeUtils.todayEpochDay() }
    val daysCount = when (range) {
        "Daily" -> 1
        "Weekly" -> 7
        else -> 30
    }
    val dayRange = remember(today, daysCount) {
        ((daysCount - 1) downTo 0).map { today - it }
    }

    // Compute planned vs actual minutes per day across selected window
    val dailyTimeSeries = remember(activities, dayRange) {
        dayRange.map { day ->
            val matching = activities.filter { DateTimeUtils.matchesRecurrence(it, day) }
            val planned = matching.sumOf { it.durationMinutes }
            val actual = matching.sumOf {
                when {
                    it.actualMinutes != null -> it.actualMinutes
                    it.isCompleted -> it.durationMinutes
                    else -> 0
                }
            }
            Triple(day, planned, actual)
        }
    }

    val totalPlannedMin = dailyTimeSeries.sumOf { it.second }
    val totalActualMin = dailyTimeSeries.sumOf { it.third }
    val executionRatio = if (totalPlannedMin > 0) (totalActualMin * 100f / totalPlannedMin).roundToInt() else 0

    val taskCompleted = tasks.count { it.isCompleted }
    val taskRate = if (tasks.isEmpty()) 0 else (taskCompleted * 100 / tasks.size)

    val habitPossible = (habits.size * daysCount).coerceAtLeast(1)
    val habitDone = habitLogs.count { it.isCompleted && it.dateEpochDay in dayRange.first()..today }
    val habitConsistency = if (habits.isEmpty()) 0 else ((habitDone * 100f) / habitPossible).roundToInt().coerceIn(0, 100)

    val categoryMinutes = remember(activities, dayRange) {
        val map = mutableMapOf<ActivityCategory, Int>()
        dayRange.forEach { day ->
            activities.filter { DateTimeUtils.matchesRecurrence(it, day) }.forEach { act ->
                val cat = ActivityCategory.fromName(act.category)
                map[cat] = (map[cat] ?: 0) + act.durationMinutes
            }
        }
        map.entries.sortedByDescending { it.value }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LiquidGlassTopBar(
            title = "Analytics",
            subtitle = "$range performance overview",
            onOpenDrawer = onOpenDrawer,
            showDrawerButton = showDrawerButton
        )

        AppleSegmentedControl(
            items = listOf("Daily", "Weekly", "Monthly"),
            selectedItem = range,
            itemLabel = { it },
            onSelect = { range = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 2x2 KPI Summary Grid
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiGlassTile(
                        label = "Planned",
                        value = DateTimeUtils.formatDuration(totalPlannedMin),
                        sub = "Timeline blocks",
                        accent = glass.accent,
                        modifier = Modifier.weight(1f)
                    )
                    KpiGlassTile(
                        label = "Completed",
                        value = DateTimeUtils.formatDuration(totalActualMin),
                        sub = "$executionRatio% adherence",
                        accent = glass.positive,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiGlassTile(
                        label = "Habit Consistency",
                        value = "$habitConsistency%",
                        sub = "$habitDone check-ins",
                        accent = glass.accent,
                        modifier = Modifier.weight(1f)
                    )
                    KpiGlassTile(
                        label = "Tasks Done",
                        value = "$taskRate%",
                        sub = "$taskCompleted of ${tasks.size}",
                        accent = glass.warning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Planned vs Actual Chart
            item {
                LiquidGlassCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Planned vs Actual Time", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LegendDot("Planned", glass.accent.copy(alpha = 0.4f))
                            LegendDot("Actual", glass.accent)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    val chartSlice = if (dailyTimeSeries.size > 10) dailyTimeSeries.takeLast(10) else dailyTimeSeries
                    val maxVal = (chartSlice.maxOfOrNull { maxOf(it.second, it.third) } ?: 60).coerceAtLeast(60)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                    ) {
                        val count = chartSlice.size.coerceAtLeast(1)
                        val slotWidth = size.width / count
                        val barWidth = (slotWidth * 0.28f).coerceAtMost(24.dp.toPx())
                        val bottomY = size.height - 6.dp.toPx()

                        chartSlice.forEachIndexed { i, (_, planned, actual) ->
                            val centerX = slotWidth * i + slotWidth / 2f
                            val plannedH = (planned.toFloat() / maxVal) * (bottomY - 8.dp.toPx())
                            val actualH = (actual.toFloat() / maxVal) * (bottomY - 8.dp.toPx())

                            drawRoundRect(
                                color = glass.accent.copy(alpha = 0.28f),
                                topLeft = Offset(centerX - barWidth - 2.dp.toPx(), bottomY - plannedH),
                                size = Size(barWidth, plannedH.coerceAtLeast(4.dp.toPx())),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                            drawRoundRect(
                                color = glass.accent,
                                topLeft = Offset(centerX + 2.dp.toPx(), bottomY - actualH),
                                size = Size(barWidth, actualH.coerceAtLeast(4.dp.toPx())),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        chartSlice.forEach { (day, _, _) ->
                            Text(
                                text = DateTimeUtils.formatDayOfWeekShort(day).take(2),
                                style = MonoTypography.small,
                                color = glass.textTertiary
                            )
                        }
                    }
                }
            }

            // Category Time Breakdown Ring
            if (categoryMinutes.isNotEmpty()) {
                item {
                    LiquidGlassCard {
                        Text("Time by Category", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                        Spacer(modifier = Modifier.height(14.dp))
                        val sumAll = categoryMinutes.sumOf { it.value }.coerceAtLeast(1)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Canvas(modifier = Modifier.size(116.dp)) {
                                var startAngle = -90f
                                val stroke = 14.dp.toPx()
                                categoryMinutes.forEach { (cat, mins) ->
                                    val sweep = 360f * (mins.toFloat() / sumAll)
                                    drawArc(
                                        color = cat.color,
                                        startAngle = startAngle,
                                        sweepAngle = (sweep - 3f).coerceAtLeast(2f),
                                        useCenter = false,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                    startAngle += sweep
                                }
                            }
                            Spacer(modifier = Modifier.width(18.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                categoryMinutes.take(5).forEach { (cat, mins) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.size(8.dp).clip(CircleShape).background(cat.color))
                                            Spacer(Modifier.width(8.dp))
                                            Text(cat.displayName, style = MaterialTheme.typography.bodySmall, color = glass.textPrimary)
                                        }
                                        Text(DateTimeUtils.formatDuration(mins), style = MonoTypography.small, color = glass.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Goal Progress Overview
            if (goals.isNotEmpty()) {
                item { LiquidGlassSectionHeader(title = "Goal Progress") }
                item {
                    LiquidGlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            goals.forEach { goal ->
                                val pct = viewModel.repository.calculateGoalProgress(
                                    goal, milestones, tasks, habits, habitLogs
                                )
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(goal.title, style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                                        Text("${(pct * 100).roundToInt()}%", style = MonoTypography.small, color = Color(goal.colorHex))
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { pct },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                        color = Color(goal.colorHex),
                                        trackColor = glass.subtleFill,
                                        strokeCap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Habit Consistency Breakdown
            if (habits.isNotEmpty()) {
                item { LiquidGlassSectionHeader(title = "Habit Consistency") }
                item {
                    LiquidGlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            habits.forEach { habit ->
                                val count = habitLogs.count {
                                    it.habitId == habit.id && it.isCompleted && it.dateEpochDay in dayRange.first()..today
                                }
                                val rate = (count.toFloat() / daysCount.coerceAtLeast(1)).coerceIn(0f, 1f)
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(habit.title, style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                                        Text("$count/${daysCount}d", style = MonoTypography.small, color = glass.textSecondary)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { rate },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                        color = Color(habit.colorHex),
                                        trackColor = glass.subtleFill,
                                        strokeCap = StrokeCap.Round
                                    )
                                }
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
private fun KpiGlassTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    LiquidGlassCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
        Spacer(modifier = Modifier.height(6.dp))
        Text(value, style = MonoTypography.large, color = accent)
        Spacer(modifier = Modifier.height(2.dp))
        Text(sub, style = MaterialTheme.typography.bodySmall, color = glass.textSecondary)
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val glass = LocalGlassPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
    }
}
