package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.database.ApexSeedCatalog
import com.example.core.database.GoalEntity
import com.example.core.model.*
import com.example.ui.components.*
import com.example.ui.theme.LocalApexColors
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.ApexUiState
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun GoalsHubScreen(
    state: ApexUiState,
    onCreateGoal: () -> Unit,
    onOpenGoal: (String) -> Unit,
    onQuickLogProgress: (String, Double, String) -> Unit,
    onApplyTemplate: (GoalTemplate) -> Unit,
    onAddCategory: (String, String, String, String) -> Unit,
    onOpenHabits: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val apex = LocalApexColors.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=All, 1=Financial, 2=Templates, 3=Categories
    var selectedHorizon by remember { mutableStateOf<GoalHorizon?>(null) }
    var focusModeOnly by remember { mutableStateOf(false) }
    var progressGoalDialog by remember { mutableStateOf<GoalEntity?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }

    val filteredGoals = remember(state.visibleGoals, selectedHorizon, focusModeOnly) {
        state.visibleGoals
            .filter { selectedHorizon == null || it.horizon == selectedHorizon!!.name }
            .filter { !focusModeOnly || (it.priority in listOf("CRITICAL", "HIGH") && it.status !in listOf("COMPLETED", "ARCHIVED")) }
    }

    val financialGoals = remember(state.visibleGoals) {
        state.visibleGoals.filter { it.financialType != "NONE" || it.measurementType == GoalMeasurementType.FINANCIAL.name }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("goals_hub_list"),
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
                    Text("GOALS & ROADMAP", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                    Text("Multi-Horizon Goals", style = MaterialTheme.typography.displayMedium)
                }
                FilledTonalButton(
                    onClick = onOpenHabits,
                    modifier = Modifier.testTag("open_habits_from_goals")
                ) {
                    Icon(Icons.Rounded.Loop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Habits")
                }
            }
        }

        // Workspace mode tabs
        item {
            val tabs = listOf("All Goals", "Financial", "Templates", "Categories")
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
                // Horizon Filter Row
                item {
                    val horizons = listOf(
                        null,
                        GoalHorizon.LIFETIME,
                        GoalHorizon.FIVE_YEAR,
                        GoalHorizon.YEARLY,
                        GoalHorizon.QUARTERLY,
                        GoalHorizon.MONTHLY,
                        GoalHorizon.WEEKLY,
                        GoalHorizon.DAILY
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(horizons) { h ->
                            FilterChip(
                                selected = selectedHorizon == h,
                                onClick = { selectedHorizon = h },
                                label = { Text(h?.shortLabel ?: "All Horizons") }
                            )
                        }
                    }
                }

                // Focus Mode & Active Count Bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${filteredGoals.size} goals shown",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Focus Mode", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            Spacer(Modifier.width(6.dp))
                            Switch(checked = focusModeOnly, onCheckedChange = { focusModeOnly = it })
                        }
                    }
                }

                if (filteredGoals.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.TrackChanges,
                            title = "Start building your goal hierarchy",
                            message = "Set a lifetime vision, yearly milestone, monthly target, or daily goal—or pick a starter template.",
                            ctaLabel = "Create Goal",
                            onCta = onCreateGoal
                        )
                    }
                } else {
                    items(filteredGoals, key = { it.id }) { goal ->
                        GoalSummaryCard(
                            goal = goal,
                            state = state,
                            onOpen = { onOpenGoal(goal.id) },
                            onLogProgress = { progressGoalDialog = goal }
                        )
                    }
                }
            }

            1 -> {
                // Financial Goal Hub (Savings, Debt-Free, Income) using BigDecimal
                item {
                    val currency = state.prefs.currencySymbol
                    val savingsGoals = financialGoals.filter { it.financialType != FinancialGoalType.DEBT_REPAYMENT.name }
                    val debtGoals = financialGoals.filter { it.financialType == FinancialGoalType.DEBT_REPAYMENT.name }

                    val totalSaved = savingsGoals.fold(BigDecimal.ZERO) { acc, g ->
                        acc + BigDecimal.valueOf(g.currentValue)
                    }.setScale(0, RoundingMode.HALF_UP)
                    val totalTarget = savingsGoals.fold(BigDecimal.ZERO) { acc, g ->
                        acc + BigDecimal.valueOf(g.targetValue)
                    }.setScale(0, RoundingMode.HALF_UP)
                    val remainingDebt = debtGoals.fold(BigDecimal.ZERO) { acc, g ->
                        acc + BigDecimal.valueOf(g.currentValue)
                    }.setScale(0, RoundingMode.HALF_UP)

                    ApexCard(accentGlow = apex.finance) {
                        Text("FINANCIAL COMMAND CENTER", style = MaterialTheme.typography.labelMedium, color = apex.finance)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Recorded Progress", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                Text(
                                    "$currency$totalSaved",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = apex.finance,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Combined Target", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                Text("$currency$totalTarget", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                        if (debtGoals.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = cs.outline.copy(alpha = 0.3f))
                            Text(
                                "Tracked Debt Remaining: $currency$remainingDebt",
                                style = MaterialTheme.typography.bodyMedium,
                                color = apex.warning
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "All monetary sums use deterministic decimal math from your actual logged entries.",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                if (financialGoals.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Savings,
                            title = "No financial goals yet",
                            message = "Track an emergency fund, savings target, freelance income target, or debt-free payoff plan.",
                            ctaLabel = "Create Financial Goal",
                            onCta = onCreateGoal
                        )
                    }
                } else {
                    items(financialGoals, key = { it.id }) { goal ->
                        GoalSummaryCard(
                            goal = goal,
                            state = state,
                            onOpen = { onOpenGoal(goal.id) },
                            onLogProgress = { progressGoalDialog = goal }
                        )
                    }
                }
            }

            2 -> {
                item {
                    Text(
                        text = "Optional editable templates—tap any template to create a real goal you can customize.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                items(ApexSeedCatalog.goalTemplates, key = { it.id }) { tpl ->
                    ApexCard(accentGlow = cs.primary) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(label = "${tpl.horizon.shortLabel} · ${tpl.categoryName}", color = cs.primary)
                            TextButton(onClick = { onApplyTemplate(tpl) }) {
                                Text("Use Template")
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(tpl.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Includes ${tpl.sampleMilestones.size} starter milestones",
                            style = MaterialTheme.typography.labelSmall,
                            color = apex.gold
                        )
                    }
                }
            }

            else -> {
                item {
                    ApexSectionHeader(
                        title = "Life Categories",
                        subtitle = "Organize goals across every area of life",
                        actionLabel = "+ Category",
                        onAction = { showAddCategoryDialog = true }
                    )
                }
                items(state.categories, key = { it.id }) { cat ->
                    val col = parseHexColor(cat.colorHex, cs.primary)
                    val count = state.visibleGoals.count { it.categoryId == cat.id }
                    ApexCard(accentGlow = col, contentPadding = PaddingValues(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(ApexFormatters.iconForKey(cat.iconKey), contentDescription = null, tint = col)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cat.name, style = MaterialTheme.typography.titleMedium)
                                if (cat.description.isNotBlank()) {
                                    Text(cat.description, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                            }
                            StatusPill(label = "$count goals", color = col)
                        }
                    }
                }
            }
        }
    }

    progressGoalDialog?.let { goal ->
        var valueText by remember(goal.id) { mutableStateOf(goal.currentValue.toString()) }
        var note by remember(goal.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { progressGoalDialog = null },
            title = { Text("Update Progress") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(goal.title, style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { valueText = it },
                        label = { Text("New value (${goal.unit})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Progress note (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = valueText.toDoubleOrNull()
                    if (parsed != null) {
                        onQuickLogProgress(goal.id, parsed, note)
                        progressGoalDialog = null
                    }
                }) { Text("Save Update") }
            },
            dismissButton = {
                TextButton(onClick = { progressGoalDialog = null }) { Text("Cancel") }
            }
        )
    }

    if (showAddCategoryDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var selectedHex by remember { mutableStateOf("#A78BFA") }
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("New Life Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("#A78BFA", "#F5C76B", "#10B981", "#38BDF8", "#F472B6").forEach { hex ->
                            FilterChip(
                                selected = selectedHex == hex,
                                onClick = { selectedHex = hex },
                                label = { Text("●", color = parseHexColor(hex)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onAddCategory(name, selectedHex, desc, "")
                        showAddCategoryDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun GoalSummaryCard(
    goal: GoalEntity,
    state: ApexUiState,
    onOpen: () -> Unit,
    onLogProgress: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val apex = LocalApexColors.current
    val cat = state.categories.firstOrNull { it.id == goal.categoryId }
    val color = parseHexColor(cat?.colorHex ?: "#A78BFA", cs.primary)
    val snap = state.progressForGoal(goal)
    val proj = state.projectionForGoal(goal)
    val parent = state.goals.firstOrNull { it.id == goal.parentGoalId }

    ApexCard(
        onClick = onOpen,
        accentGlow = color,
        modifier = Modifier.testTag("goal_card_${goal.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimatedProgressRing(
                percent = snap.displayPercent,
                size = 62.dp,
                strokeWidth = 6.dp,
                accentColor = color,
                reducedMotion = state.prefs.reducedMotion
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(label = goal.horizon.replace("_", " "), color = color)
                    StatusPill(label = goal.priority, color = if (goal.priority == "CRITICAL") apex.warning else apex.gold)
                }
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (parent != null) {
                    Text(
                        text = "↳ Linked to: ${parent.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${ApexFormatters.formatMetric(goal.currentValue, goal.unit)} / ${ApexFormatters.formatMetric(goal.targetValue, goal.unit)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface
                )
                Text(
                    text = "${proj.daysRemaining}d remaining · ${proj.paceLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onLogProgress,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("+ Log")
            }
        }
    }
}
