package com.example.ui.screens.routines

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DateTimeUtils
import com.example.data.model.RoutineEntity
import com.example.data.model.RoutineStepEntity
import com.example.system.NotificationHelper
import com.example.ui.DevouementViewModel
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassFab
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.components.LiquidGlassTopBar
import com.example.ui.theme.ActivityCategory
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoTypography
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun RoutinesScreen(
    viewModel: DevouementViewModel,
    onOpenDrawer: () -> Unit,
    showDrawerButton: Boolean
) {
    val glass = LocalGlassPalette.current
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val allSteps by viewModel.routineSteps.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDateEpochDay.collectAsStateWithLifecycle()
    val use24Hour = prefs?.use24HourFormat ?: false

    var editingRoutine by remember { mutableStateOf<RoutineEntity?>(null) }
    var showRoutineDialog by remember { mutableStateOf(false) }
    var runningRoutine by remember { mutableStateOf<RoutineEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            LiquidGlassTopBar(
                title = "Routines",
                subtitle = "${routines.size} reusable blueprints",
                onOpenDrawer = onOpenDrawer,
                showDrawerButton = showDrawerButton
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (routines.isEmpty()) {
                    item {
                        EmptyGlassState(
                            icon = Icons.Rounded.PlayCircle,
                            title = "Craft your rituals",
                            subtitle = "Build multi-step routines, drag to reorder steps, run them with a live step-by-step timer, or insert directly into your Timeline.",
                            actionLabel = "Create Routine",
                            onAction = {
                                editingRoutine = null
                                showRoutineDialog = true
                            }
                        )
                    }
                } else {
                    items(routines, key = { it.id }) { routine ->
                        val steps = allSteps
                            .filter { it.routineId == routine.id }
                            .sortedBy { it.orderIndex }
                        RoutineGlassCard(
                            routine = routine,
                            steps = steps,
                            use24Hour = use24Hour,
                            onEdit = {
                                editingRoutine = routine
                                showRoutineDialog = true
                            },
                            onStart = { runningRoutine = routine },
                            onInsertIntoTimeline = {
                                viewModel.insertRoutineIntoTimeline(routine, selectedDate, routine.defaultStartMinute)
                            },
                            onAddStep = { title, mins ->
                                viewModel.saveRoutineStep(
                                    RoutineStepEntity(
                                        routineId = routine.id,
                                        title = title,
                                        durationMinutes = mins,
                                        orderIndex = steps.size
                                    )
                                )
                            },
                            onDeleteStep = { stepId -> viewModel.deleteRoutineStep(stepId) },
                            onReorderSteps = { reordered -> viewModel.reorderRoutineSteps(reordered) }
                        )
                    }
                }
            }
        }

        LiquidGlassFab(
            onClick = {
                editingRoutine = null
                showRoutineDialog = true
            },
            icon = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_add_item),
            label = "Routine",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("add_routine_fab")
        )
    }

    if (showRoutineDialog) {
        RoutineEditorDialog(
            initial = editingRoutine,
            use24Hour = use24Hour,
            onDismiss = { showRoutineDialog = false },
            onSave = {
                viewModel.saveRoutine(it)
                showRoutineDialog = false
            },
            onDelete = editingRoutine?.let { r ->
                {
                    viewModel.deleteRoutine(r.id)
                    showRoutineDialog = false
                }
            }
        )
    }

    runningRoutine?.let { routine ->
        val steps = allSteps.filter { it.routineId == routine.id }.sortedBy { it.orderIndex }
        RoutineRunnerDialog(
            routine = routine,
            steps = if (steps.isEmpty()) listOf(
                RoutineStepEntity(routineId = routine.id, title = routine.title, durationMinutes = 10)
            ) else steps,
            onClose = { runningRoutine = null },
            onFinished = {
                viewModel.showMessage("Completed routine \"${routine.title}\"")
                runningRoutine = null
            }
        )
    }
}

@Composable
private fun RoutineGlassCard(
    routine: RoutineEntity,
    steps: List<RoutineStepEntity>,
    use24Hour: Boolean,
    onEdit: () -> Unit,
    onStart: () -> Unit,
    onInsertIntoTimeline: () -> Unit,
    onAddStep: (String, Int) -> Unit,
    onDeleteStep: (Long) -> Unit,
    onReorderSteps: (List<RoutineStepEntity>) -> Unit
) {
    val glass = LocalGlassPalette.current
    val haptic = LocalHapticFeedback.current
    val color = Color(routine.colorHex)
    val totalMinutes = steps.sumOf { it.durationMinutes }

    var showAddStep by remember { mutableStateOf(false) }
    var stepTitle by remember { mutableStateOf("") }
    var stepDuration by remember { mutableIntStateOf(10) }

    LiquidGlassCard(onClick = onEdit, elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(routine.title, style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${steps.size} steps · ${DateTimeUtils.formatDuration(totalMinutes)} · Default ${DateTimeUtils.formatTime(routine.defaultStartMinute, use24Hour)}",
                    style = MonoTypography.small,
                    color = glass.textSecondary
                )
            }
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }

        if (steps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = glass.hairlineDivider)
            Spacer(modifier = Modifier.height(8.dp))

            steps.forEachIndexed { idx, step ->
                var dragAccum by remember(step.id) { mutableFloatStateOf(0f) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = "Drag to reorder step",
                        tint = glass.textTertiary,
                        modifier = Modifier
                            .size(28.dp)
                            .padding(end = 6.dp)
                            .pointerInput(steps, idx) {
                                detectVerticalDragGestures(
                                    onDragStart = { dragAccum = 0f },
                                    onVerticalDrag = { change, amount ->
                                        change.consume()
                                        dragAccum += amount
                                        if (dragAccum > 60f && idx < steps.lastIndex) {
                                            val mutable = steps.toMutableList()
                                            val item = mutable.removeAt(idx)
                                            mutable.add(idx + 1, item)
                                            onReorderSteps(mutable)
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            dragAccum = 0f
                                        } else if (dragAccum < -60f && idx > 0) {
                                            val mutable = steps.toMutableList()
                                            val item = mutable.removeAt(idx)
                                            mutable.add(idx - 1, item)
                                            onReorderSteps(mutable)
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            dragAccum = 0f
                                        }
                                    }
                                )
                            }
                    )

                    Text(
                        text = "${idx + 1}. ${step.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "${step.durationMinutes}m",
                        style = MonoTypography.small,
                        color = color,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )

                    if (idx > 0) {
                        IconButton(
                            onClick = {
                                val mutable = steps.toMutableList()
                                val item = mutable.removeAt(idx)
                                mutable.add(idx - 1, item)
                                onReorderSteps(mutable)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Rounded.KeyboardArrowUp,
                                stringResource(R.string.cd_reorder_up),
                                tint = glass.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (idx < steps.lastIndex) {
                        IconButton(
                            onClick = {
                                val mutable = steps.toMutableList()
                                val item = mutable.removeAt(idx)
                                mutable.add(idx + 1, item)
                                onReorderSteps(mutable)
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                stringResource(R.string.cd_reorder_down),
                                tint = glass.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { onDeleteStep(step.id) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            stringResource(R.string.cd_delete),
                            tint = glass.textTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (showAddStep) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = stepTitle,
                    onValueChange = { stepTitle = it },
                    placeholder = { Text("Step title (e.g., Cold shower, Meditation)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 10, 15, 20, 30).forEach { m ->
                            LiquidGlassPill("${m}m", stepDuration == m, { stepDuration = m })
                        }
                    }
                    LiquidGlassPill(
                        text = "Save",
                        selected = true,
                        onClick = {
                            if (stepTitle.isNotBlank()) {
                                onAddStep(stepTitle.trim(), stepDuration)
                                stepTitle = ""
                                showAddStep = false
                            }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassPill(
                text = "Start",
                selected = true,
                leadingIcon = Icons.Rounded.PlayArrow,
                onClick = onStart
            )
            LiquidGlassPill(
                text = "To Timeline",
                selected = false,
                leadingIcon = Icons.Rounded.Schedule,
                onClick = onInsertIntoTimeline
            )
            LiquidGlassPill(
                text = "+ Step",
                selected = false,
                onClick = { showAddStep = !showAddStep }
            )
        }
    }
}

@Composable
private fun RoutineEditorDialog(
    initial: RoutineEntity?,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
    onSave: (RoutineEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    val glass = LocalGlassPalette.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(ActivityCategory.fromName(initial?.category ?: "ROUTINE")) }
    var startMinute by remember { mutableIntStateOf(initial?.defaultStartMinute ?: 420) }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderEnabled ?: false) }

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
                Text(if (initial == null) "New Routine" else "Edit Routine", color = glass.textPrimary)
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
                    label = { Text("Routine name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("routine_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Purpose (optional)") },
                    maxLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Default Start", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                        Text(DateTimeUtils.formatTime(startMinute, use24Hour), style = MonoTypography.medium, color = glass.textPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LiquidGlassPill("-30m", false, { startMinute = (startMinute - 30).coerceAtLeast(0) })
                        LiquidGlassPill("+30m", false, { startMinute = (startMinute + 30).coerceAtMost(1380) })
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reminder on Timeline insert", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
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
                    val safeTitle = title.trim().ifEmpty { "Daily Routine" }
                    val entity = (initial ?: RoutineEntity(title = safeTitle)).copy(
                        title = safeTitle,
                        description = description.trim(),
                        category = category.name,
                        colorHex = category.colorLong,
                        defaultStartMinute = startMinute,
                        reminderEnabled = reminderEnabled
                    )
                    onSave(entity)
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                modifier = Modifier.testTag("save_routine_button")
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

@Composable
private fun RoutineRunnerDialog(
    routine: RoutineEntity,
    steps: List<RoutineStepEntity>,
    onClose: () -> Unit,
    onFinished: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val context = LocalContext.current
    var stepIndex by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(true) }
    val currentStep = steps[stepIndex.coerceIn(0, steps.lastIndex)]
    var totalSeconds by remember(stepIndex) { mutableIntStateOf((currentStep.durationMinutes * 60).coerceAtLeast(60)) }
    var remainingSeconds by remember(stepIndex) { mutableIntStateOf(totalSeconds) }

    LaunchedEffect(isRunning, stepIndex) {
        while (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        }
        if (remainingSeconds == 0 && isRunning) {
            NotificationHelper.triggerVibration(context, isAlarm = false)
            if (stepIndex < steps.lastIndex) {
                stepIndex++
            } else {
                onFinished()
            }
        }
    }

    val progress = if (totalSeconds > 0) 1f - (remainingSeconds.toFloat() / totalSeconds.toFloat()) else 1f
    val minutesText = String.format(Locale.getDefault(), "%02d:%02d", remainingSeconds / 60, remainingSeconds % 60)

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        LiquidGlassBackground(wallpaperAlpha = 0.4f) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(routine.title, style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
                        Text(
                            "Step ${stepIndex + 1} of ${steps.size}",
                            style = MonoTypography.small,
                            color = glass.accent
                        )
                    }
                    LiquidGlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close timer",
                        onClick = onClose
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.size(250.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 10.dp.toPx()
                            drawArc(
                                color = glass.subtleFill,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = glass.accent,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(minutesText, style = MonoTypography.hero, color = glass.textPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                currentStep.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    if (stepIndex < steps.lastIndex) {
                        Text(
                            text = "Up next: ${steps[stepIndex + 1].title} (${steps[stepIndex + 1].durationMinutes}m)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textTertiary
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassPill(
                        text = "+1m",
                        selected = false,
                        onClick = {
                            remainingSeconds += 60
                            totalSeconds += 60
                        }
                    )
                    Surface(
                        onClick = { isRunning = !isRunning },
                        shape = CircleShape,
                        color = glass.accent,
                        modifier = Modifier.size(68.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isRunning) "Pause" else "Resume",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    LiquidGlassPill(
                        text = if (stepIndex < steps.lastIndex) "Next" else "Finish",
                        selected = false,
                        leadingIcon = Icons.Rounded.SkipNext,
                        onClick = {
                            if (stepIndex < steps.lastIndex) stepIndex++ else onFinished()
                        }
                    )
                }
            }
        }
    }
}
