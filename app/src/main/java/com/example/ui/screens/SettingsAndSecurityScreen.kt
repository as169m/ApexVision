package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.database.ReminderRuleEntity
import com.example.core.model.AppThemeId
import com.example.engine.ReminderScheduler
import com.example.ui.components.ApexCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalApexColors
import com.example.ui.theme.paletteForTheme
import com.example.ui.viewmodel.ApexUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndStudioScreen(
    state: ApexUiState,
    onBack: () -> Unit,
    onSelectTheme: (AppThemeId, String?) -> Unit,
    onUpdateVision: (String, String) -> Unit,
    onUpdateCurrency: (String) -> Unit,
    onUpdateAccessibility: (Boolean, Boolean, Boolean) -> Unit,
    onUpdateDashboardCards: (Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onSetPrivateModeHidden: (Boolean) -> Unit,
    onUpdatePin: (String) -> Unit,
    onSaveReminder: (String, String, Int, Int, String, Boolean) -> Unit,
    onToggleReminder: (ReminderRuleEntity) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onExportBackup: (String, (Result<String>) -> Unit) -> Unit,
    onImportBackup: (String, String, (Result<String>) -> Unit) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val apex = LocalApexColors.current
    val context = LocalContext.current
    val prefs = state.prefs

    var showReminderDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var pendingExportPayload by remember { mutableStateOf<String?>(null) }
    var restorePassphrase by remember { mutableStateOf("") }
    var statusNote by remember { mutableStateOf<String?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        statusNote = if (granted) "Notification permission granted." else "Notification permission denied—you can enable it in Android Settings."
    }

    // Zero-permission SAF Backup Export
    val createBackupDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val data = pendingExportPayload
        if (uri != null && data != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(data.toByteArray(Charsets.UTF_8)) }
            }.onSuccess {
                statusNote = "Encrypted backup saved safely."
            }.onFailure {
                statusNote = "Backup write failed: ${it.message}"
            }
        }
        pendingExportPayload = null
    }

    // Zero-permission SAF Backup Import
    val openBackupDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && restorePassphrase.length >= 6) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (content != null) {
                onImportBackup(content, restorePassphrase) { res ->
                    statusNote = res.fold(
                        onSuccess = { it },
                        onFailure = { "Restore failed: check passphrase or file (${it.message})" }
                    )
                }
            }
        }
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                title = { Text("Studio Settings & Privacy") },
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
            contentPadding = PaddingValues(bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            statusNote?.let { msg ->
                item {
                    Surface(
                        color = cs.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = cs.onPrimaryContainer, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            // 15-Theme Gallery
            item {
                ApexCard(accentGlow = cs.primary) {
                    Text("15 APPLICATION THEMES", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AppThemeId.entries) { tid ->
                            val pal = paletteForTheme(tid, prefs.customAccentHex)
                            val active = prefs.selectedTheme == tid
                            Column(
                                modifier = Modifier
                                    .width(104.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(pal.surface)
                                    .border(if (active) 2.dp else 1.dp, if (active) pal.primary else pal.outline, RoundedCornerShape(16.dp))
                                    .clickable { onSelectTheme(tid, null) }
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(Modifier.size(18.dp).clip(CircleShape).background(pal.primary))
                                    Box(Modifier.size(18.dp).clip(CircleShape).background(pal.secondary))
                                }
                                Text(tid.displayName, style = MaterialTheme.typography.labelSmall, color = pal.onBackground, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Personal Vision & Currency
            item {
                var visionDraft by remember(prefs.personalVision) { mutableStateOf(prefs.personalVision) }
                var wordDraft by remember(prefs.yearlyThemeWord) { mutableStateOf(prefs.yearlyThemeWord) }
                ApexCard {
                    Text("LIFE VISION & CURRENCY", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = wordDraft,
                        onValueChange = { wordDraft = it },
                        label = { Text("Word of the Year") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = visionDraft,
                        onValueChange = { visionDraft = it },
                        label = { Text("Personal Vision Statement") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("₹", "$", "€", "£").forEach { sym ->
                                FilterChip(selected = prefs.currencySymbol == sym, onClick = { onUpdateCurrency(sym) }, label = { Text(sym) })
                            }
                        }
                        Button(onClick = { onUpdateVision(visionDraft, wordDraft) }) { Text("Save") }
                    }
                }
            }

            // Reminders & Notifications
            item {
                ApexCard(accentGlow = apex.career) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("REMINDERS & NOTIFICATIONS", style = MaterialTheme.typography.labelMedium, color = apex.career)
                        TextButton(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            showReminderDialog = true
                        }) { Text("+ Add") }
                    }
                    Text(
                        "Battery-respecting Android reminders. OS power-saving modes may gently adjust exact delivery times.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    if (state.reminders.isEmpty()) {
                        OutlinedButton(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            showReminderDialog = true
                        }) { Text("Schedule Morning / Goal Reminder") }
                    } else {
                        state.reminders.forEach { r ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${"%02d:%02d".format(r.hour, r.minute)} · ${r.title}", style = MaterialTheme.typography.titleSmall)
                                    Text(if (r.isPrivate) "Private lockscreen text" else r.body, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                Switch(checked = r.isEnabled, onCheckedChange = { onToggleReminder(r) })
                                IconButton(onClick = { onDeleteReminder(r.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reminder", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        ReminderScheduler.showImmediatePreviewNotification(
                            context,
                            "Apex Vision Reminder",
                            "Choose one meaningful step toward your goal today.",
                            false
                        )
                    }) { Text("Send Test Notification") }
                }
            }

            // Dashboard Customization
            item {
                ApexCard {
                    Text("TODAY DASHBOARD SECTIONS", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                    Spacer(Modifier.height(6.dp))
                    SettingToggle("Vision Hero Banner", prefs.showVisionBanner) {
                        onUpdateDashboardCards(it, prefs.showAffirmationCard, prefs.showTopPriorities, prefs.showHabitsCard, prefs.showQuoteCard, prefs.showFocusCard)
                    }
                    SettingToggle("Daily Affirmation Card", prefs.showAffirmationCard) {
                        onUpdateDashboardCards(prefs.showVisionBanner, it, prefs.showTopPriorities, prefs.showHabitsCard, prefs.showQuoteCard, prefs.showFocusCard)
                    }
                    SettingToggle("Top Priorities & Actions", prefs.showTopPriorities) {
                        onUpdateDashboardCards(prefs.showVisionBanner, prefs.showAffirmationCard, it, prefs.showHabitsCard, prefs.showQuoteCard, prefs.showFocusCard)
                    }
                    SettingToggle("Daily Habits Row", prefs.showHabitsCard) {
                        onUpdateDashboardCards(prefs.showVisionBanner, prefs.showAffirmationCard, prefs.showTopPriorities, it, prefs.showQuoteCard, prefs.showFocusCard)
                    }
                    SettingToggle("Focus Timer Shortcut", prefs.showFocusCard) {
                        onUpdateDashboardCards(prefs.showVisionBanner, prefs.showAffirmationCard, prefs.showTopPriorities, prefs.showHabitsCard, prefs.showQuoteCard, it)
                    }
                    SettingToggle("Motivational Perspective", prefs.showQuoteCard) {
                        onUpdateDashboardCards(prefs.showVisionBanner, prefs.showAffirmationCard, prefs.showTopPriorities, prefs.showHabitsCard, it, prefs.showFocusCard)
                    }
                }
            }

            // Privacy, PIN Lock & Accessibility
            item {
                ApexCard(accentGlow = apex.finance) {
                    Text("PRIVACY & ACCESSIBILITY", style = MaterialTheme.typography.labelMedium, color = apex.finance)
                    Spacer(Modifier.height(6.dp))
                    SettingToggle("Hide Private Goals & Journals", prefs.privateModeHidden, onSetPrivateModeHidden)
                    SettingToggle("Reduced Motion", prefs.reducedMotion) {
                        onUpdateAccessibility(it, prefs.highContrast, prefs.gamificationEnabled)
                    }
                    SettingToggle("High-Contrast Surface", prefs.highContrast) {
                        onUpdateAccessibility(prefs.reducedMotion, it, prefs.gamificationEnabled)
                    }
                    SettingToggle("Achievement Badges", prefs.gamificationEnabled) {
                        onUpdateAccessibility(prefs.reducedMotion, prefs.highContrast, it)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { showPinDialog = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (prefs.pinHash.isBlank()) "Set App PIN" else "Change / Clear PIN")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Note: App PIN protects screen entry locally. For portable file security, use Encrypted Offline Backup below.",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            // Encrypted Offline Backup & Restore (AES-256-GCM + SAF)
            item {
                ApexCard(accentGlow = apex.gold) {
                    Text("ENCRYPTED OFFLINE BACKUP (AES-256-GCM)", style = MaterialTheme.typography.labelMedium, color = apex.gold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Export or restore goals, habits, custom affirmations, and journals using authenticated PBKDF2 + AES-256-GCM encryption. Your passphrase is never stored inside the backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { showBackupDialog = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export")
                        }
                        OutlinedButton(onClick = { showRestoreDialog = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }
            }

            // About
            item {
                ApexCard {
                    Text("ABOUT APEX VISION", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                    Spacer(Modifier.height(4.dp))
                    Text("Apex Vision · Offline-First Personal Growth & Manifestation", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "100% local Room SQLite storage · No ads · No mandatory cloud account · Zero third-party tracking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showReminderDialog) {
        var title by remember { mutableStateOf("Morning Vision & Priorities") }
        var body by remember { mutableStateOf("Review your top 3 actions for today.") }
        var hourStr by remember { mutableStateOf("7") }
        var minStr by remember { mutableStateOf("0") }
        var isPrivate by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = { Text("Schedule Daily Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = hourStr, onValueChange = { hourStr = it }, label = { Text("Hour (0-23)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minStr, onValueChange = { minStr = it }, label = { Text("Min (0-59)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isPrivate, onCheckedChange = { isPrivate = it })
                        Text("Hide message content on lock screen", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveReminder(title, body, (hourStr.toIntOrNull() ?: 7).coerceIn(0, 23), (minStr.toIntOrNull() ?: 0).coerceIn(0, 59), "DAILY", isPrivate)
                    showReminderDialog = false
                }) { Text("Schedule") }
            },
            dismissButton = { TextButton(onClick = { showReminderDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("App Lock PIN") },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("4–6 digit PIN (leave empty to remove)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (pin.isEmpty() || pin.length >= 4) {
                        onUpdatePin(pin)
                        showPinDialog = false
                    }
                }) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
        )
    }

    if (showBackupDialog) {
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("Encrypt Offline Backup") },
            text = {
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("Recovery passphrase (min 6 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    enabled = pass.length >= 6,
                    onClick = {
                        onExportBackup(pass) { res ->
                            res.onSuccess { encrypted ->
                                pendingExportPayload = encrypted
                                createBackupDocLauncher.launch("apex_vision_backup.apexenc")
                            }.onFailure {
                                statusNote = "Encryption error: ${it.message}"
                            }
                        }
                        showBackupDialog = false
                    }
                ) { Text("Choose Save File") }
            },
            dismissButton = { TextButton(onClick = { showBackupDialog = false }) { Text("Cancel") } }
        )
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Restore Encrypted Backup") },
            text = {
                OutlinedTextField(
                    value = restorePassphrase,
                    onValueChange = { restorePassphrase = it },
                    label = { Text("Backup passphrase") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    enabled = restorePassphrase.length >= 6,
                    onClick = {
                        showRestoreDialog = false
                        openBackupDocLauncher.launch(arrayOf("*/*"))
                    }
                ) { Text("Select Backup File") }
            },
            dismissButton = { TextButton(onClick = { showRestoreDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
