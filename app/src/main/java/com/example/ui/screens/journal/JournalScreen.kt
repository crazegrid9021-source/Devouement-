package com.example.ui.screens.journal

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DateTimeUtils
import com.example.data.model.GoalEntity
import com.example.data.model.JournalEntryEntity
import com.example.ui.DevouementViewModel
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassFab
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassTopBar
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoTypography

private val MoodLabels = listOf("Drained", "Quiet", "Steady", "Focused", "Peak")

@Composable
fun JournalScreen(
    viewModel: DevouementViewModel,
    onOpenDrawer: () -> Unit,
    showDrawerButton: Boolean
) {
    val glass = LocalGlassPalette.current
    val entries by viewModel.journalEntries.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var editingEntry by remember { mutableStateOf<JournalEntryEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val allTags = remember(entries) {
        entries.flatMap { it.tagsCsv.split(",") }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }

    val filteredEntries = remember(entries, searchQuery, selectedTag) {
        entries.filter { entry ->
            val matchesQuery = searchQuery.isBlank() ||
                entry.title.contains(searchQuery, ignoreCase = true) ||
                entry.content.contains(searchQuery, ignoreCase = true) ||
                entry.tagsCsv.contains(searchQuery, ignoreCase = true)
            val matchesTag = selectedTag == null ||
                entry.tagsCsv.split(",").map { it.trim() }.any { it.equals(selectedTag, ignoreCase = true) }
            matchesQuery && matchesTag
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            LiquidGlassTopBar(
                title = "Journal",
                subtitle = "${entries.size} reflections recorded",
                onOpenDrawer = onOpenDrawer,
                showDrawerButton = showDrawerButton
            )

            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search reflections or tags") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = glass.textTertiary) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Clear, "Clear search", tint = glass.textTertiary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("journal_search_input")
                )

                if (allTags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LiquidGlassPill("All", selectedTag == null, { selectedTag = null })
                        allTags.forEach { tag ->
                            LiquidGlassPill("#$tag", selectedTag == tag, {
                                selectedTag = if (selectedTag == tag) null else tag
                            })
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredEntries.isEmpty()) {
                    item {
                        EmptyGlassState(
                            icon = Icons.Rounded.Book,
                            title = if (entries.isEmpty()) "Capture daily clarity" else "No matching entries",
                            subtitle = if (entries.isEmpty()) {
                                "Record reflections, tag key lessons, track mental clarity, and revisit your searchable archive."
                            } else {
                                "Try clearing your search query or tag filter."
                            },
                            actionLabel = if (entries.isEmpty()) "Write Reflection" else null,
                            onAction = if (entries.isEmpty()) {
                                {
                                    editingEntry = null
                                    showEditor = true
                                }
                            } else null
                        )
                    }
                } else {
                    items(filteredEntries, key = { it.id }) { entry ->
                        val goalName = goals.firstOrNull { it.id == entry.linkedGoalId }?.title
                        JournalGlassCard(
                            entry = entry,
                            linkedGoalTitle = goalName,
                            onClick = {
                                editingEntry = entry
                                showEditor = true
                            }
                        )
                    }
                }
            }
        }

        LiquidGlassFab(
            onClick = {
                editingEntry = null
                showEditor = true
            },
            icon = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_add_item),
            label = "Reflect",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("add_journal_fab")
        )
    }

    if (showEditor) {
        JournalEditorDialog(
            initial = editingEntry,
            goals = goals,
            onDismiss = { showEditor = false },
            onSave = {
                viewModel.saveJournalEntry(it)
                showEditor = false
            },
            onDelete = editingEntry?.let { e ->
                {
                    viewModel.deleteJournalEntry(e.id)
                    showEditor = false
                }
            }
        )
    }
}

@Composable
private fun JournalGlassCard(
    entry: JournalEntryEntity,
    linkedGoalTitle: String?,
    onClick: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val moodLabel = MoodLabels[(entry.mood - 1).coerceIn(0, MoodLabels.lastIndex)]
    val tags = entry.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    LiquidGlassCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = DateTimeUtils.formatDateFull(entry.dateEpochDay),
                style = MonoTypography.small,
                color = glass.textTertiary
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(glass.accentSoft)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(moodLabel, style = MaterialTheme.typography.labelSmall, color = glass.accent)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(entry.title, style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = entry.content,
            style = MaterialTheme.typography.bodyMedium,
            color = glass.textSecondary,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis
        )

        if (tags.isNotEmpty() || linkedGoalTitle != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (linkedGoalTitle != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(glass.accentSoft)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Flag, null, tint = glass.accent, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(linkedGoalTitle, style = MaterialTheme.typography.labelSmall, color = glass.accent)
                    }
                }
                tags.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(glass.subtleFill)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("#$tag", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalEditorDialog(
    initial: JournalEntryEntity?,
    goals: List<GoalEntity>,
    onDismiss: () -> Unit,
    onSave: (JournalEntryEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    val glass = LocalGlassPalette.current
    val today = remember { DateTimeUtils.todayEpochDay() }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var mood by remember { mutableIntStateOf(initial?.mood ?: 4) }
    var tagsCsv by remember { mutableStateOf(initial?.tagsCsv ?: "") }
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
                Text(if (initial == null) "New Reflection" else "Edit Reflection", color = glass.textPrimary)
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
                    label = { Text("Headline") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("journal_title_input")
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Daily reflection & insights") },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("journal_content_input")
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("State of Mind", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MoodLabels.forEachIndexed { idx, label ->
                            LiquidGlassPill(label, mood == idx + 1, { mood = idx + 1 })
                        }
                    }
                }
                OutlinedTextField(
                    value = tagsCsv,
                    onValueChange = { tagsCsv = it },
                    label = { Text("Tags (comma separated)") },
                    placeholder = { Text("focus, gratitude, health") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (goals.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Connect to Goal", style = MaterialTheme.typography.labelMedium, color = glass.textTertiary)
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
                    val safeTitle = title.trim().ifEmpty { "Daily Reflection" }
                    val safeContent = content.trim().ifEmpty { "Captured on ${DateTimeUtils.formatDateFull(today)}." }
                    val entity = (initial ?: JournalEntryEntity(
                        dateEpochDay = today,
                        title = safeTitle,
                        content = safeContent
                    )).copy(
                        title = safeTitle,
                        content = safeContent,
                        mood = mood,
                        tagsCsv = tagsCsv.trim(),
                        linkedGoalId = linkedGoalId
                    )
                    onSave(entity)
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                modifier = Modifier.testTag("save_journal_button")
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
