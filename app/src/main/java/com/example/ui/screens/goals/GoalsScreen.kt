package com.example.ui.screens.goals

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DateTimeUtils
import com.example.data.model.GoalEntity
import com.example.data.model.GoalHorizon
import com.example.data.model.MilestoneEntity
import com.example.ui.DevouementViewModel
import com.example.ui.components.AppleSegmentedControl
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassFab
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassTopBar
import com.example.ui.screens.tasks.TaskEditorDialog
import com.example.ui.theme.ActivityCategory
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoTypography
import kotlin.math.roundToInt

@Composable
fun GoalsScreen(
    viewModel: DevouementViewModel,
    onOpenDrawer: () -> Unit,
    showDrawerButton: Boolean
) {
    val glass = LocalGlassPalette.current
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val milestones by viewModel.milestones.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val habitLogs by viewModel.habitLogs.collectAsStateWithLifecycle()

    var horizonFilter by remember { mutableStateOf("ALL") }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var showGoalEditor by remember { mutableStateOf(false) }
    var addTaskForGoalId by remember { mutableStateOf<Long?>(null) }
    val today = remember { DateTimeUtils.todayEpochDay() }

    val filteredGoals = remember(goals, horizonFilter) {
        when (horizonFilter) {
            GoalHorizon.SHORT_TERM -> goals.filter { it.horizon == GoalHorizon.SHORT_TERM }
            GoalHorizon.LONG_TERM -> goals.filter { it.horizon == GoalHorizon.LONG_TERM }
            else -> goals
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            LiquidGlassTopBar(
                title = "Goals",
                subtitle = "${goals.count { !it.isCompleted }} active · ${goals.count { it.isCompleted }} achieved",
                onOpenDrawer = onOpenDrawer,
                showDrawerButton = showDrawerButton
            )

            AppleSegmentedControl(
                items = listOf("ALL", GoalHorizon.SHORT_TERM, GoalHorizon.LONG_TERM),
                selectedItem = horizonFilter,
                itemLabel = {
                    when (it) {
                        GoalHorizon.SHORT_TERM -> "Short-Term"
                        GoalHorizon.LONG_TERM -> "Long-Term"
                        else -> "All"
                    }
                },
                onSelect = { horizonFilter = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredGoals.isEmpty()) {
                    item {
                        EmptyGlassState(
                            icon = Icons.Rounded.Flag,
                            title = "Define your direction",
                            subtitle = "Break short-term and long-term goals into milestones, then connect tasks and habits to track automatic progress.",
                            actionLabel = "Create Goal",
                            onAction = {
                                editingGoal = null
                                showGoalEditor = true
                            }
                        )
                    }
                } else {
                    items(filteredGoals, key = { it.id }) { goal ->
                        val goalMilestones = milestones.filter { it.goalId == goal.id }
                        val goalTasks = tasks.filter { it.linkedGoalId == goal.id }
                        val goalHabits = habits.filter { it.linkedGoalId == goal.id }
                        val progress = viewModel.repository.calculateGoalProgress(
                            goal = goal,
                            milestones = milestones,
                            tasks = tasks,
                            habits = habits,
                            habitLogs = habitLogs
                        )
                        GoalGlassCard(
                            goal = goal,
                            milestones = goalMilestones,
                            linkedTasksCount = goalTasks.size,
                            completedTasksCount = goalTasks.count { it.isCompleted },
                            linkedHabitsCount = goalHabits.size,
                            progress = progress,
                            onEdit = {
                                editingGoal = goal
                                showGoalEditor = true
                            },
                            onAddMilestone = { title ->
                                viewModel.saveMilestone(
                                    MilestoneEntity(
                                        goalId = goal.id,
                                        title = title,
                                        orderIndex = goalMilestones.size
                                    )
                                )
                            },
                            onToggleMilestone = { m ->
                                viewModel.saveMilestone(m.copy(isCompleted = !m.isCompleted))
                            },
                            onDeleteMilestone = { m -> viewModel.deleteMilestone(m.id) },
                            onAddLinkedTask = { addTaskForGoalId = goal.id }
                        )
                    }
                }
            }
        }

        LiquidGlassFab(
            onClick = {
                editingGoal = null
                showGoalEditor = true
            },
            icon = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_add_item),
            label = "Goal",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("add_goal_fab")
        )
    }

    if (showGoalEditor) {
        GoalEditorDialog(
            initial = editingGoal,
            today = today,
            onDismiss = { showGoalEditor = false },
            onSave = {
                viewModel.saveGoal(it)
                showGoalEditor = false
            },
            onDelete = editingGoal?.let { g ->
                {
                    viewModel.deleteGoal(g.id)
                    showGoalEditor = false
                }
            }
        )
    }

    if (addTaskForGoalId != null) {
        TaskEditorDialog(
            initial = null,
            goals = goals,
            milestones = milestones,
            today = today,
            defaultGoalId = addTaskForGoalId,
            onDismiss = { addTaskForGoalId = null },
            onSave = {
                viewModel.saveTask(it)
                addTaskForGoalId = null
            },
            onDelete = null
        )
    }
}

@Composable
private fun GoalGlassCard(
    goal: GoalEntity,
    milestones: List<MilestoneEntity>,
    linkedTasksCount: Int,
    completedTasksCount: Int,
    linkedHabitsCount: Int,
    progress: Float,
    onEdit: () -> Unit,
    onAddMilestone: (String) -> Unit,
    onToggleMilestone: (MilestoneEntity) -> Unit,
    onDeleteMilestone: (MilestoneEntity) -> Unit,
    onAddLinkedTask: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val color = Color(goal.colorHex)
    var newMilestoneText by remember { mutableStateOf("") }
    var showAddMilestone by remember { mutableStateOf(false) }

    LiquidGlassCard(onClick = onEdit, elevated = !goal.isCompleted) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(color.copy(alpha = 0.18f))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (goal.horizon == GoalHorizon.SHORT_TERM) "Short-Term" else "Long-Term",
                            style = MaterialTheme.typography.labelSmall,
                            color = color
                        )
                    }
                    goal.targetDateEpochDay?.let { target ->
                        Text(
                            text = "Target ${DateTimeUtils.formatDateMedium(target)}",
                            style = MonoTypography.small,
                            color = glass.textTertiary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(goal.title, style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
                if (goal.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(goal.description, style = MaterialTheme.typography.bodySmall, color = glass.textSecondary)
                }
            }

            Text(
                text = "${(progress * 100).roundToInt()}%",
                style = MonoTypography.large,
                color = color
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
            color = color,
            trackColor = glass.subtleFill,
            strokeCap = StrokeCap.Round
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Connected module metrics
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, null, tint = glass.textTertiary, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("$completedTasksCount/$linkedTasksCount tasks", style = MonoTypography.small, color = glass.textSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Loop, null, tint = glass.textTertiary, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("$linkedHabitsCount habits", style = MonoTypography.small, color = glass.textSecondary)
            }
        }

        if (milestones.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = glass.hairlineDivider)
            Spacer(modifier = Modifier.height(8.dp))
            milestones.forEach { m ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onToggleMilestone(m) }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (m.isCompleted) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                            contentDescription = stringResource(R.string.cd_complete),
                            tint = if (m.isCompleted) glass.positive else glass.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = m.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = if (m.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (m.isCompleted) glass.textTertiary else glass.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onDeleteMilestone(m) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete),
                            tint = glass.textTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (showAddMilestone) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newMilestoneText,
                    onValueChange = { newMilestoneText = it },
                    placeholder = { Text("New milestone") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassPill(
                    text = "Add",
                    selected = true,
                    onClick = {
                        if (newMilestoneText.isNotBlank()) {
                            onAddMilestone(newMilestoneText.trim())
                            newMilestoneText = ""
                            showAddMilestone = false
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiquidGlassPill(
                text = "+ Milestone",
                selected = false,
                onClick = { showAddMilestone = !showAddMilestone }
            )
            LiquidGlassPill(
                text = "+ Linked Task",
                selected = false,
                onClick = onAddLinkedTask
            )
        }
    }
}

@Composable
private fun GoalEditorDialog(
    initial: GoalEntity?,
    today: Long,
    onDismiss: () -> Unit,
    onSave: (GoalEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    val glass = LocalGlassPalette.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var horizon by remember { mutableStateOf(initial?.horizon ?: GoalHorizon.SHORT_TERM) }
    var category by remember { mutableStateOf(ActivityCategory.fromName(initial?.category ?: "LEARNING")) }
    var targetDate by remember { mutableStateOf(initial?.targetDateEpochDay ?: (today + 30)) }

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
                Text(if (initial == null) "New Goal" else "Edit Goal", color = glass.textPrimary)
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
                    label = { Text("Goal title") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("goal_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Why this matters") },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Horizon", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidGlassPill("Short-Term", horizon == GoalHorizon.SHORT_TERM, { horizon = GoalHorizon.SHORT_TERM })
                        LiquidGlassPill("Long-Term", horizon == GoalHorizon.LONG_TERM, { horizon = GoalHorizon.LONG_TERM })
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Target Window", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LiquidGlassPill("14d", targetDate == today + 14, { targetDate = today + 14 })
                        LiquidGlassPill("30d", targetDate == today + 30, { targetDate = today + 30 })
                        LiquidGlassPill("90d", targetDate == today + 90, { targetDate = today + 90 })
                        LiquidGlassPill("6m", targetDate == today + 180, { targetDate = today + 180 })
                        LiquidGlassPill("1y", targetDate == today + 365, { targetDate = today + 365 })
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Category", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ActivityCategory.entries.forEach { cat ->
                            LiquidGlassPill(cat.displayName, category == cat, { category = cat }, accentOverride = cat.color)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeTitle = title.trim().ifEmpty { "Personal Goal" }
                    val entity = (initial ?: GoalEntity(title = safeTitle)).copy(
                        title = safeTitle,
                        description = description.trim(),
                        horizon = horizon,
                        category = category.name,
                        colorHex = category.colorLong,
                        targetDateEpochDay = targetDate
                    )
                    onSave(entity)
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                modifier = Modifier.testTag("save_goal_button")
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
