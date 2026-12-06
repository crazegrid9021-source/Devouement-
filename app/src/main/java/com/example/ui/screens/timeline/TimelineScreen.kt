package com.example.ui.screens.timeline

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DateTimeUtils
import com.example.data.model.GoalEntity
import com.example.data.model.RecurrenceRule
import com.example.data.model.RoutineEntity
import com.example.data.model.TimelineActivityEntity
import com.example.ui.DevouementViewModel
import com.example.ui.components.AppleSegmentedControl
import com.example.ui.components.AppleSheetDialog
import com.example.ui.components.LiquidGlassFab
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassTopBar
import com.example.ui.theme.ActivityCategory
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoTypography
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val HOUR_HEIGHT = 82.dp
private const val TOTAL_HOURS = 24
private const val MINUTES_IN_DAY = 1440

@Composable
fun TimelineScreen(
    viewModel: DevouementViewModel,
    onOpenDrawer: () -> Unit,
    showDrawerButton: Boolean
) {
    val glass = LocalGlassPalette.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDateEpochDay.collectAsStateWithLifecycle()
    val allActivities by viewModel.activities.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()

    val snapMinutes = prefs?.snapIntervalMinutes ?: 30
    val use24Hour = prefs?.use24HourFormat ?: false
    val today = remember { DateTimeUtils.todayEpochDay() }

    val dayActivities = remember(allActivities, selectedDate) {
        allActivities
            .filter { DateTimeUtils.matchesRecurrence(it, selectedDate) }
            .sortedBy { it.startMinute }
    }

    var currentMinute by remember { mutableIntStateOf(DateTimeUtils.currentMinuteOfDay()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentMinute = DateTimeUtils.currentMinuteOfDay()
            delay(30_000L)
        }
    }

    val scrollState = rememberScrollState()
    val hourHeightPx = with(density) { HOUR_HEIGHT.toPx() }
    val minutePx = hourHeightPx / 60f

    // Disable parent timeline scroll while actively dragging or resizing an activity bar
    var isDraggingAnyBlock by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val targetHour = ((DateTimeUtils.currentMinuteOfDay() / 60) - 1).coerceIn(6, 19)
        scrollState.scrollTo((targetHour * hourHeightPx).roundToInt())
    }

    var editingActivity by remember { mutableStateOf<TimelineActivityEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var prefillStartMinute by remember { mutableIntStateOf(540) }
    var showInsertRoutineDialog by remember { mutableStateOf(false) }

    val plannedMinutes = remember(dayActivities) { dayActivities.sumOf { it.durationMinutes } }
    val completedCount = remember(dayActivities) { dayActivities.count { it.isCompleted } }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            LiquidGlassTopBar(
                title = DateTimeUtils.formatDateFull(selectedDate),
                subtitle = if (dayActivities.isEmpty()) {
                    "Tap any time slot to schedule"
                } else {
                    "${DateTimeUtils.formatDuration(plannedMinutes)} planned · $completedCount/${dayActivities.size} done"
                },
                onOpenDrawer = onOpenDrawer,
                showDrawerButton = showDrawerButton,
                actions = {
                    if (selectedDate != today) {
                        LiquidGlassIconButton(
                            icon = Icons.Rounded.Today,
                            contentDescription = "Jump to today",
                            onClick = { viewModel.selectDate(today) },
                            tint = glass.accent
                        )
                    }
                    if (routines.isNotEmpty()) {
                        LiquidGlassIconButton(
                            icon = Icons.Rounded.PlayCircleOutline,
                            contentDescription = "Insert routine into timeline",
                            onClick = { showInsertRoutineDialog = true }
                        )
                    }
                }
            )

            // Minimal Apple Calendar Week Strip
            AppleWeekDateStrip(
                selectedDate = selectedDate,
                today = today,
                hasActivityOnDay = { day ->
                    allActivities.any { DateTimeUtils.matchesRecurrence(it, day) }
                },
                onSelectDate = { viewModel.selectDate(it) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Quiet Snap Segmented Control row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AppleSegmentedControl(
                    items = listOf(15, 30, 60),
                    selectedItem = snapMinutes,
                    itemLabel = { "${it}m" },
                    onSelect = { viewModel.setSnapInterval(it) },
                    itemTestTag = { "snap_${it}_pill" },
                    modifier = Modifier.width(184.dp)
                )

                Text(
                    text = if (isDraggingAnyBlock) "Drop to set time" else "Drag bar or edge",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isDraggingAnyBlock) glass.accent else glass.textTertiary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = glass.hairlineDivider)

            // 24-Hour Interactive Vertical Timeline Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(state = scrollState, enabled = !isDraggingAnyBlock)
                    .padding(bottom = 172.dp)
            ) {
                val totalHeight = HOUR_HEIGHT * TOTAL_HOURS

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(totalHeight)
                        .pointerInput(snapMinutes, selectedDate) {
                            detectTapGestures { offset ->
                                val rawMin = (offset.y / minutePx).roundToInt()
                                prefillStartMinute = DateTimeUtils.snapMinutes(rawMin, snapMinutes)
                                editingActivity = null
                                showCreateDialog = true
                            }
                        }
                ) {
                    // Ultra-clean Apple Calendar 24-hour & 30-minute division lines
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 62.dp, end = 16.dp)
                    ) {
                        val hourLineColor = glass.hairlineDivider
                        val halfHourColor = glass.hairlineDivider.copy(alpha = glass.hairlineDivider.alpha * 0.5f)
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 8f), 0f)

                        for (hour in 0..TOTAL_HOURS) {
                            val y = hour * hourHeightPx
                            drawLine(
                                color = hourLineColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 0.6.dp.toPx()
                            )
                            if (hour < TOTAL_HOURS) {
                                val halfY = y + hourHeightPx / 2f
                                drawLine(
                                    color = halfHourColor,
                                    start = Offset(0f, halfY),
                                    end = Offset(size.width, halfY),
                                    strokeWidth = 0.5.dp.toPx(),
                                    pathEffect = dashEffect
                                )
                            }
                        }
                    }

                    // Crisp quiet hour timestamps
                    for (hour in 0 until TOTAL_HOURS) {
                        Text(
                            text = DateTimeUtils.formatHourLabel(hour, use24Hour),
                            style = MonoTypography.small.copy(fontSize = 10.5.sp),
                            color = glass.textTertiary,
                            modifier = Modifier
                                .offset { IntOffset(0, (hour * hourHeightPx - 12f).roundToInt().coerceAtLeast(0)) }
                                .width(58.dp)
                                .padding(start = 12.dp)
                        )
                    }

                    // Activity bars with rock-solid screen-space drag-to-move and edge drag-to-resize
                    dayActivities.forEach { activity ->
                        key(activity.id) {
                            TimelineActivityBar(
                                activity = activity,
                                minutePx = minutePx,
                                snapMinutes = snapMinutes,
                                use24Hour = use24Hour,
                                onDragStateChange = { dragging -> isDraggingAnyBlock = dragging },
                                onTap = {
                                    editingActivity = activity
                                    showCreateDialog = true
                                },
                                onToggleComplete = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.toggleActivityCompletion(activity, selectedDate)
                                },
                                onCommitSchedule = { newStart, newDuration ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.saveActivity(
                                        activity.copy(
                                            startMinute = newStart,
                                            durationMinutes = newDuration
                                        )
                                    )
                                }
                            )
                        }
                    }

                    // Refined Apple-style Current-Time Indicator
                    if (selectedDate == today) {
                        val indicatorY = (currentMinute * minutePx).roundToInt()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset { IntOffset(0, indicatorY - 8) }
                                .padding(start = 52.dp, end = 12.dp)
                                .zIndex(20f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(glass.danger)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.5.dp)
                                    .background(glass.danger)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = glass.danger
                            ) {
                                Text(
                                    text = DateTimeUtils.formatTime(currentMinute, use24Hour),
                                    style = MonoTypography.small.copy(fontSize = 10.sp),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Minimal circular Liquid Glass + button
        LiquidGlassFab(
            onClick = {
                prefillStartMinute = DateTimeUtils.snapMinutes(DateTimeUtils.currentMinuteOfDay(), snapMinutes)
                editingActivity = null
                showCreateDialog = true
            },
            icon = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_add_item),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("add_activity_fab")
        )
    }

    if (showCreateDialog) {
        ActivityEditorSheet(
            initialActivity = editingActivity,
            defaultDateEpochDay = selectedDate,
            defaultStartMinute = prefillStartMinute,
            snapMinutes = snapMinutes,
            use24Hour = use24Hour,
            goals = goals,
            onDismiss = { showCreateDialog = false },
            onSave = { updated ->
                viewModel.saveActivity(updated)
                showCreateDialog = false
            },
            onDelete = editingActivity?.let { act ->
                {
                    viewModel.deleteActivity(act.id)
                    showCreateDialog = false
                }
            }
        )
    }

    if (showInsertRoutineDialog) {
        InsertRoutinePickerSheet(
            routines = routines,
            selectedDate = selectedDate,
            use24Hour = use24Hour,
            onDismiss = { showInsertRoutineDialog = false },
            onInsert = { routine, startMin ->
                viewModel.insertRoutineIntoTimeline(routine, selectedDate, startMin)
                showInsertRoutineDialog = false
            }
        )
    }
}

@Composable
private fun AppleWeekDateStrip(
    selectedDate: Long,
    today: Long,
    hasActivityOnDay: (Long) -> Boolean,
    onSelectDate: (Long) -> Unit
) {
    val glass = LocalGlassPalette.current
    val dow = DateTimeUtils.dayOfWeekIndex(selectedDate)
    val weekStart = selectedDate - dow

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { onSelectDate(selectedDate - 7) },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.cd_previous),
                tint = glass.textTertiary,
                modifier = Modifier.size(20.dp)
            )
        }

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            for (offset in 0..6) {
                val day = weekStart + offset
                val isSelected = day == selectedDate
                val isToday = day == today
                val hasDot = hasActivityOnDay(day)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectDate(day) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = DateTimeUtils.formatDayOfWeekShort(day).take(1),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = if (isToday) glass.accent else glass.textTertiary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSelected -> glass.accent
                                    isToday -> glass.accentSoft
                                    else -> Color.Transparent
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = DateTimeUtils.dayOfMonth(day).toString(),
                            style = MonoTypography.medium.copy(
                                fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                isToday -> glass.accent
                                else -> glass.textPrimary
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (hasDot) glass.accent.copy(alpha = 0.7f) else Color.Transparent)
                    )
                }
            }
        }

        IconButton(
            onClick = { onSelectDate(selectedDate + 7) },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cd_next),
                tint = glass.textTertiary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun TimelineActivityBar(
    activity: TimelineActivityEntity,
    minutePx: Float,
    snapMinutes: Int,
    use24Hour: Boolean,
    onDragStateChange: (Boolean) -> Unit,
    onTap: () -> Unit,
    onToggleComplete: () -> Unit,
    onCommitSchedule: (startMinute: Int, durationMinutes: Int) -> Unit
) {
    val glass = LocalGlassPalette.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    // Live mutable states so pointerInput closures ALWAYS read fresh values (no stale captures)
    var dragMode by remember { mutableIntStateOf(0) } // 0=idle, 1=move, 2=resizeTop, 3=resizeBottom
    var liveStart by remember { mutableIntStateOf(activity.startMinute) }
    var liveDuration by remember { mutableIntStateOf(activity.durationMinutes) }

    // Sync from Room whenever not actively dragging
    LaunchedEffect(activity.startMinute, activity.durationMinutes) {
        if (dragMode == 0) {
            liveStart = activity.startMinute
            liveDuration = activity.durationMinutes
        }
    }

    val latestActivity by rememberUpdatedState(activity)
    val latestSnap by rememberUpdatedState(snapMinutes)
    val latestOnCommit by rememberUpdatedState(onCommitSchedule)
    val latestOnDragState by rememberUpdatedState(onDragStateChange)

    var barCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val topOffsetPx = (liveStart * minutePx).roundToInt()
    val heightDp = with(density) { (liveDuration * minutePx).coerceAtLeast(38f).toDp() }
    val accentColor = Color(activity.colorHex)
    val isDragging = dragMode != 0

    val baseBg = if (glass.isDark) Color(0xD918181D) else Color(0xF0FFFFFF)
    val tintBg = accentColor.copy(
        alpha = when {
            isDragging -> if (glass.isDark) 0.28f else 0.18f
            activity.isCompleted -> if (glass.isDark) 0.08f else 0.06f
            else -> if (glass.isDark) 0.15f else 0.10f
        }
    )
    val borderColor = if (isDragging) accentColor else accentColor.copy(alpha = if (glass.isDark) 0.34f else 0.28f)
    val shape = RoundedCornerShape(14.dp)

    val endMinute = (liveStart + liveDuration).coerceAtMost(MINUTES_IN_DAY - 1)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 66.dp, end = 16.dp)
            .offset { IntOffset(0, topOffsetPx) }
            .height(heightDp)
            .zIndex(if (isDragging) 30f else 5f)
            .onGloballyPositioned { barCoords = it }
            .shadow(
                elevation = if (isDragging) 12.dp else 0.dp,
                shape = shape,
                ambientColor = glass.shadowColor,
                spotColor = accentColor.copy(alpha = 0.25f)
            )
            .clip(shape)
            .background(baseBg)
            .background(tintBg)
            .border(width = if (isDragging) 1.25.dp else 0.6.dp, color = borderColor, shape = shape)
            .testTag("timeline_bar_${activity.id}")
    ) {
        // Minimal Apple-style 3.5dp vertical category accent pill on left edge
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 5.dp, top = 6.dp, bottom = 6.dp)
                .width(3.5.dp)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(accentColor)
        )

        // Main draggable body (move vertically in screen coordinates) + tap to edit
        Row(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(activity.id) {
                    var originStart = 0
                    var originDuration = 0
                    var accumDy = 0f
                    var lastScreenY = Float.NaN

                    detectVerticalDragGestures(
                        onDragStart = { startOffset ->
                            originStart = latestActivity.startMinute
                            originDuration = latestActivity.durationMinutes
                            accumDy = 0f
                            lastScreenY = barCoords?.localToWindow(startOffset)?.y ?: Float.NaN
                            dragMode = 1
                            latestOnDragState(true)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val c = barCoords
                            val stepDy = if (c != null && !lastScreenY.isNaN()) {
                                val currentY = c.localToWindow(change.position).y
                                val delta = currentY - lastScreenY
                                lastScreenY = currentY
                                delta
                            } else {
                                dragAmount
                            }
                            accumDy += stepDy
                            val deltaMin = (accumDy / minutePx).roundToInt()
                            val snap = latestSnap.coerceAtLeast(5)
                            val rawStart = (originStart + deltaMin).coerceIn(0, MINUTES_IN_DAY - originDuration)
                            val snappedStart = DateTimeUtils.snapMinutes(rawStart, snap)
                                .coerceIn(0, MINUTES_IN_DAY - originDuration)
                            if (snappedStart != liveStart) {
                                liveStart = snappedStart
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = {
                            val committedStart = liveStart
                            val committedDur = liveDuration
                            dragMode = 0
                            latestOnDragState(false)
                            if (committedStart != latestActivity.startMinute || committedDur != latestActivity.durationMinutes) {
                                latestOnCommit(committedStart, committedDur)
                            }
                        },
                        onDragCancel = {
                            liveStart = latestActivity.startMinute
                            liveDuration = latestActivity.durationMinutes
                            dragMode = 0
                            latestOnDragState(false)
                        }
                    )
                }
                .clickable(onClick = onTap)
                .padding(start = 15.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = activity.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (activity.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (activity.isCompleted) glass.textSecondary else glass.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (activity.recurrenceRule != RecurrenceRule.NONE) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = "Recurring",
                            tint = accentColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    if (activity.reminderMinutesBefore != null) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = "Reminder set",
                            tint = accentColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                if (heightDp >= 40.dp) {
                    Text(
                        text = "${DateTimeUtils.formatTime(liveStart, use24Hour)} – ${DateTimeUtils.formatTime(endMinute, use24Hour)} · ${DateTimeUtils.formatDuration(liveDuration)}",
                        style = MonoTypography.small.copy(fontSize = 11.sp),
                        color = if (isDragging) accentColor else glass.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (heightDp >= 78.dp && activity.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = activity.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textTertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (activity.isCompleted) Icons.Rounded.CheckCircle else Icons.Outlined.Circle,
                    contentDescription = stringResource(R.string.cd_complete),
                    tint = if (activity.isCompleted) glass.positive else glass.textTertiary.copy(alpha = 0.7f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        // Floating live time badge while dragging or resizing
        AnimatedVisibility(
            visible = isDragging,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 4.dp, end = 42.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = accentColor
            ) {
                Text(
                    text = DateTimeUtils.formatTime(liveStart, use24Hour),
                    style = MonoTypography.small.copy(fontSize = 10.sp),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        // Top Edge Resize Handle (screen-space tracking)
        var topHandleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(0.55f)
                .height(16.dp)
                .onGloballyPositioned { topHandleCoords = it }
                .pointerInput(activity.id) {
                    var originStart = 0
                    var originDuration = 0
                    var accumDy = 0f
                    var lastScreenY = Float.NaN

                    detectVerticalDragGestures(
                        onDragStart = { startOffset ->
                            originStart = latestActivity.startMinute
                            originDuration = latestActivity.durationMinutes
                            accumDy = 0f
                            lastScreenY = topHandleCoords?.localToWindow(startOffset)?.y ?: Float.NaN
                            dragMode = 2
                            latestOnDragState(true)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val c = topHandleCoords
                            val stepDy = if (c != null && !lastScreenY.isNaN()) {
                                val currentY = c.localToWindow(change.position).y
                                val delta = currentY - lastScreenY
                                lastScreenY = currentY
                                delta
                            } else {
                                dragAmount
                            }
                            accumDy += stepDy
                            val deltaMin = (accumDy / minutePx).roundToInt()
                            val snap = latestSnap.coerceAtLeast(15)
                            val endMin = originStart + originDuration
                            val rawStart = (originStart + deltaMin).coerceIn(0, endMin - 15)
                            val snappedStart = DateTimeUtils.snapMinutes(rawStart, snap).coerceIn(0, endMin - 15)
                            val nextDur = (endMin - snappedStart).coerceAtLeast(15)
                            if (snappedStart != liveStart || nextDur != liveDuration) {
                                liveStart = snappedStart
                                liveDuration = nextDur
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = {
                            val committedStart = liveStart
                            val committedDur = liveDuration
                            dragMode = 0
                            latestOnDragState(false)
                            if (committedStart != latestActivity.startMinute || committedDur != latestActivity.durationMinutes) {
                                latestOnCommit(committedStart, committedDur)
                            }
                        },
                        onDragCancel = {
                            liveStart = latestActivity.startMinute
                            liveDuration = latestActivity.durationMinutes
                            dragMode = 0
                            latestOnDragState(false)
                        }
                    )
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 3.dp)
                    .width(26.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = if (dragMode == 2) 0.95f else 0.28f))
            )
        }

        // Bottom Edge Resize Handle (screen-space tracking)
        var bottomHandleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.55f)
                .height(18.dp)
                .onGloballyPositioned { bottomHandleCoords = it }
                .pointerInput(activity.id) {
                    var originStart = 0
                    var originDuration = 0
                    var accumDy = 0f
                    var lastScreenY = Float.NaN

                    detectVerticalDragGestures(
                        onDragStart = { startOffset ->
                            originStart = latestActivity.startMinute
                            originDuration = latestActivity.durationMinutes
                            accumDy = 0f
                            lastScreenY = bottomHandleCoords?.localToWindow(startOffset)?.y ?: Float.NaN
                            dragMode = 3
                            latestOnDragState(true)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val c = bottomHandleCoords
                            val stepDy = if (c != null && !lastScreenY.isNaN()) {
                                val currentY = c.localToWindow(change.position).y
                                val delta = currentY - lastScreenY
                                lastScreenY = currentY
                                delta
                            } else {
                                dragAmount
                            }
                            accumDy += stepDy
                            val deltaMin = (accumDy / minutePx).roundToInt()
                            val snap = latestSnap.coerceAtLeast(15)
                            val rawDur = (originDuration + deltaMin).coerceIn(15, MINUTES_IN_DAY - originStart)
                            val snappedDur = ((rawDur.toFloat() / snap).roundToInt() * snap)
                                .coerceIn(15, MINUTES_IN_DAY - originStart)
                            if (snappedDur != liveDuration) {
                                liveDuration = snappedDur
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = {
                            val committedStart = liveStart
                            val committedDur = liveDuration
                            dragMode = 0
                            latestOnDragState(false)
                            if (committedStart != latestActivity.startMinute || committedDur != latestActivity.durationMinutes) {
                                latestOnCommit(committedStart, committedDur)
                            }
                        },
                        onDragCancel = {
                            liveStart = latestActivity.startMinute
                            liveDuration = latestActivity.durationMinutes
                            dragMode = 0
                            latestOnDragState(false)
                        }
                    )
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = 3.dp)
                    .width(26.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = if (dragMode == 3) 0.95f else 0.28f))
            )
        }
    }
}

@Composable
private fun ActivityEditorSheet(
    initialActivity: TimelineActivityEntity?,
    defaultDateEpochDay: Long,
    defaultStartMinute: Int,
    snapMinutes: Int,
    use24Hour: Boolean,
    goals: List<GoalEntity>,
    onDismiss: () -> Unit,
    onSave: (TimelineActivityEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    val glass = LocalGlassPalette.current
    var title by remember { mutableStateOf(initialActivity?.title ?: "") }
    var description by remember { mutableStateOf(initialActivity?.description ?: "") }
    var startMinute by remember { mutableIntStateOf(initialActivity?.startMinute ?: defaultStartMinute) }
    var durationMinutes by remember { mutableIntStateOf(initialActivity?.durationMinutes ?: 60) }
    var category by remember { mutableStateOf(ActivityCategory.fromName(initialActivity?.category)) }
    var recurrence by remember { mutableStateOf(initialActivity?.recurrenceRule ?: RecurrenceRule.NONE) }
    var reminderMinutes by remember { mutableStateOf(initialActivity?.reminderMinutesBefore) }
    var linkedGoalId by remember { mutableStateOf(initialActivity?.linkedGoalId) }

    AppleSheetDialog(
        title = if (initialActivity == null) "New Activity" else "Edit Activity",
        onDismiss = onDismiss,
        confirmTestTag = "save_activity_button",
        onConfirm = {
            val safeTitle = title.trim().ifEmpty { category.displayName }
            val clampedDur = durationMinutes.coerceIn(15, MINUTES_IN_DAY - startMinute)
            val entity = (initialActivity ?: TimelineActivityEntity(
                title = safeTitle,
                dateEpochDay = defaultDateEpochDay,
                startMinute = startMinute,
                durationMinutes = clampedDur
            )).copy(
                title = safeTitle,
                description = description.trim(),
                startMinute = startMinute,
                durationMinutes = clampedDur,
                category = category.name,
                colorHex = category.colorLong,
                recurrenceRule = recurrence,
                reminderMinutesBefore = reminderMinutes,
                linkedGoalId = linkedGoalId
            )
            onSave(entity)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("Title") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("activity_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = { Text("Notes (optional)") },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Start Time stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Starts", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Text(
                        DateTimeUtils.formatTime(startMinute, use24Hour),
                        style = MonoTypography.medium,
                        color = glass.textPrimary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LiquidGlassPill("-${snapMinutes}m", false, {
                        startMinute = (startMinute - snapMinutes).coerceAtLeast(0)
                    })
                    LiquidGlassPill("+${snapMinutes}m", false, {
                        startMinute = (startMinute + snapMinutes).coerceAtMost(MINUTES_IN_DAY - 15)
                    })
                }
            }

            // Duration selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Duration", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Text(DateTimeUtils.formatDuration(durationMinutes), style = MonoTypography.medium, color = glass.accent)
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(15, 30, 45, 60, 90, 120, 180).forEach { dur ->
                        LiquidGlassPill(DateTimeUtils.formatDuration(dur), durationMinutes == dur, { durationMinutes = dur })
                    }
                }
            }

            // Category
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

            // Repeat
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Repeat", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecurrenceRule.all.forEach { rule ->
                        LiquidGlassPill(RecurrenceRule.label(rule), recurrence == rule, { recurrence = rule })
                    }
                }
            }

            // Reminder
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Alert", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf<Int?>(null, 0, 5, 10, 15, 30).forEach { mins ->
                        LiquidGlassPill(
                            text = when (mins) {
                                null -> "None"
                                0 -> "At start"
                                else -> "${mins}m"
                            },
                            selected = reminderMinutes == mins,
                            onClick = { reminderMinutes = mins }
                        )
                    }
                }
            }

            // Linked Goal
            if (goals.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Goal", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LiquidGlassPill("None", linkedGoalId == null, { linkedGoalId = null })
                        goals.forEach { goal ->
                            LiquidGlassPill(goal.title, linkedGoalId == goal.id, { linkedGoalId = goal.id })
                        }
                    }
                }
            }

            if (onDelete != null) {
                HorizontalDivider(color = glass.hairlineDivider)
                Surface(
                    onClick = onDelete,
                    shape = RoundedCornerShape(14.dp),
                    color = glass.danger.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = glass.danger, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete Activity", style = MaterialTheme.typography.titleSmall, color = glass.danger)
                    }
                }
            }
        }
    }
}

@Composable
private fun InsertRoutinePickerSheet(
    routines: List<RoutineEntity>,
    selectedDate: Long,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
    onInsert: (RoutineEntity, Int) -> Unit
) {
    val glass = LocalGlassPalette.current
    var selectedRoutine by remember { mutableStateOf(routines.firstOrNull()) }
    var startMinute by remember { mutableIntStateOf(selectedRoutine?.defaultStartMinute ?: 420) }

    AppleSheetDialog(
        title = "Insert Routine",
        confirmLabel = "Insert",
        onDismiss = onDismiss,
        onConfirm = { selectedRoutine?.let { onInsert(it, startMinute) } }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = DateTimeUtils.formatDateFull(selectedDate),
                style = MaterialTheme.typography.bodySmall,
                color = glass.textSecondary
            )
            routines.forEach { r ->
                val isSelected = selectedRoutine?.id == r.id
                Surface(
                    onClick = {
                        selectedRoutine = r
                        startMinute = r.defaultStartMinute
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) glass.accentSoft else glass.subtleFill,
                    border = if (isSelected) BorderStroke(0.75.dp, glass.accent) else null,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(r.title, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                        Text(
                            DateTimeUtils.formatTime(r.defaultStartMinute, use24Hour),
                            style = MonoTypography.small,
                            color = glass.textSecondary
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Starts ${DateTimeUtils.formatTime(startMinute, use24Hour)}",
                    style = MonoTypography.medium,
                    color = glass.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LiquidGlassPill("-30m", false, { startMinute = (startMinute - 30).coerceAtLeast(0) })
                    LiquidGlassPill("+30m", false, { startMinute = (startMinute + 30).coerceAtMost(1380) })
                }
            }
        }
    }
}
