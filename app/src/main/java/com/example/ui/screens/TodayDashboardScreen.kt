package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.database.ApexSeedCatalog
import com.example.core.model.HabitCompletionStatus
import com.example.ui.components.*
import com.example.ui.theme.LocalApexColors
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.ApexUiState

@Composable
fun TodayDashboardScreen(
    state: ApexUiState,
    onOpenGoal: (String) -> Unit,
    onCreateGoal: () -> Unit,
    onOpenMorningRitual: () -> Unit,
    onOpenEveningRitual: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenVisionEditor: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onSaveDailyIntention: (String) -> Unit,
    onAddQuickAction: (String, Boolean) -> Unit,
    onToggleAction: (com.example.core.database.GoalActionEntity) -> Unit,
    onCycleHabit: (String) -> Unit,
    onSpeakAffirmation: (com.example.core.database.AffirmationEntity) -> Unit,
    onStopAudio: () -> Unit,
    onToggleFavoriteAffirmation: (com.example.core.database.AffirmationEntity) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val apex = LocalApexColors.current
    val prefs = state.prefs

    var showIntentionDialog by remember { mutableStateOf(false) }
    var showAddActionDialog by remember { mutableStateOf(false) }

    val dailyAffirmation = remember(state.visibleAffirmations, state.todayEpochDay) {
        val list = state.visibleAffirmations
        if (list.isEmpty()) null else list[(state.todayEpochDay % list.size).toInt().coerceAtLeast(0)]
    }
    val dailyQuote = remember(state.todayEpochDay) {
        ApexSeedCatalog.originalQuotes[(state.todayEpochDay % ApexSeedCatalog.originalQuotes.size).toInt().coerceAtLeast(0)]
    }
    val todayActions = remember(state.actions, state.todayEpochDay) {
        state.actions.filter { it.scheduledDateEpochDay == state.todayEpochDay || !it.isCompleted }
    }
    val activeGoals = remember(state.visibleGoals) {
        state.visibleGoals.filter { it.status !in listOf("COMPLETED", "CANCELLED", "ARCHIVED") }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("today_dashboard_list"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ApexFormatters.formatTodayHeader().uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = apex.gold
                    )
                    Text(
                        text = if (prefs.preferredName.isNotBlank()) "Welcome, ${prefs.preferredName}" else "Apex Vision",
                        style = MaterialTheme.typography.displayMedium,
                        color = cs.onBackground
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("today_search_button")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.action_search))
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("today_settings_button")
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = stringResource(R.string.action_settings))
                    }
                }
            }
        }

        // Hero Vision & Daily Intention Banner
        if (prefs.showVisionBanner) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .border(1.dp, cs.primary.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
                        .clickable { showIntentionDialog = true }
                        .testTag("vision_hero_card")
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_vision_horizon_1797288522318),
                        contentDescription = stringResource(R.string.cd_vision_hero),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x55080C14),
                                        Color(0xE8080C14)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(label = "WORD OF YEAR: ${prefs.yearlyThemeWord.uppercase()}", color = apex.gold)
                            IconButton(
                                onClick = onOpenVisionEditor,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit vision", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = prefs.personalVision.ifBlank {
                                "Tap to define your personal life vision and daily intention."
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.WbTwilight, contentDescription = null, tint = apex.manifestAccent, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (prefs.dailyIntention.isNotBlank()) "Today's Intention: ${prefs.dailyIntention}" else "Tap to set today's intention",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Daily Affirmation Card with TTS
        if (prefs.showAffirmationCard && dailyAffirmation != null) {
            item {
                ApexCard(accentGlow = apex.manifestAccent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(label = "DAILY AFFIRMATION · ${dailyAffirmation.category}", color = apex.manifestAccent)
                        Row {
                            IconButton(
                                onClick = {
                                    if (state.isTtsSpeaking) onStopAudio() else onSpeakAffirmation(dailyAffirmation)
                                },
                                modifier = Modifier.testTag("today_speak_affirmation")
                            ) {
                                Icon(
                                    imageVector = if (state.isTtsSpeaking) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_speak_affirmation),
                                    tint = cs.primary
                                )
                            }
                            IconButton(onClick = { onToggleFavoriteAffirmation(dailyAffirmation) }) {
                                Icon(
                                    imageVector = if (dailyAffirmation.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite affirmation",
                                    tint = if (dailyAffirmation.isFavorite) apex.gold else cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "“${dailyAffirmation.text}”",
                        style = MaterialTheme.typography.headlineLarge,
                        fontStyle = FontStyle.Italic,
                        color = cs.onSurface
                    )
                }
            }
        }

        // Morning & Evening Ritual Launchers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val morningDone = state.manifestationSessions.any {
                    it.epochDay == state.todayEpochDay && it.sessionType == "MORNING"
                }
                val eveningDone = state.manifestationSessions.any {
                    it.epochDay == state.todayEpochDay && it.sessionType == "EVENING"
                }
                RitualShortcutCard(
                    title = "Morning Ritual",
                    subtitle = if (morningDone) "Completed today" else "Align & prioritize · ${prefs.morningTime}",
                    icon = Icons.Rounded.WbSunny,
                    accent = apex.gold,
                    completed = morningDone,
                    onClick = onOpenMorningRitual,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("launch_morning_ritual")
                )
                RitualShortcutCard(
                    title = "Evening Review",
                    subtitle = if (eveningDone) "Completed today" else "Reflect & unwind · ${prefs.eveningTime}",
                    icon = Icons.Rounded.NightsStay,
                    accent = cs.primary,
                    completed = eveningDone,
                    onClick = onOpenEveningRitual,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("launch_evening_ritual")
                )
            }
        }

        // Top Priorities & Daily Actions
        if (prefs.showTopPriorities) {
            item {
                ApexSectionHeader(
                    title = "Today's Practical Actions",
                    subtitle = "${todayActions.count { it.isCompleted }} of ${todayActions.size} completed",
                    actionLabel = "+ Add",
                    onAction = { showAddActionDialog = true }
                )
            }
            if (todayActions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CheckCircleOutline,
                        title = "Choose up to 3 meaningful actions",
                        message = "Turn your long-term vision into one clear step you can complete today.",
                        ctaLabel = "Add First Action",
                        onCta = { showAddActionDialog = true }
                    )
                }
            } else {
                items(todayActions.take(6), key = { it.id }) { action ->
                    ApexCard(
                        onClick = { onToggleAction(action) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        accentGlow = if (action.isTopPriority) apex.gold else null
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (action.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (action.isCompleted) "Completed" else "Pending",
                                tint = if (action.isCompleted) apex.success else cs.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = action.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textDecoration = if (action.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (action.isCompleted) cs.onSurfaceVariant else cs.onSurface
                                )
                                if (action.isTopPriority) {
                                    Text("Top Priority", style = MaterialTheme.typography.labelSmall, color = apex.gold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active Goals Carousel
        item {
            ApexSectionHeader(
                title = "Active Horizons",
                subtitle = "${activeGoals.size} active goals in motion",
                actionLabel = "+ Goal",
                onAction = onCreateGoal
            )
        }
        if (activeGoals.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Flag,
                    title = "No active goals yet",
                    message = "Create a yearly, quarterly, monthly, or financial goal with clear milestones.",
                    ctaLabel = "Create First Goal",
                    onCta = onCreateGoal
                )
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(activeGoals.take(8), key = { it.id }) { goal ->
                        val snap = state.progressForGoal(goal)
                        val cat = state.categories.firstOrNull { it.id == goal.categoryId }
                        val catColor = parseHexColor(cat?.colorHex ?: "#A78BFA", cs.primary)
                        ApexCard(
                            modifier = Modifier.width(236.dp),
                            onClick = { onOpenGoal(goal.id) },
                            accentGlow = catColor
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AnimatedProgressRing(
                                    percent = snap.displayPercent,
                                    size = 56.dp,
                                    strokeWidth = 5.dp,
                                    accentColor = catColor,
                                    reducedMotion = prefs.reducedMotion
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    StatusPill(label = goal.horizon.replace("_", " "), color = catColor)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "${ApexFormatters.formatMetric(goal.currentValue, goal.unit)} / ${ApexFormatters.formatMetric(goal.targetValue, goal.unit)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Daily Habits Strip
        if (prefs.showHabitsCard && state.habits.isNotEmpty()) {
            item {
                ApexSectionHeader(
                    title = "Daily Habits",
                    subtitle = "Tap to mark done · tap again for grace skip"
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.habits.filter { !it.isPaused }, key = { it.id }) { habit ->
                        val todayComp = state.habitCompletions.firstOrNull {
                            it.habitId == habit.id && it.epochDay == state.todayEpochDay
                        }
                        val accent = parseHexColor(habit.colorHex, cs.primary)
                        val isDone = todayComp?.status == HabitCompletionStatus.COMPLETED.name
                        val isSkipped = todayComp?.status == HabitCompletionStatus.SKIPPED.name
                        val stats = state.analyticsForHabit(habit.id)
                        Surface(
                            modifier = Modifier
                                .width(156.dp)
                                .clickable { onCycleHabit(habit.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = if (isDone) accent.copy(alpha = 0.22f) else cs.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isDone) accent else cs.outline.copy(alpha = 0.4f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isDone -> Icons.Rounded.CheckCircle
                                            isSkipped -> Icons.Rounded.SkipNext
                                            else -> Icons.Rounded.RadioButtonUnchecked
                                        },
                                        contentDescription = habit.name,
                                        tint = if (isDone) accent else if (isSkipped) apex.gold else cs.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${stats.currentStreak}d",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accent
                                    )
                                }
                                Text(
                                    text = habit.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isSkipped) "Grace skip" else habit.routineGroup,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Focus Session Shortcut
        if (prefs.showFocusCard) {
            item {
                val mins = state.focusTimer.remainingSeconds / 60
                val secs = state.focusTimer.remainingSeconds % 60
                ApexCard(onClick = onOpenFocus, accentGlow = apex.career) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(apex.career.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = apex.career)
                            }
                            Column {
                                Text("Deep Focus Session", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (state.focusTimer.isRunning) "In progress · %02d:%02d remaining".format(mins, secs)
                                    else "Link a 15–60 min block to an active goal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Open focus timer", tint = cs.onSurfaceVariant)
                    }
                }
            }
        }

        // Motivational Quote Card
        if (prefs.showQuoteCard) {
            item {
                ApexCard {
                    Text(
                        text = "DAILY PERSPECTIVE · ${dailyQuote.category.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = apex.gold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = dailyQuote.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSurface
                    )
                }
            }
        }
    }

    if (showIntentionDialog) {
        var text by remember { mutableStateOf(prefs.dailyIntention) }
        AlertDialog(
            onDismissRequest = { showIntentionDialog = false },
            title = { Text("Today's Intention") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("What matters most today?") },
                    placeholder = { Text("Stay focused, calm, and finish my top priority.") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveDailyIntention(text)
                    showIntentionDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showIntentionDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddActionDialog) {
        var title by remember { mutableStateOf("") }
        var isTop by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAddActionDialog = false },
            title = { Text("Add Daily Action") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Practical action") },
                        placeholder = { Text("e.g., Send two client proposals") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isTop, onCheckedChange = { isTop = it })
                        Text("Mark as Top 3 Priority", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddQuickAction(title, isTop)
                            showAddActionDialog = false
                        }
                    }
                ) { Text("Add Action") }
            },
            dismissButton = {
                TextButton(onClick = { showAddActionDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RitualShortcutCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    completed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ApexCard(
        modifier = modifier,
        onClick = onClick,
        accentGlow = accent,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            if (completed) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = LocalApexColors.current.success, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2
        )
    }
}
