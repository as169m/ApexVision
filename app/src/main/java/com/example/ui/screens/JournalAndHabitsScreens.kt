package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.HabitCompletionStatus
import com.example.core.model.JournalType
import com.example.core.model.MoodType
import com.example.ui.components.*
import com.example.ui.theme.LocalApexColors
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.ApexUiState

@Composable
fun JournalScreen(
    state: ApexUiState,
    onSaveEntry: (String, String, JournalType, MoodType?, String?, Boolean) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val apex = LocalApexColors.current

    var selectedFilter by remember { mutableStateOf<JournalType?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var prefillType by remember { mutableStateOf(JournalType.DAILY) }
    var prefillTitle by remember { mutableStateOf("") }
    var prefillBody by remember { mutableStateOf("") }

    val filtered = remember(state.visibleJournal, selectedFilter) {
        if (selectedFilter == null) state.visibleJournal
        else state.visibleJournal.filter { it.journalType == selectedFilter!!.name }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("journal_list"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("PRIVATE REFLECTION", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                    Text("Journal & Reviews", style = MaterialTheme.typography.displayMedium)
                }
                Button(
                    onClick = {
                        prefillType = JournalType.DAILY
                        prefillTitle = ""
                        prefillBody = ""
                        showEditorDialog = true
                    },
                    modifier = Modifier.testTag("new_journal_entry_button")
                ) {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Write")
                }
            }
        }

        // Quick Structured Review & Prompt Generators (uses actual stored goals & habits)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    QuickPromptChip(
                        label = "Gratitude (3×)",
                        icon = Icons.Rounded.FavoriteBorder,
                        onClick = {
                            prefillType = JournalType.GRATITUDE
                            prefillTitle = "Daily Gratitude"
                            prefillBody = "1. I am grateful for:\n2. A small moment that brightened my day:\n3. Progress I appreciate:\n"
                            showEditorDialog = true
                        }
                    )
                }
                item {
                    QuickPromptChip(
                        label = "Victory Win",
                        icon = Icons.Rounded.EmojiEvents,
                        onClick = {
                            prefillType = JournalType.VICTORY
                            prefillTitle = "Personal Victory"
                            prefillBody = "Win achieved:\nEffort that made it possible:\nHow it moves me forward:\n"
                            showEditorDialog = true
                        }
                    )
                }
                item {
                    QuickPromptChip(
                        label = "Weekly Review",
                        icon = Icons.Rounded.CalendarViewWeek,
                        onClick = {
                            val activeCount = state.visibleGoals.count { it.status == "IN_PROGRESS" }
                            val completedGoals = state.visibleGoals.count { it.status == "COMPLETED" }
                            val completedActions = state.actions.count { it.isCompleted }
                            val focusMins = state.focusSessions.sumOf { it.completedMinutes }
                            prefillType = JournalType.WEEKLY_REVIEW
                            prefillTitle = "Weekly Review · ${ApexFormatters.formatEpochDay(state.todayEpochDay)}"
                            prefillBody = """
                                Recorded Snapshot:
                                • Active goals: $activeCount | Completed goals: $completedGoals
                                • Completed actions: $completedActions | Focus time: $focusMins min
                                
                                1. What worked well this week?
                                
                                2. What obstacle did I learn from?
                                
                                3. Top 3 priorities for next week:
                            """.trimIndent()
                            showEditorDialog = true
                        }
                    )
                }
                item {
                    QuickPromptChip(
                        label = "Future Self",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = {
                            prefillType = JournalType.FUTURE_SELF
                            prefillTitle = "A Day in My Ideal Future"
                            prefillBody = "What does my ideal ordinary day look like?\n\nWhat habits support that life?\n\nOne step I am taking today:\n"
                            showEditorDialog = true
                        }
                    )
                }
            }
        }

        // Category filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("All (${state.visibleJournal.size})") }
                    )
                }
                items(
                    listOf(
                        JournalType.DAILY,
                        JournalType.GRATITUDE,
                        JournalType.VICTORY,
                        JournalType.FUTURE_SELF,
                        JournalType.WEEKLY_REVIEW,
                        JournalType.FINANCIAL
                    )
                ) { jt ->
                    FilterChip(
                        selected = selectedFilter == jt,
                        onClick = { selectedFilter = jt },
                        label = { Text(jt.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.MenuBook,
                    title = "Your private local journal",
                    message = "Record daily reflections, gratitude, personal victories, or structured weekly reviews. Entries stay strictly on your device.",
                    ctaLabel = "Write First Entry",
                    onCta = {
                        prefillType = JournalType.DAILY
                        prefillTitle = ""
                        prefillBody = ""
                        showEditorDialog = true
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
                ApexCard(accentGlow = if (entry.journalType == JournalType.VICTORY.name) apex.gold else null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(label = entry.journalType.replace("_", " "), color = cs.primary)
                            entry.moodType?.let { m ->
                                StatusPill(label = m.lowercase().replaceFirstChar { it.uppercase() }, color = apex.gold)
                            }
                        }
                        IconButton(onClick = { onDeleteEntry(entry.id) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete entry", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(entry.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        ApexFormatters.formatEpochDay(entry.epochDay),
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(entry.content, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                }
            }
        }
    }

    if (showEditorDialog) {
        var title by remember(prefillTitle) { mutableStateOf(prefillTitle) }
        var body by remember(prefillBody) { mutableStateOf(prefillBody) }
        var type by remember(prefillType) { mutableStateOf(prefillType) }
        var mood by remember { mutableStateOf<MoodType?>(MoodType.CALM) }
        var isPrivate by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showEditorDialog = false },
            title = { Text("New Journal Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(JournalType.DAILY, JournalType.GRATITUDE, JournalType.VICTORY, JournalType.FUTURE_SELF, JournalType.WEEKLY_REVIEW, JournalType.FINANCIAL)) { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Write freely...") }, minLines = 5, modifier = Modifier.fillMaxWidth())
                    Text("Current Mood (private, optional)", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MoodType.entries) { m ->
                            FilterChip(selected = mood == m, onClick = { mood = if (mood == m) null else m }, label = { Text(m.label) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isPrivate, onCheckedChange = { isPrivate = it })
                        Text("Keep private in Private Mode", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() || body.isNotBlank()) {
                        onSaveEntry(title, body, type, mood, null, isPrivate)
                        showEditorDialog = false
                    }
                }) { Text("Save Entry") }
            },
            dismissButton = { TextButton(onClick = { showEditorDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun QuickPromptChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    ElevatedAssistChip(
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsStudioScreen(
    state: ApexUiState,
    onBack: () -> Unit,
    onAddHabit: (String, String, String?, String) -> Unit,
    onCycleHabitToday: (String) -> Unit,
    onDeleteHabit: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val apex = LocalApexColors.current
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                title = { Text("Habits & Routines") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add habit")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background)
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Tap a habit to log Completed, tap again for a Grace Skip (preserves rhythm without guilt), or tap a third time to reset.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }

            if (state.habits.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Loop,
                        title = "Build sustainable habit stacks",
                        message = "Link habits like Morning Reading, Deep Coding, or Financial Review directly to your goals.",
                        ctaLabel = "Create First Habit",
                        onCta = { showAddDialog = true }
                    )
                }
            } else {
                items(state.habits, key = { it.id }) { habit ->
                    val stats = state.analyticsForHabit(habit.id)
                    val color = parseHexColor(habit.colorHex, cs.primary)
                    val todayComp = state.habitCompletions.firstOrNull {
                        it.habitId == habit.id && it.epochDay == state.todayEpochDay
                    }
                    val statusLabel = when (todayComp?.status) {
                        HabitCompletionStatus.COMPLETED.name -> "Done Today"
                        HabitCompletionStatus.SKIPPED.name -> "Grace Skip"
                        else -> "Pending Today"
                    }

                    ApexCard(onClick = { onCycleHabitToday(habit.id) }, accentGlow = color) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(label = habit.routineGroup, color = color)
                                StatusPill(label = statusLabel, color = if (todayComp?.status == HabitCompletionStatus.COMPLETED.name) apex.success else apex.gold)
                            }
                            IconButton(onClick = { onDeleteHabit(habit.id) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete habit", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(habit.name, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text("Streak: ${stats.currentStreak}d", style = MaterialTheme.typography.labelMedium, color = color)
                            Text("Best: ${stats.longestStreak}d", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            Text("28d Rate: ${(stats.completionRate * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(10.dp))
                        HabitHeatmap28Days(days = stats.last28Days, accentColor = color)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var routine by remember { mutableStateOf("Morning") }
        var colorHex by remember { mutableStateOf("#A78BFA") }
        var linkedGoalId by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Create Habit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Habit name (e.g., Read 30 min)") }, singleLine = true)
                    Text("Routine Stack", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Morning", "Deep Work", "Fitness", "Evening", "Weekend")) { r ->
                            FilterChip(selected = routine == r, onClick = { routine = r }, label = { Text(r) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("#A78BFA", "#10B981", "#F5C76B", "#38BDF8", "#F472B6").forEach { hex ->
                            FilterChip(
                                selected = colorHex == hex,
                                onClick = { colorHex = hex },
                                label = { Text("●", color = parseHexColor(hex)) }
                            )
                        }
                    }
                    if (state.visibleGoals.isNotEmpty()) {
                        Text("Link Goal (optional)", style = MaterialTheme.typography.labelSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(selected = linkedGoalId == null, onClick = { linkedGoalId = null }, label = { Text("None") })
                            }
                            items(state.visibleGoals.take(5), key = { it.id }) { g ->
                                FilterChip(selected = linkedGoalId == g.id, onClick = { linkedGoalId = g.id }, label = { Text(g.title.take(18)) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onAddHabit(name, routine, linkedGoalId, colorHex)
                        showAddDialog = false
                    }
                }) { Text("Save Habit") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}
