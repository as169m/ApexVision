package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ApexCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalApexColors
import com.example.ui.viewmodel.ApexUiState
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManifestRitualScreen(
    isMorning: Boolean,
    state: ApexUiState,
    onBack: () -> Unit,
    onSpeakText: (String) -> Unit,
    onAddAction: (String, Boolean) -> Unit,
    onCompleteRitual: (
        sessionType: String,
        durationMinutes: Int,
        intention: String,
        gratitudes: List<String>,
        notes: String
    ) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val apex = LocalApexColors.current
    val totalSteps = if (isMorning) 6 else 5
    var step by remember { mutableIntStateOf(0) }

    var breathSeconds by remember { mutableIntStateOf(60) }
    var breathRunning by remember { mutableStateOf(false) }

    var g1 by remember { mutableStateOf("") }
    var g2 by remember { mutableStateOf("") }
    var g3 by remember { mutableStateOf("") }
    var intention by remember { mutableStateOf(state.prefs.dailyIntention) }
    var action1 by remember { mutableStateOf("") }
    var action2 by remember { mutableStateOf("") }
    var eveningWins by remember { mutableStateOf("") }
    var eveningLesson by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    LaunchedEffect(breathRunning) {
        while (breathRunning && breathSeconds > 0) {
            delay(1000L)
            breathSeconds--
        }
        if (breathSeconds == 0) breathRunning = false
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                title = { Text(if (isMorning) "Morning Manifestation" else "Evening Reflection") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background)
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            LinearProgressIndicator(
                progress = { (step + 1).toFloat() / totalSteps.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isMorning) {
                    when (step) {
                        0 -> {
                            StatusPill(label = "STEP 1 OF 6 · CENTER YOURSELF", color = apex.gold)
                            Text("Take a Calm Minute", style = MaterialTheme.typography.displayMedium)
                            Text(
                                "Breathe in slowly for 4 seconds, hold 4 seconds, exhale 6 seconds. You may skip anytime.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                            ApexCard(accentGlow = apex.manifestAccent) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "%02d:%02d".format(breathSeconds / 60, breathSeconds % 60),
                                        style = MaterialTheme.typography.displayLarge,
                                        color = apex.gold
                                    )
                                    Button(onClick = { breathRunning = !breathRunning }) {
                                        Text(if (breathRunning) "Pause Breathing" else "Start Calm Timer")
                                    }
                                }
                            }
                        }

                        1 -> {
                            StatusPill(label = "STEP 2 OF 6 · REVIEW VISION", color = cs.primary)
                            Text("Your Personal North Star", style = MaterialTheme.typography.displayMedium)
                            ApexCard(accentGlow = apex.gold) {
                                Text(
                                    text = state.prefs.personalVision.ifBlank {
                                        "I am designing a purposeful life built through clarity, patience, and daily execution."
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontStyle = FontStyle.Italic
                                )
                            }
                        }

                        2 -> {
                            StatusPill(label = "STEP 3 OF 6 · AFFIRMATIONS", color = apex.manifestAccent)
                            Text("Speak With Grounded Belief", style = MaterialTheme.typography.displayMedium)
                            state.visibleAffirmations.take(4).forEach { aff ->
                                ApexCard(contentPadding = PaddingValues(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "“${aff.text}”",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontStyle = FontStyle.Italic,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { onSpeakText(aff.text) }) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Read aloud", tint = cs.primary)
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            StatusPill(label = "STEP 4 OF 6 · GRATITUDE", color = apex.success)
                            Text("Three Things You Appreciate", style = MaterialTheme.typography.displayMedium)
                            OutlinedTextField(value = g1, onValueChange = { g1 = it }, label = { Text("1. I am grateful for...") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = g2, onValueChange = { g2 = it }, label = { Text("2. Someone or something that helped me...") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = g3, onValueChange = { g3 = it }, label = { Text("3. A strength or opportunity I have today...") }, modifier = Modifier.fillMaxWidth())
                        }

                        4 -> {
                            StatusPill(label = "STEP 5 OF 6 · DAILY INTENTION", color = apex.gold)
                            Text("Set Your Anchor Intention", style = MaterialTheme.typography.displayMedium)
                            OutlinedTextField(
                                value = intention,
                                onValueChange = { intention = it },
                                label = { Text("Today I choose to focus on...") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        else -> {
                            StatusPill(label = "STEP 6 OF 6 · PRACTICAL ACTIONS", color = cs.primary)
                            Text("Turn Vision Into Action", style = MaterialTheme.typography.displayMedium)
                            Text(
                                "Add up to two concrete actions directly to today's dashboard.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            OutlinedTextField(value = action1, onValueChange = { action1 = it }, label = { Text("Priority Action #1 (optional)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = action2, onValueChange = { action2 = it }, label = { Text("Priority Action #2 (optional)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Session notes (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    // Evening Reflection
                    when (step) {
                        0 -> {
                            StatusPill(label = "STEP 1 OF 5 · ACCOMPLISHMENTS", color = apex.gold)
                            Text("What Did You Accomplish?", style = MaterialTheme.typography.displayMedium)
                            val doneCount = state.actions.count { it.isCompleted && it.scheduledDateEpochDay == state.todayEpochDay }
                            Text(
                                "You completed $doneCount scheduled daily actions today. Honor even small steps forward.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = eveningWins,
                                onValueChange = { eveningWins = it },
                                label = { Text("Wins & progress today") },
                                minLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        1 -> {
                            StatusPill(label = "STEP 2 OF 5 · GRATITUDE", color = apex.success)
                            Text("Evening Gratitude", style = MaterialTheme.typography.displayMedium)
                            OutlinedTextField(value = g1, onValueChange = { g1 = it }, label = { Text("A moment I appreciated today") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = g2, onValueChange = { g2 = it }, label = { Text("Progress I am proud of") }, modifier = Modifier.fillMaxWidth())
                        }

                        2 -> {
                            StatusPill(label = "STEP 3 OF 5 · LESSONS WITHOUT GUILT", color = cs.primary)
                            Text("What Did You Learn?", style = MaterialTheme.typography.displayMedium)
                            Text(
                                "Unfinished tasks are feedback, not failure. Note one insight calmly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = eveningLesson,
                                onValueChange = { eveningLesson = it },
                                label = { Text("Challenge faced & lesson learned") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        3 -> {
                            StatusPill(label = "STEP 4 OF 5 · TOMORROW'S STEP", color = apex.gold)
                            Text("One Clear Step for Tomorrow", style = MaterialTheme.typography.displayMedium)
                            OutlinedTextField(
                                value = intention,
                                onValueChange = { intention = it },
                                label = { Text("Tomorrow's intention") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = action1,
                                onValueChange = { action1 = it },
                                label = { Text("First practical action for tomorrow (optional)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        else -> {
                            StatusPill(label = "STEP 5 OF 5 · PEACEFUL CLOSE", color = apex.manifestAccent)
                            Text("Close the Day With Calm", style = MaterialTheme.typography.displayMedium)
                            ApexCard(accentGlow = apex.manifestAccent) {
                                Text(
                                    text = "“I release today's unfinished weight, appreciate what I gave, and rest ready for tomorrow.”",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontStyle = FontStyle.Italic
                                )
                            }
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("Closing reflection (optional)") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(onClick = { if (step > 0) step-- else onBack() }) {
                    Text(if (step > 0) "Back" else "Close")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (step < totalSteps - 1) {
                        TextButton(onClick = { step++ }) { Text("Skip") }
                    }
                    Button(
                        onClick = {
                            if (step < totalSteps - 1) {
                                step++
                            } else {
                                if (action1.isNotBlank()) onAddAction(action1, true)
                                if (action2.isNotBlank()) onAddAction(action2, false)
                                val combinedNotes = listOf(eveningWins, eveningLesson, notes)
                                    .filter { it.isNotBlank() }
                                    .joinToString("\n\n")
                                onCompleteRitual(
                                    if (isMorning) "MORNING" else "EVENING",
                                    if (isMorning) 5 else 5,
                                    intention,
                                    listOf(g1, g2, g3),
                                    combinedNotes
                                )
                                onBack()
                            }
                        }
                    ) {
                        Text(if (step < totalSteps - 1) "Next" else "Complete Ritual")
                    }
                }
            }
        }
    }
}
