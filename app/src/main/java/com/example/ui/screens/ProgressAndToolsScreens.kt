package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.database.BucketListItemEntity
import com.example.ui.components.*
import com.example.ui.theme.LocalApexColors
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.ApexUiState

@Composable
fun ProgressAnalyticsScreen(
    state: ApexUiState,
    initialTab: Int = 0,
    onSaveLifeBalance: (Map<String, Int>, String) -> Unit,
    onAddBucketItem: (String, String, Int?, Long) -> Unit,
    onToggleBucketItem: (BucketListItemEntity) -> Unit,
    onConvertBucketToGoal: (BucketListItemEntity) -> Unit,
    onDeleteBucketItem: (String) -> Unit,
    onSelectFocusPreset: (Int) -> Unit,
    onSetFocusGoal: (String?) -> Unit,
    onToggleFocusTimer: () -> Unit,
    onCompleteFocusEarly: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val apex = LocalApexColors.current

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0=Analytics, 1=Life Wheel, 2=Focus, 3=Bucket List, 4=Achievements
    var showBucketDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("progress_analytics_list"),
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
                    Text("PERSONAL GROWTH INTELLIGENCE", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                    Text("Progress & Balance", style = MaterialTheme.typography.displayMedium)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.action_settings))
                }
            }
        }

        item {
            val tabs = listOf("Analytics", "Life Wheel", "Focus Timer", "Bucket List", "Achievements")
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
                // Real Metrics Grid (zero fabricated records)
                item {
                    val activeCount = state.visibleGoals.count { it.status !in listOf("COMPLETED", "CANCELLED", "ARCHIVED") }
                    val completedCount = state.visibleGoals.count { it.status == "COMPLETED" }
                    val totalFocusMins = state.focusSessions.sumOf { it.completedMinutes }
                    val unlockedBadges = state.achievements.count { it.isUnlocked }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricTile("Active Goals", activeCount.toString(), cs.primary, Modifier.weight(1f))
                        MetricTile("Completed", completedCount.toString(), apex.success, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricTile("Focus Mins", totalFocusMins.toString(), apex.career, Modifier.weight(1f))
                        MetricTile("Rituals", state.manifestationSessions.size.toString(), apex.gold, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricTile("Journal Notes", state.visibleJournal.size.toString(), apex.manifestAccent, Modifier.weight(1f))
                        MetricTile("Milestones", state.milestones.count { it.isCompleted }.toString(), apex.finance, Modifier.weight(1f))
                    }
                    if (state.prefs.gamificationEnabled) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Achievements unlocked: $unlockedBadges / ${state.achievements.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                // Category Progress Breakdown
                item {
                    val catChartItems = remember(state.visibleGoals, state.categories, state.milestones) {
                        state.categories.mapNotNull { cat ->
                            val catGoals = state.visibleGoals.filter { it.categoryId == cat.id }
                            if (catGoals.isEmpty()) null
                            else {
                                val avg = catGoals.map { state.progressForGoal(it).displayPercent / 100f }.average().toFloat()
                                Triple("${cat.name} (${catGoals.size})", avg, parseHexColor(cat.colorHex, cs.primary))
                            }
                        }
                    }

                    ApexCard {
                        Text("CATEGORY PROGRESS", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                        Spacer(Modifier.height(10.dp))
                        if (catChartItems.isEmpty()) {
                            Text(
                                "Create goals across life categories to visualize your real progress distribution here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        } else {
                            CategoryProgressChart(items = catChartItems)
                        }
                    }
                }
            }

            1 -> {
                // Interactive Life Balance Wheel (Canvas Radar Chart)
                item {
                    val latest = state.lifeBalanceHistory.firstOrNull()
                    var scores by remember(latest?.id) {
                        mutableStateOf(
                            linkedMapOf(
                                "Career" to (latest?.career ?: 6),
                                "Finance" to (latest?.finance ?: 6),
                                "Health" to (latest?.health ?: 6),
                                "Family" to (latest?.family ?: 7),
                                "Relationships" to (latest?.relationships ?: 7),
                                "Growth" to (latest?.personalGrowth ?: 7),
                                "Recreation" to (latest?.recreation ?: 5),
                                "Purpose" to (latest?.purpose ?: 7),
                                "Environment" to (latest?.environment ?: 6),
                                "Emotional" to (latest?.emotionalWellbeing ?: 6)
                            )
                        )
                    }
                    var notes by remember { mutableStateOf("") }

                    ApexCard(accentGlow = cs.primary) {
                        Text("WHEEL OF LIFE", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                        Text(
                            stringResource(R.string.life_balance_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        LifeBalanceRadarChart(dimensions = scores.toList())
                        Spacer(Modifier.height(8.dp))
                        scores.forEach { (dim, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(96.dp))
                                Slider(
                                    value = value.toFloat(),
                                    onValueChange = { nv ->
                                        val next = LinkedHashMap(scores)
                                        next[dim] = nv.toInt()
                                        scores = next
                                    },
                                    valueRange = 0f..10f,
                                    steps = 9,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("$value", style = MaterialTheme.typography.labelLarge, color = apex.gold, modifier = Modifier.width(24.dp))
                            }
                        }
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Reflection notes (optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onSaveLifeBalance(scores, notes) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Life Balance Snapshot")
                        }
                    }
                }
            }

            2 -> {
                // Deep Focus Timer linked to Goals
                item {
                    val ft = state.focusTimer
                    val mins = ft.remainingSeconds / 60
                    val secs = ft.remainingSeconds % 60
                    val totalSecs = (ft.plannedMinutes * 60).coerceAtLeast(1)
                    val pct = ((totalSecs - ft.remainingSeconds).toFloat() / totalSecs.toFloat()) * 100f

                    ApexCard(accentGlow = apex.career) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text("DEEP FOCUS TIMER", style = MaterialTheme.typography.labelMedium, color = apex.career)
                            AnimatedProgressRing(
                                percent = pct,
                                size = 160.dp,
                                strokeWidth = 10.dp,
                                accentColor = apex.career,
                                reducedMotion = state.prefs.reducedMotion,
                                centerLabel = "%02d:%02d".format(mins, secs)
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf(15, 25, 45, 50, 60)) { p ->
                                    FilterChip(
                                        selected = ft.plannedMinutes == p,
                                        onClick = { onSelectFocusPreset(p) },
                                        label = { Text("${p}m") }
                                    )
                                }
                            }
                            if (state.visibleGoals.isNotEmpty()) {
                                Text("Link to Goal", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item {
                                        FilterChip(selected = ft.linkedGoalId == null, onClick = { onSetFocusGoal(null) }, label = { Text("General") })
                                    }
                                    items(state.visibleGoals.take(6), key = { it.id }) { g ->
                                        FilterChip(
                                            selected = ft.linkedGoalId == g.id,
                                            onClick = { onSetFocusGoal(g.id) },
                                            label = { Text(g.title.take(18)) }
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = onToggleFocusTimer, modifier = Modifier.weight(1f)) {
                                    Icon(if (ft.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (ft.isRunning) "Pause" else "Start Focus")
                                }
                                OutlinedButton(onClick = onCompleteFocusEarly) {
                                    Text("Log Now")
                                }
                            }
                        }
                    }
                }
                item {
                    Text("Recent Focus Sessions (${state.focusSessions.size})", style = MaterialTheme.typography.titleMedium)
                }
                items(state.focusSessions.take(8), key = { it.id }) { sess ->
                    val goalTitle = state.goals.firstOrNull { it.id == sess.linkedGoalId }?.title ?: "General Focus"
                    ApexCard(contentPadding = PaddingValues(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(goalTitle, style = MaterialTheme.typography.titleSmall)
                            StatusPill(label = "${sess.completedMinutes} min", color = apex.career)
                        }
                    }
                }
            }

            3 -> {
                // Personal Bucket List
                item {
                    ApexSectionHeader(
                        title = "Lifetime Bucket List",
                        subtitle = "Dream experiences you can promote into active goals anytime",
                        actionLabel = "+ Dream",
                        onAction = { showBucketDialog = true }
                    )
                }
                if (state.bucketList.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.FlightTakeoff,
                            title = "Capture your lifetime experiences",
                            message = "Places to visit, dream projects, books, skills, and adventures.",
                            ctaLabel = "Add Bucket List Item",
                            onCta = { showBucketDialog = true }
                        )
                    }
                } else {
                    items(state.bucketList, key = { it.id }) { item ->
                        ApexCard(accentGlow = if (item.isCompleted) apex.success else apex.gold) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(label = item.category, color = apex.gold)
                                Row {
                                    if (item.convertedGoalId == null && !item.isCompleted) {
                                        TextButton(onClick = { onConvertBucketToGoal(item) }) {
                                            Text("Make Goal")
                                        }
                                    }
                                    IconButton(onClick = { onToggleBucketItem(item) }) {
                                        Icon(
                                            if (item.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = "Toggle complete",
                                            tint = if (item.isCompleted) apex.success else cs.primary
                                        )
                                    }
                                    IconButton(onClick = { onDeleteBucketItem(item.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = cs.onSurfaceVariant)
                                    }
                                }
                            }
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            val meta = buildList {
                                item.targetYear?.let { add("Target $it") }
                                if (item.estimatedCostMinor > 0) add("Est. ${state.prefs.currencySymbol}${item.estimatedCostMinor / 100}")
                                if (item.convertedGoalId != null) add("Promoted to Active Goal")
                            }.joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(meta, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            else -> {
                // Achievement Gallery
                if (!state.prefs.gamificationEnabled) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.EmojiEvents,
                            title = "Achievements are paused",
                            message = "You disabled gamification in Settings. Re-enable anytime if you want milestone badges."
                        )
                    }
                } else {
                    items(state.achievements, key = { it.id }) { ach ->
                        ApexCard(
                            accentGlow = if (ach.isUnlocked) apex.gold else null,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    ApexFormatters.iconForKey(ach.iconKey),
                                    contentDescription = null,
                                    tint = if (ach.isUnlocked) apex.gold else cs.onSurfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.size(30.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ach.title, style = MaterialTheme.typography.titleMedium)
                                    Text(ach.description, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                StatusPill(
                                    label = if (ach.isUnlocked) "Earned" else "Locked",
                                    color = if (ach.isUnlocked) apex.success else cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBucketDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Travel") }
        var year by remember { mutableStateOf("2027") }
        var cost by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showBucketDialog = false },
            title = { Text("Add to Bucket List") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Experience or dream") }, singleLine = true)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Travel", "Experiences", "Career", "Skills", "Dream Home", "Books")) { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Target Year") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Est. Cost") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onAddBucketItem(title, category, year.toIntOrNull(), cost.toLongOrNull() ?: 0L)
                        showBucketDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showBucketDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    ApexCard(modifier = modifier, accentGlow = accent, contentPadding = PaddingValues(14.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
    }
}
