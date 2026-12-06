package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class DevouementDestination(
    val route: String,
    val label: String,
    val section: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TIMELINE("timeline", "Timeline", "Core", Icons.Rounded.Schedule, Icons.Outlined.Schedule),
    ALARMS("alarms", "Alarms", "Core", Icons.Rounded.Alarm, Icons.Outlined.Alarm),
    HABITS("habits", "Habits", "Growth", Icons.Rounded.Loop, Icons.Outlined.Loop),
    TASKS("tasks", "Tasks", "Growth", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
    GOALS("goals", "Goals", "Growth", Icons.Rounded.Flag, Icons.Outlined.Flag),
    ROUTINES("routines", "Routines", "Flow", Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle),
    COUNTDOWNS("countdowns", "Countdowns", "Flow", Icons.Rounded.HourglassTop, Icons.Outlined.HourglassTop),
    CALENDAR("calendar", "Calendar", "Overview", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    ANALYTICS("analytics", "Analytics", "Overview", Icons.Rounded.AutoGraph, Icons.Outlined.AutoGraph),
    JOURNAL("journal", "Journal", "Overview", Icons.Rounded.Book, Icons.Outlined.Book),
    SETTINGS("settings", "Settings", "System", Icons.Rounded.Settings, Icons.Outlined.Settings);

    companion object {
        fun fromRoute(route: String?): DevouementDestination =
            entries.firstOrNull { it.route == route } ?: TIMELINE
    }
}
