package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.database.*
import com.example.core.model.*
import com.example.engine.GoalDecompositionEngine
import com.example.engine.GoalHierarchyEngine
import com.example.ui.components.*
import com.example.ui.theme.LocalApexColors
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.ApexUiState
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalCreationWizardScreen(
    state: ApexUiState,
    onBack: () -> Unit,
    onSaveGoal: (GoalEntity, List<String>, (Boolean) -> Unit) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val apex = LocalApexColors.current

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategoryId by remember(state.categories) {
        mutableStateOf(state.categories.firstOrNull()?.id ?: "cat_growth")
    }
    var horizon by remember { mutableStateOf(GoalHorizon.YEARLY) }
    var measurementType by remember { mutableStateOf(GoalMeasurementType.NUMERIC) }
    var financialType by remember { mutableStateOf(FinancialGoalType.NONE) }
    var priority by remember { mutableStateOf(GoalPriority.HIGH) }
    var parentGoalId by remember { mutableStateOf<String?>(null) }
    var startingValText by remember { mutableStateOf("0") }
    var targetValText by remember { mutableStateOf("100") }
    var unit by remember { mutableStateOf(measurementType.defaultUnit) }
    var durationDaysText by remember { mutableStateOf("90") }
    var reasonWhy by remember { mutableStateOf("") }
    var affirmation by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    var autoGenerateMilestones by remember { mutableStateOf(true) }

    val parsedStart = startingValText.toDoubleOrNull() ?: 0.0
    val parsedTarget = targetValText.toDoubleOrNull() ?: 100.0
    val parsedDays = (durationDaysText.toLongOrNull() ?: 90L).coerceAtLeast(1L)

    val decompositionPreview = remember(title, parsedStart, parsedTarget, parsedDays, unit, measurementType) {
        val remaining = if (measurementType == GoalMeasurementType.REDUCTION) {
            (parsedStart - parsedTarget).coerceAtLeast(0.0)
        } else {
            (parsedTarget - parsedStart).coerceAtLeast(0.0)
        }
        GoalDecompositionEngine.decompose(
            title = title.ifBlank { "Your Goal" },
            remainingAmount = remaining,
            remainingDays = parsedDays,
            unit = unit
        )
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                title = { Text("Create Goal Wizard") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Core details
            item {
                ApexCard {
                    Text("1. SPECIFIC AMBITION", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Goal title *") },
                        placeholder = { Text("e.g., Save ₹5,00,000 Emergency Fund") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wizard_goal_title_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description & scope") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = reasonWhy,
                        onValueChange = { reasonWhy = it },
                        label = { Text("Personal 'Why' (motivation)") },
                        placeholder = { Text("Why does achieving this matter to your future self?") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Category & Horizon & Parent Hierarchy
            item {
                ApexCard {
                    Text("2. LIFE CATEGORY & HORIZON", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Time Horizon", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GoalHorizon.entries) { h ->
                            FilterChip(
                                selected = horizon == h,
                                onClick = {
                                    horizon = h
                                    durationDaysText = when (h) {
                                        GoalHorizon.DAILY -> "1"
                                        GoalHorizon.WEEKLY -> "7"
                                        GoalHorizon.MONTHLY -> "30"
                                        GoalHorizon.QUARTERLY -> "90"
                                        GoalHorizon.HALF_YEARLY -> "180"
                                        GoalHorizon.YEARLY -> "365"
                                        GoalHorizon.THREE_YEAR -> "1095"
                                        GoalHorizon.FIVE_YEAR -> "1825"
                                        else -> "3650"
                                    }
                                },
                                label = { Text(h.shortLabel) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Priority", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GoalPriority.entries) { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(p.label) }
                            )
                        }
                    }
                    if (state.goals.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Link to Parent Goal (Optional Hierarchy)", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = parentGoalId == null,
                                    onClick = { parentGoalId = null },
                                    label = { Text("Standalone") }
                                )
                            }
                            items(state.goals.take(10), key = { it.id }) { g ->
                                FilterChip(
                                    selected = parentGoalId == g.id,
                                    onClick = { parentGoalId = g.id },
                                    label = { Text(g.title.take(24)) }
                                )
                            }
                        }
                    }
                }
            }

            // Measurement & SMART criteria
            item {
                ApexCard {
                    Text("3. MEASURABLE TARGET & TIMELINE", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GoalMeasurementType.entries) { mt ->
                            FilterChip(
                                selected = measurementType == mt,
                                onClick = {
                                    measurementType = mt
                                    unit = if (mt == GoalMeasurementType.FINANCIAL) state.prefs.currencySymbol else mt.defaultUnit
                                    if (mt == GoalMeasurementType.FINANCIAL && financialType == FinancialGoalType.NONE) {
                                        financialType = FinancialGoalType.SAVINGS_TARGET
                                    }
                                },
                                label = { Text(mt.label) }
                            )
                        }
                    }
                    if (measurementType == GoalMeasurementType.FINANCIAL || measurementType == GoalMeasurementType.REDUCTION) {
                        Spacer(Modifier.height(8.dp))
                        Text("Financial Specialization", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(FinancialGoalType.entries) { ft ->
                                FilterChip(
                                    selected = financialType == ft,
                                    onClick = { financialType = ft },
                                    label = { Text(ft.label) }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = startingValText,
                            onValueChange = { startingValText = it },
                            label = { Text("Start") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = targetValText,
                            onValueChange = { targetValText = it },
                            label = { Text("Target") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Unit") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = durationDaysText,
                        onValueChange = { durationDaysText = it },
                        label = { Text("Target duration (days from today)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Mathematical Decomposition Preview
            item {
                ApexCard(accentGlow = cs.primary) {
                    Text("AUTOMATIC PACE BREAKDOWN (ESTIMATE)", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Monthly: ~${decompositionPreview.monthlyTarget} $unit  ·  Weekly: ~${decompositionPreview.weeklyTarget} $unit  ·  Daily: ~${decompositionPreview.dailyTarget} $unit",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = autoGenerateMilestones, onCheckedChange = { autoGenerateMilestones = it })
                        Text("Create 4 checkpoint milestones (25% / 50% / 75% / 100%)", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // Affirmation & Privacy
            item {
                ApexCard {
                    Text("4. ALIGNMENT & PRIVACY", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = affirmation,
                        onValueChange = { affirmation = it },
                        label = { Text("Goal-specific affirmation (optional)") },
                        placeholder = { Text("I take steady action each week to achieve this target.") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mark as Private Goal", style = MaterialTheme.typography.titleSmall)
                            Text("Hidden when Private Mode is enabled", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val today = state.todayEpochDay
                            val entity = GoalEntity(
                                title = title.trim(),
                                description = description.trim(),
                                categoryId = selectedCategoryId,
                                parentGoalId = parentGoalId,
                                horizon = horizon.name,
                                measurementType = measurementType.name,
                                status = GoalStatus.IN_PROGRESS.name,
                                priority = priority.name,
                                startDateEpochDay = today,
                                targetDateEpochDay = today + parsedDays,
                                startingValue = parsedStart,
                                currentValue = parsedStart,
                                targetValue = parsedTarget,
                                unit = unit.ifBlank { "units" },
                                reasonWhy = reasonWhy.trim(),
                                linkedAffirmation = affirmation.trim(),
                                financialType = financialType.name,
                                isPrivate = isPrivate
                            )
                            val initialMilestones = if (autoGenerateMilestones) decompositionPreview.suggestedMilestones else emptyList()
                            onSaveGoal(entity, initialMilestones) { ok -> if (ok) onBack() }
                        }
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("wizard_save_goal_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Save Goal & Milestones")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailsScreen(
    goalId: String,
    state: ApexUiState,
    obstaclesFlow: Flow<List<GoalObstacleEntity>>,
    onBack: () -> Unit,
    onLogProgress: (String, Double, String) -> Unit,
    onUpdateStatus: (String, GoalStatus) -> Unit,
    onReschedule: (String, Long) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onAddMilestone: (String, String, Double) -> Unit,
    onToggleMilestone: (MilestoneEntity) -> Unit,
    onDeleteMilestone: (String) -> Unit,
    onAddAction: (String, String?, Boolean) -> Unit,
    onToggleAction: (GoalActionEntity) -> Unit,
    onAddObstacle: (String, String, String) -> Unit,
    onDeleteObstacle: (String) -> Unit,
    onSpeakText: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val apex = LocalApexColors.current
    val goal = state.goals.firstOrNull { it.id == goalId }
    val obstacles by obstaclesFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    if (goal == null) {
        Scaffold(topBar = {
            TopAppBar(title = { Text("Goal Details") }, navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            })
        }) { inner ->
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                Text("Goal not found.")
            }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showLogDialog by remember { mutableStateOf(false) }
    var showMilestoneDialog by remember { mutableStateOf(false) }
    var showActionDialog by remember { mutableStateOf(false) }
    var showObstacleDialog by remember { mutableStateOf(false) }

    val milestones = state.milestones.filter { it.goalId == goal.id }
    val actions = state.actions.filter { it.goalId == goal.id }
    val history = state.progressEntries.filter { it.goalId == goal.id }
    val snap = state.progressForGoal(goal)
    val proj = state.projectionForGoal(goal)
    val ancestors = remember(state.goals, goal.id) { GoalHierarchyEngine.getAncestorChain(goal.id, state.goals) }
    val children = remember(state.goals, goal.id) { GoalHierarchyEngine.getChildren(goal.id, state.goals) }
    val cat = state.categories.firstOrNull { it.id == goal.categoryId }
    val catColor = parseHexColor(cat?.colorHex ?: "#A78BFA", cs.primary)

    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                title = { Text(goal.title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = {
                        onDeleteGoal(goal.id)
                        onBack()
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete goal", tint = cs.error)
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
            // Hero Progress Summary Card
            item {
                ApexCard(accentGlow = catColor) {
                    if (ancestors.isNotEmpty()) {
                        Text(
                            text = ancestors.joinToString(" → ") { it.title },
                            style = MaterialTheme.typography.labelSmall,
                            color = apex.gold
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AnimatedProgressRing(
                            percent = snap.displayPercent,
                            size = 84.dp,
                            strokeWidth = 8.dp,
                            accentColor = catColor,
                            reducedMotion = state.prefs.reducedMotion
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(label = goal.status.replace("_", " "), color = catColor)
                                StatusPill(label = goal.horizon.replace("_", " "), color = apex.gold)
                            }
                            Text(
                                text = "${ApexFormatters.formatMetric(goal.currentValue, goal.unit)} / ${ApexFormatters.formatMetric(goal.targetValue, goal.unit)}",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Target: ${ApexFormatters.formatEpochDay(goal.targetDateEpochDay)} (${proj.daysRemaining}d left)",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            if (snap.isOverachieved) {
                                Text(
                                    text = "Overachieved by +${snap.overachievementPercent.toInt()}%!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = apex.success
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showLogDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("Update Progress")
                        }
                        OutlinedButton(onClick = { onReschedule(goal.id, 30L) }) {
                            Text("+30d")
                        }
                        OutlinedButton(onClick = {
                            val next = if (goal.status == "ON_HOLD") GoalStatus.IN_PROGRESS else GoalStatus.ON_HOLD
                            onUpdateStatus(goal.id, next)
                        }) {
                            Text(if (goal.status == "ON_HOLD") "Resume" else "Pause")
                        }
                    }
                }
            }

            // Workspace Tabs
            item {
                val tabs = listOf("Overview", "Forecast", "Milestones (${milestones.size})", "Actions (${actions.size})", "Obstacles (${obstacles.size})")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tabs.indices.toList()) { idx ->
                        FilterChip(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            label = { Text(tabs[idx]) }
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    if (goal.reasonWhy.isNotBlank() || goal.description.isNotBlank()) {
                        item {
                            ApexCard {
                                Text("WHY THIS MATTERS", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                                Spacer(Modifier.height(6.dp))
                                if (goal.description.isNotBlank()) {
                                    Text(goal.description, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(6.dp))
                                }
                                if (goal.reasonWhy.isNotBlank()) {
                                    Text(goal.reasonWhy, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (goal.linkedAffirmation.isNotBlank()) {
                        item {
                            ApexCard(accentGlow = apex.manifestAccent) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("GOAL AFFIRMATION", style = MaterialTheme.typography.labelMedium, color = apex.manifestAccent)
                                    IconButton(onClick = { onSpeakText(goal.linkedAffirmation) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak", tint = cs.primary)
                                    }
                                }
                                Text(
                                    text = "“${goal.linkedAffirmation}”",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontStyle = FontStyle.Italic
                                )
                            }
                        }
                    }
                    if (children.isNotEmpty()) {
                        item {
                            ApexCard {
                                Text("CHILD GOALS IN HIERARCHY", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                                Spacer(Modifier.height(8.dp))
                                children.forEach { child ->
                                    Text("• ${child.title} (${child.horizon.replace("_", " ")})", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                    item {
                        ApexCard {
                            Text("PROGRESS FORMULA", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(snap.formulaUsed, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(10.dp))
                            if (goal.status != "COMPLETED") {
                                FilledTonalButton(
                                    onClick = { onUpdateStatus(goal.id, GoalStatus.COMPLETED) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Mark Goal Completed")
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        ApexCard(accentGlow = apex.career) {
                            Text("PROGRESS FORECAST (ESTIMATE)", style = MaterialTheme.typography.labelMedium, color = apex.career)
                            Spacer(Modifier.height(8.dp))
                            Text(proj.paceLabel, style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                            Spacer(Modifier.height(8.dp))
                            Text("Remaining: ${proj.remainingAmount} ${goal.unit}", style = MaterialTheme.typography.bodyMedium)
                            proj.requiredDailyAverage?.let {
                                Text("Required daily average: ~$it ${goal.unit}/day", style = MaterialTheme.typography.bodyMedium)
                            }
                            proj.requiredWeeklyEffort?.let {
                                Text("Required weekly pace: ~$it ${goal.unit}/week", style = MaterialTheme.typography.bodyMedium)
                            }
                            proj.requiredMonthlyContribution?.let {
                                Text("Required monthly pace: ~$it ${goal.unit}/month", style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.projection_disclaimer),
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    item {
                        Text("Progress Audit History (${history.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    items(history, key = { it.id }) { entry ->
                        ApexCard(contentPadding = PaddingValues(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${ApexFormatters.formatMetric(entry.previousValue, goal.unit)} → ${ApexFormatters.formatMetric(entry.newValue, goal.unit)}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    if (entry.deltaValue >= 0) "+${entry.deltaValue}" else "${entry.deltaValue}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (entry.deltaValue >= 0) apex.success else apex.warning
                                )
                            }
                            if (entry.note.isNotBlank()) {
                                Text(entry.note, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        ApexSectionHeader("Weighted Milestones", actionLabel = "+ Milestone", onAction = { showMilestoneDialog = true })
                    }
                    if (milestones.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Flag,
                                title = "Break this goal into milestones",
                                message = "Weighted checkpoints keep momentum clear and measurable.",
                                ctaLabel = "Add Milestone",
                                onCta = { showMilestoneDialog = true }
                            )
                        }
                    } else {
                        items(milestones, key = { it.id }) { m ->
                            ApexCard(
                                onClick = { onToggleMilestone(m) },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (m.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = m.title,
                                        tint = if (m.isCompleted) apex.success else cs.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.title, style = MaterialTheme.typography.bodyLarge)
                                        Text("Weight: ${m.weight}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteMilestone(m.id) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        ApexSectionHeader("Linked Daily Actions", actionLabel = "+ Action", onAction = { showActionDialog = true })
                    }
                    items(actions, key = { it.id }) { act ->
                        ApexCard(onClick = { onToggleAction(act) }, contentPadding = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(
                                    if (act.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = act.title,
                                    tint = if (act.isCompleted) apex.success else cs.primary
                                )
                                Text(act.title, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }

                else -> {
                    item {
                        ApexSectionHeader(
                            title = "Obstacle & If-Then Planner",
                            subtitle = "Mental contrasting: anticipate blockers before they arrive",
                            actionLabel = "+ Plan",
                            onAction = { showObstacleDialog = true }
                        )
                    }
                    if (obstacles.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Shield,
                                title = "Prepare an If-Then Plan",
                                message = "Example: If I only have 20 minutes after work, then I will complete one small sub-task.",
                                ctaLabel = "Add Obstacle Plan",
                                onCta = { showObstacleDialog = true }
                            )
                        }
                    } else {
                        items(obstacles, key = { it.id }) { obs ->
                            ApexCard(accentGlow = apex.warning) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    StatusPill(label = "IMPACT: ${obs.impact}", color = apex.warning)
                                    IconButton(onClick = { onDeleteObstacle(obs.id) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("Obstacle: ${obs.obstacle}", style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(4.dp))
                                Text("If-Then Plan: ${obs.ifThenPlan}", style = MaterialTheme.typography.bodyMedium, color = apex.success)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        var valStr by remember { mutableStateOf(goal.currentValue.toString()) }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text("Log Progress Update") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = valStr, onValueChange = { valStr = it }, label = { Text("New value (${goal.unit})") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Notes") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    valStr.toDoubleOrNull()?.let {
                        onLogProgress(goal.id, it, note)
                        showLogDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showLogDialog = false }) { Text("Cancel") } }
        )
    }

    if (showMilestoneDialog) {
        var title by remember { mutableStateOf("") }
        var weight by remember { mutableStateOf("1.0") }
        AlertDialog(
            onDismissRequest = { showMilestoneDialog = false },
            title = { Text("Add Milestone") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Milestone title") }, singleLine = true)
                    OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Weight (e.g., 1.0, 2.0)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onAddMilestone(goal.id, title, weight.toDoubleOrNull() ?: 1.0)
                        showMilestoneDialog = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showMilestoneDialog = false }) { Text("Cancel") } }
        )
    }

    if (showActionDialog) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showActionDialog = false },
            title = { Text("Add Linked Daily Action") },
            text = {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Next practical step") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onAddAction(title, goal.id, false)
                        showActionDialog = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showActionDialog = false }) { Text("Cancel") } }
        )
    }

    if (showObstacleDialog) {
        var obs by remember { mutableStateOf("") }
        var plan by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showObstacleDialog = false },
            title = { Text("Obstacle If-Then Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = obs, onValueChange = { obs = it }, label = { Text("Potential obstacle") })
                    OutlinedTextField(value = plan, onValueChange = { plan = it }, label = { Text("If-Then response") }, placeholder = { Text("If X happens, then I will...") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (obs.isNotBlank() && plan.isNotBlank()) {
                        onAddObstacle(goal.id, obs, plan)
                        showObstacleDialog = false
                    }
                }) { Text("Save Plan") }
            },
            dismissButton = { TextButton(onClick = { showObstacleDialog = false }) { Text("Cancel") } }
        )
    }
}
