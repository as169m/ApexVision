package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.database.AffirmationEntity
import com.example.ui.components.*
import com.example.ui.theme.LocalApexColors
import com.example.ui.viewmodel.ApexUiState

@Composable
fun ManifestStudioScreen(
    state: ApexUiState,
    onOpenMorningRitual: () -> Unit,
    onOpenEveningRitual: () -> Unit,
    onOpenVisionBoards: () -> Unit,
    onAddAffirmation: (String, String, String) -> Unit,
    onToggleFavorite: (AffirmationEntity) -> Unit,
    onDeleteAffirmation: (String) -> Unit,
    onSpeakAffirmation: (AffirmationEntity) -> Unit,
    onSpeakPlaylist: (List<AffirmationEntity>) -> Unit,
    onStopAudio: () -> Unit,
    onSetTtsRate: (Float) -> Unit,
    onSetTtsLocale: (String) -> Unit,
    onSaveWritingSession: (String, String, String) -> Unit,
    onSaveFutureLetter: (String, String, Long, Boolean) -> Unit,
    onDeleteFutureLetter: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val apex = LocalApexColors.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Studio, 1=Affirmations & TTS, 2=3-6-9 Writing, 3=Future Letters
    var showAddAffDialog by remember { mutableStateOf(false) }
    var showLetterDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("manifest_studio_list"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Sanctuary Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.dp, apex.manifestAccent.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_manifest_sanctuary_1797288523220),
                    contentDescription = stringResource(R.string.cd_manifest_hero),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x40080C14), Color(0xEC080C14))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("MANIFESTATION SANCTUARY", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                    Text("Align Mind & Practical Action", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                    Text(
                        text = "${state.manifestationSessions.size} reflective sessions completed",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
        }

        // Studio Navigation Tabs
        item {
            val tabs = listOf("Rituals & Boards", "Affirmations & TTS", "3-6-9 Writing", "Future Letters")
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
                item {
                    ApexCard(onClick = onOpenMorningRitual, accentGlow = apex.gold) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = apex.gold, modifier = Modifier.size(30.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Morning Manifestation Ritual", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "8-step guided sequence: breathe, review vision, speak affirmations, gratitude, daily intention & 3 actions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                        }
                    }
                }
                item {
                    ApexCard(onClick = onOpenEveningRitual, accentGlow = cs.primary) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Icon(Icons.Rounded.NightsStay, contentDescription = null, tint = cs.primary, modifier = Modifier.size(30.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Evening Reflection & Release", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Nonjudgmental review of wins, lessons learned, gratitude, and one calm step for tomorrow.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                        }
                    }
                }
                item {
                    ApexCard(
                        onClick = onOpenVisionBoards,
                        accentGlow = apex.manifestAccent,
                        modifier = Modifier.testTag("open_vision_board_studio")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, tint = apex.manifestAccent, modifier = Modifier.size(30.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Digital Vision Board Studio", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${state.visibleBoards.size} boards · Drag-and-drop canvas, Photo Picker, goal cards & fullscreen slideshow.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                        }
                    }
                }
                item {
                    Surface(
                        color = cs.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.manifestation_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            1 -> {
                // TTS Controls Card
                item {
                    ApexCard(accentGlow = apex.manifestAccent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("AFFIRMATION AUDIO PLAYER", style = MaterialTheme.typography.labelMedium, color = apex.manifestAccent)
                            if (state.isTtsSpeaking) {
                                FilledTonalButton(onClick = onStopAudio) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Stop")
                                }
                            } else {
                                Button(onClick = { onSpeakPlaylist(state.visibleAffirmations.take(6)) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Play Playlist")
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Voice Language (Android TTS)", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("en-US" to "English", "hi-IN" to "Hindi", "mr-IN" to "Marathi").forEach { (tag, label) ->
                                FilterChip(
                                    selected = state.ttsLocaleTag == tag,
                                    onClick = { onSetTtsLocale(tag) },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Speech Pace: ${"%.2f".format(state.ttsRate)}x", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Slider(
                            value = state.ttsRate,
                            onValueChange = onSetTtsRate,
                            valueRange = 0.65f..1.35f
                        )
                    }
                }

                item {
                    ApexSectionHeader(
                        title = "Personal & Curated Affirmations",
                        subtitle = "${state.visibleAffirmations.size} affirmations",
                        actionLabel = "+ Create",
                        onAction = { showAddAffDialog = true }
                    )
                }

                items(state.visibleAffirmations, key = { it.id }) { aff ->
                    ApexCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(label = aff.category, color = apex.manifestAccent)
                            Row {
                                IconButton(onClick = { onSpeakAffirmation(aff) }) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak", tint = cs.primary)
                                }
                                IconButton(onClick = { onToggleFavorite(aff) }) {
                                    Icon(
                                        if (aff.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (aff.isFavorite) apex.gold else cs.onSurfaceVariant
                                    )
                                }
                                if (aff.isCustom) {
                                    IconButton(onClick = { onDeleteAffirmation(aff.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = cs.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        Text(
                            text = "“${aff.text}”",
                            style = MaterialTheme.typography.titleLarge,
                            fontStyle = FontStyle.Italic
                        )
                    }
                }
            }

            2 -> {
                // 3-6-9 & 5x55 Reflective Writing Studio
                item {
                    var selectedMethod by remember { mutableStateOf("3-6-9") }
                    var intention by remember { mutableStateOf(state.prefs.dailyIntention) }
                    var targetReps by remember { mutableIntStateOf(3) }
                    var completedReps by remember { mutableIntStateOf(0) }
                    var draftLine by remember { mutableStateOf("") }

                    ApexCard(accentGlow = apex.gold) {
                        Text("STRUCTURED REFLECTIVE WRITING", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedMethod == "3-6-9",
                                onClick = { selectedMethod = "3-6-9"; targetReps = 3; completedReps = 0 },
                                label = { Text("3-6-9 Method") }
                            )
                            FilterChip(
                                selected = selectedMethod == "5x55",
                                onClick = { selectedMethod = "5x55"; targetReps = 11; completedReps = 0 },
                                label = { Text("5×55 Flexible") }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Reflective writing helps clarify focus and intention. Repetitions are customizable and freely skippable—never a rigid rule.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        if (selectedMethod == "3-6-9") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(3 to "Morning (3×)", 6 to "Afternoon (6×)", 9 to "Evening (9×)").forEach { (n, lbl) ->
                                    FilterChip(
                                        selected = targetReps == n,
                                        onClick = { targetReps = n; completedReps = 0 },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = intention,
                            onValueChange = { intention = it },
                            label = { Text("Core intention statement") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (completedReps.toFloat() / targetReps.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Progress: $completedReps / $targetReps repetitions", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = draftLine,
                            onValueChange = { draftLine = it },
                            label = { Text("Write repetition #${completedReps + 1}") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    if (draftLine.isNotBlank() || intention.isNotBlank()) {
                                        completedReps = (completedReps + 1).coerceAtMost(targetReps)
                                        draftLine = ""
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Log Repetition")
                            }
                            FilledTonalButton(
                                onClick = {
                                    onSaveWritingSession(
                                        "METHOD_$selectedMethod",
                                        intention.ifBlank { "Reflective Writing" },
                                        "Completed $completedReps/$targetReps repetitions ($selectedMethod)"
                                    )
                                    completedReps = 0
                                }
                            ) {
                                Text("Save Session")
                            }
                        }
                    }
                }
            }

            else -> {
                // Letters to Future Self
                item {
                    ApexSectionHeader(
                        title = "Letters to Future Self",
                        subtitle = "App-level date seal for future reflection",
                        actionLabel = "+ Write Letter",
                        onAction = { showLetterDialog = true }
                    )
                }
                if (state.futureSelfLetters.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.MailOutline,
                            title = "Write to your future self",
                            message = "Capture your hopes, lessons, and current commitments, then schedule an opening date.",
                            ctaLabel = "Compose Letter",
                            onCta = { showLetterDialog = true }
                        )
                    }
                } else {
                    items(state.futureSelfLetters, key = { it.id }) { letter ->
                        val isLocked = letter.isSealed && state.todayEpochDay < letter.unlockDateEpochDay
                        ApexCard(accentGlow = if (isLocked) apex.gold else apex.success) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    label = if (isLocked) "SEALED UNTIL ${ApexFormatters.formatEpochDay(letter.unlockDateEpochDay)}" else "OPEN",
                                    color = if (isLocked) apex.gold else apex.success
                                )
                                IconButton(onClick = { onDeleteFutureLetter(letter.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete letter")
                                }
                            }
                            Text(letter.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            if (isLocked) {
                                Text(
                                    text = "Sealed for future opening (${letter.unlockDateEpochDay - state.todayEpochDay} days left). Note: app-level date sealing is a mindful reminder, not tamper-proof encryption.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            } else {
                                Text(letter.content, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAffDialog) {
        var prefix by remember { mutableStateOf("I am") }
        var body by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Personal Growth") }
        AlertDialog(
            onDismissRequest = { showAddAffDialog = false },
            title = { Text("Create Affirmation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("I am", "I choose", "I can", "I am becoming", "I commit to")) { p ->
                            FilterChip(selected = prefix == p, onClick = { prefix = p }, label = { Text(p) })
                        }
                    }
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Affirmation statement") },
                        placeholder = { Text("$prefix building consistent daily discipline.") },
                        minLines = 3
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (body.isNotBlank()) {
                        val full = if (body.trim().startsWith(prefix, ignoreCase = true)) body.trim() else "$prefix ${body.trim()}"
                        onAddAffirmation(full, category.ifBlank { "Personal Growth" }, prefix)
                        showAddAffDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddAffDialog = false }) { Text("Cancel") } }
        )
    }

    if (showLetterDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var days by remember { mutableStateOf("180") }
        var sealed by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showLetterDialog = false },
            title = { Text("Letter to Future Self") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Letter title") }, singleLine = true)
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Dear Future Me...") }, minLines = 4)
                    OutlinedTextField(value = days, onValueChange = { days = it }, label = { Text("Open after how many days?") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = sealed, onCheckedChange = { sealed = it })
                        Text("Seal until opening date", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        onSaveFutureLetter(title, content, days.toLongOrNull() ?: 180L, sealed)
                        showLetterDialog = false
                    }
                }) { Text("Save Letter") }
            },
            dismissButton = { TextButton(onClick = { showLetterDialog = false }) { Text("Cancel") } }
        )
    }
}
