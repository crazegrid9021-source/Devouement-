package com.example.ui.screens.tasks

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
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DateTimeUtils
import com.example.data.model.GoalEntity
import com.example.data.model.MilestoneEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TaskPriority
import com.example.ui.DevouementViewModel
import com.example.ui.components.AppleSegmentedControl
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
fun TasksScreen(
    viewModel: DevouementViewModel,
    onOpenDrawer: () -> Unit,
    showDrawerButton: Boolean
) {
    val glass = LocalGlassPalette.current
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val milestones by viewModel.milestones.collectAsStateWithLifecycle()

    var filterMode by remember { mutableStateOf("Active") }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val today = remember { DateTimeUtils.todayEpochDay() }

    val filteredTasks = remember(tasks, filterMode) {
        when (filterMode) {
            "Active" -> tasks.filter { !it.isCompleted }
            "Completed" -> tasks.filter { it.isCompleted }
            else -> tasks
        }
    }

    val openCount = tasks.count { !it.isCompleted }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            LiquidGlassTopBar(
                title = "Tasks",
                subtitle = "$openCount open · ${tasks.size - openCount} completed",
                onOpenDrawer = onOpenDrawer,
                showDrawerButton = showDrawerButton
            )

            AppleSegmentedControl(
                items = listOf("Active", "Completed", "All"),
                selectedItem = filterMode,
                itemLabel = { it },
                onSelect = { filterMode = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filteredTasks.isEmpty()) {
                    item {
                        EmptyGlassState(
                            icon = Icons.Rounded.CheckCircle,
                            title = if (filterMode == "Completed") "No completed tasks yet" else "Your task list is clear",
                            subtitle = "Capture tasks with priorities, deadlines, goal links, and schedule them directly on your Timeline.",
                            actionLabel = "Add Task",
                            onAction = {
                                editingTask = null
                                showEditor = true
                            }
                        )
                    }
                } else {
                    items(filteredTasks, key = { it.id }) { task ->
                        val goalName = goals.firstOrNull { it.id == task.linkedGoalId }?.title
                        TaskGlassCard(
                            task = task,
                            today = today,
                            linkedGoalTitle = goalName,
                            onToggle = { viewModel.toggleTask(task) },
                            onEdit = {
                                editingTask = task
                                showEditor = true
                            },
                            onSchedule = {
                                val targetDay = task.dueDateEpochDay ?: today
                                val start = DateTimeUtils.snapMinutes(DateTimeUtils.currentMinuteOfDay() + 30, 30)
                                viewModel.scheduleTaskOnTimeline(task, targetDay, start)
                            }
                        )
                    }
                }
            }
        }

        LiquidGlassFab(
            onClick = {
                editingTask = null
                showEditor = true
            },
            icon = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_add_item),
            label = "Task",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("add_task_fab")
        )
    }

    if (showEditor) {
        TaskEditorDialog(
            initial = editingTask,
            goals = goals,
            milestones = milestones,
            today = today,
            onDismiss = { showEditor = false },
            onSave = {
                viewModel.saveTask(it)
                showEditor = false
            },
            onDelete = editingTask?.let { t ->
                {
                    viewModel.deleteTask(t.id)
                    showEditor = false
                }
            }
        )
    }
}

@Composable
private fun TaskGlassCard(
    task: TaskEntity,
    today: Long,
    linkedGoalTitle: String?,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onSchedule: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val priority = TaskPriority.fromLevel(task.priority)
    val priorityColor = when (priority) {
        TaskPriority.URGENT -> glass.danger
        TaskPriority.HIGH -> glass.warning
        TaskPriority.MEDIUM -> glass.accent
        TaskPriority.LOW -> glass.textTertiary
    }
    val isOverdue = !task.isCompleted && task.dueDateEpochDay != null && task.dueDateEpochDay < today

    LiquidGlassCard(onClick = onEdit, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.size(40.dp).testTag("task_check_${task.id}")
            ) {
                Icon(
                    imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                    contentDescription = stringResource(R.string.cd_complete),
                    tint = if (task.isCompleted) glass.positive else priorityColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (task.isCompleted) glass.textTertiary else glass.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(priorityColor.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(priority.label, style = MaterialTheme.typography.labelSmall, color = priorityColor)
                    }

                    Text(
                        text = DateTimeUtils.formatDuration(task.estimatedMinutes),
                        style = MonoTypography.small,
                        color = glass.textTertiary
                    )

                    task.dueDateEpochDay?.let { due ->
                        Text(
                            text = if (due == today) "Today" else DateTimeUtils.formatDateShort(due),
                            style = MonoTypography.small,
                            color = if (isOverdue) glass.danger else glass.textSecondary
                        )
                    }

                    if (linkedGoalTitle != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Flag, null, tint = glass.accent, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                linkedGoalTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (!task.isCompleted) {
                LiquidGlassPill(
                    text = "Plan",
                    selected = false,
                    leadingIcon = Icons.Rounded.Schedule,
                    onClick = onSchedule
                )
            }
        }
    }
}

@Composable
fun TaskEditorDialog(
    initial: TaskEntity?,
    goals: List<GoalEntity>,
    milestones: List<MilestoneEntity>,
    today: Long,
    defaultGoalId: Long? = null,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    val glass = LocalGlassPalette.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var priority by remember { mutableIntStateOf(initial?.priority ?: TaskPriority.MEDIUM.level) }
    var category by remember { mutableStateOf(ActivityCategory.fromName(initial?.category)) }
    var dueDate by remember { mutableStateOf<Long?>(initial?.dueDateEpochDay ?: today) }
    var estimatedMinutes by remember { mutableIntStateOf(initial?.estimatedMinutes ?: 45) }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderEnabled ?: false) }
    var linkedGoalId by remember { mutableStateOf(initial?.linkedGoalId ?: defaultGoalId) }
    var linkedMilestoneId by remember { mutableStateOf(initial?.linkedMilestoneId) }

    val availableMilestones = remember(milestones, linkedGoalId) {
        if (linkedGoalId == null) emptyList() else milestones.filter { it.goalId == linkedGoalId }
    }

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
                Text(if (initial == null) "New Task" else "Edit Task", color = glass.textPrimary)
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
                    label = { Text("Task title") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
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
                    Text("Priority", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TaskPriority.entries.forEach { p ->
                            LiquidGlassPill(p.label, priority == p.level, { priority = p.level })
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Deadline", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LiquidGlassPill("None", dueDate == null, { dueDate = null })
                        LiquidGlassPill("Today", dueDate == today, { dueDate = today })
                        LiquidGlassPill("Tomorrow", dueDate == today + 1, { dueDate = today + 1 })
                        LiquidGlassPill("+3 days", dueDate == today + 3, { dueDate = today + 3 })
                        LiquidGlassPill("+7 days", dueDate == today + 7, { dueDate = today + 7 })
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Estimated Duration", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 45, 60, 90, 120).forEach { m ->
                            LiquidGlassPill(DateTimeUtils.formatDuration(m), estimatedMinutes == m, { estimatedMinutes = m })
                        }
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
                if (goals.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Connect to Goal", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LiquidGlassPill("None", linkedGoalId == null, {
                                linkedGoalId = null
                                linkedMilestoneId = null
                            })
                            goals.forEach { g ->
                                LiquidGlassPill(g.title, linkedGoalId == g.id, {
                                    linkedGoalId = g.id
                                    linkedMilestoneId = null
                                })
                            }
                        }
                    }
                }
                if (availableMilestones.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Connect to Milestone", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LiquidGlassPill("None", linkedMilestoneId == null, { linkedMilestoneId = null })
                            availableMilestones.forEach { m ->
                                LiquidGlassPill(m.title, linkedMilestoneId == m.id, { linkedMilestoneId = m.id })
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Timeline Reminder", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    LiquidGlassSwitch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        activeColor = glass.accent
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeTitle = title.trim().ifEmpty { "Untitled Task" }
                    val entity = (initial ?: TaskEntity(title = safeTitle)).copy(
                        title = safeTitle,
                        notes = notes.trim(),
                        priority = priority,
                        category = category.name,
                        dueDateEpochDay = dueDate,
                        estimatedMinutes = estimatedMinutes,
                        reminderEnabled = reminderEnabled,
                        linkedGoalId = linkedGoalId,
                        linkedMilestoneId = linkedMilestoneId
                    )
                    onSave(entity)
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                modifier = Modifier.testTag("save_task_button")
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
