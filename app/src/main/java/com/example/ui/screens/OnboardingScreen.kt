package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AppThemeId
import com.example.ui.theme.LocalApexColors
import com.example.ui.theme.paletteForTheme

@Composable
fun OnboardingScreen(
    onComplete: (
        name: String,
        vision: String,
        theme: AppThemeId,
        currency: String,
        morningTime: String,
        eveningTime: String
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var vision by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("₹") }
    var morningTime by remember { mutableStateOf("07:00") }
    var eveningTime by remember { mutableStateOf("21:00") }
    var selectedTheme by remember { mutableStateOf(AppThemeId.VISION_PURPLE) }

    val cs = MaterialTheme.colorScheme
    val apex = LocalApexColors.current

    Scaffold(
        containerColor = cs.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar with step dots and Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(4) { idx ->
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (idx == step) 28.dp else 8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (idx <= step) cs.primary else cs.surfaceVariant)
                        )
                    }
                }
                TextButton(
                    onClick = { onComplete(name, vision, selectedTheme, currency, morningTime, eveningTime) },
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Skip Setup", color = cs.onSurfaceVariant)
                }
            }

            // Content body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                when (step) {
                    0 -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(26.dp))
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_vision_horizon_1797288522318),
                                contentDescription = stringResource(R.string.cd_vision_hero),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, cs.background.copy(alpha = 0.85f))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(18.dp)
                            ) {
                                Text(
                                    text = "APEX VISION",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = apex.gold
                                )
                                Text(
                                    text = "Visualize. Believe. Act. Achieve.",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = Color.White
                                )
                            }
                        }

                        Text(
                            text = "Private, offline-first personal growth.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = cs.onBackground
                        )
                        Text(
                            text = "Connect long-term life visions to milestones, measurable daily actions, habits, and calm reflective rituals—kept privately on your device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Preferred name (optional)") },
                            placeholder = { Text("e.g., Aarav") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_name_input")
                        )
                    }

                    1 -> {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = apex.gold,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Define your North Star",
                            style = MaterialTheme.typography.displayMedium,
                            color = cs.onBackground
                        )
                        Text(
                            text = "Write a brief personal vision statement. You can refine it anytime in Life Vision.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = vision,
                            onValueChange = { vision = it },
                            label = { Text("My personal vision (optional)") },
                            placeholder = { Text("Build meaningful work, financial calm, and vibrant daily energy...") },
                            minLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_vision_input")
                        )

                        Text("Preferred currency for financial goals", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf("₹", "$", "€", "£").forEach { sym ->
                                FilterChip(
                                    selected = currency == sym,
                                    onClick = { currency = sym },
                                    label = { Text(sym, fontWeight = FontWeight.Bold) }
                                )
                            }
                        }
                    }

                    2 -> {
                        Text(
                            text = "Daily Rhythm",
                            style = MaterialTheme.typography.displayMedium,
                            color = cs.onBackground
                        )
                        Text(
                            text = "Choose gentle anchor times for your morning intention and evening reflection.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                        Text("Morning ritual time", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("06:00", "06:30", "07:00", "08:00").forEach { t ->
                                FilterChip(
                                    selected = morningTime == t,
                                    onClick = { morningTime = t },
                                    label = { Text(t) }
                                )
                            }
                        }
                        Text("Evening reflection time", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("20:00", "21:00", "21:30", "22:00").forEach { t ->
                                FilterChip(
                                    selected = eveningTime == t,
                                    onClick = { eveningTime = t },
                                    label = { Text(t) }
                                )
                            }
                        }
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

                    else -> {
                        Text(
                            text = "Choose Your Sanctuary",
                            style = MaterialTheme.typography.displayMedium,
                            color = cs.onBackground
                        )
                        Text(
                            text = "Pick an atmosphere—all 15 themes remain unlocked anytime in Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                        val featured = listOf(
                            AppThemeId.VISION_PURPLE,
                            AppThemeId.ROYAL_GOLD,
                            AppThemeId.MIDNIGHT_AMOLED,
                            AppThemeId.EMERALD_GROWTH,
                            AppThemeId.OCEAN_CALM,
                            AppThemeId.MINIMAL_WHITE
                        )
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.height(270.dp)
                        ) {
                            items(featured) { tid ->
                                val pal = paletteForTheme(tid)
                                val chosen = selectedTheme == tid
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(pal.surface)
                                        .border(
                                            width = if (chosen) 2.dp else 1.dp,
                                            color = if (chosen) pal.primary else pal.outline,
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                        .clickable { selectedTheme = tid }
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(pal.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (chosen) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = "Selected",
                                                    tint = pal.onPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = tid.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = pal.onBackground
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom navigation row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    OutlinedButton(onClick = { step-- }) {
                        Text("Back")
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                Button(
                    onClick = {
                        if (step < 3) step++
                        else onComplete(name, vision, selectedTheme, currency, morningTime, eveningTime)
                    },
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("onboarding_next_button")
                ) {
                    Text(if (step < 3) "Continue" else "Enter Apex Vision")
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}
