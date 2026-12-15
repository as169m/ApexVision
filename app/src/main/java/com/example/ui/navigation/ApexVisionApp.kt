package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.ui.components.ApexCard
import com.example.ui.screens.*
import com.example.ui.theme.ApexVisionTheme
import com.example.ui.viewmodel.ApexUiState
import com.example.ui.viewmodel.ApexVisionViewModel

object ApexRoutes {
    const val TODAY = "today"
    const val GOALS = "goals"
    const val MANIFEST = "manifest"
    const val JOURNAL = "journal"
    const val PROGRESS = "progress"
    const val GOAL_CREATE = "goal_create"
    const val GOAL_DETAIL = "goal_detail/{goalId}"
    const val MORNING_RITUAL = "morning_ritual"
    const val EVENING_RITUAL = "evening_ritual"
    const val VISION_BOARDS = "vision_boards"
    const val HABITS = "habits"
    const val FOCUS_SHORTCUT = "progress_focus"
    const val SETTINGS = "settings"

    fun goalDetail(id: String) = "goal_detail/$id"
}

private data class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topDestinations = listOf(
    TopDestination(ApexRoutes.TODAY, "Today", Icons.Rounded.WbTwilight, Icons.Outlined.WbTwilight),
    TopDestination(ApexRoutes.GOALS, "Goals", Icons.Rounded.Flag, Icons.Outlined.Flag),
    TopDestination(ApexRoutes.MANIFEST, "Manifest", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    TopDestination(ApexRoutes.JOURNAL, "Journal", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    TopDestination(ApexRoutes.PROGRESS, "Progress", Icons.Rounded.Insights, Icons.Outlined.Insights)
)

@Composable
fun ApexVisionRoot(viewModel: ApexVisionViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ApexVisionTheme(
        themeId = state.prefs.selectedTheme,
        customAccentHex = state.prefs.customAccentHex,
        highContrast = state.prefs.highContrast
    ) {
        if (!state.isReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@ApexVisionTheme
        }

        if (state.isAppLocked) {
            PinLockScreen(
                onAttemptPin = { pin -> viewModel.unlockWithPin(pin) }
            )
            return@ApexVisionTheme
        }

        if (!state.prefs.onboardingCompleted) {
            OnboardingScreen(
                onComplete = { name, vision, theme, currency, morning, evening ->
                    viewModel.completeOnboarding(name, vision, theme, currency, morning, evening)
                }
            )
            return@ApexVisionTheme
        }

        ApexMainShell(state = state, viewModel = viewModel)
    }
}

@Composable
private fun ApexMainShell(
    state: ApexUiState,
    viewModel: ApexVisionViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showMainNav = currentRoute in topDestinations.map { it.route }

    val snackbarHostState = remember { SnackbarHostState() }
    var showSearchDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 640.dp

        Row(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            if (useRail && showMainNav) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                ) {
                    Spacer(Modifier.height(12.dp))
                    topDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTop(dest.route) },
                            icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.label) },
                            label = { Text(dest.label) }
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (showMainNav && (currentRoute == ApexRoutes.TODAY || currentRoute == ApexRoutes.GOALS)) {
                        FloatingActionButton(
                            onClick = { navController.navigate(ApexRoutes.GOAL_CREATE) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("universal_fab_add_goal")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Create new goal")
                        }
                    }
                },
                bottomBar = {
                    if (!useRail && showMainNav) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp
                        ) {
                            topDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTop(dest.route) },
                                    icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.label) },
                                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = ApexRoutes.TODAY,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable(ApexRoutes.TODAY) {
                        TodayDashboardScreen(
                            state = state,
                            onOpenGoal = { id -> navController.navigate(ApexRoutes.goalDetail(id)) },
                            onCreateGoal = { navController.navigate(ApexRoutes.GOAL_CREATE) },
                            onOpenMorningRitual = { navController.navigate(ApexRoutes.MORNING_RITUAL) },
                            onOpenEveningRitual = { navController.navigate(ApexRoutes.EVENING_RITUAL) },
                            onOpenFocus = { navController.navigate(ApexRoutes.FOCUS_SHORTCUT) },
                            onOpenVisionEditor = { navController.navigate(ApexRoutes.SETTINGS) },
                            onOpenSettings = { navController.navigate(ApexRoutes.SETTINGS) },
                            onOpenSearch = { showSearchDialog = true },
                            onSaveDailyIntention = viewModel::updateDailyIntention,
                            onAddQuickAction = { title, top -> viewModel.addAction(title, null, top) },
                            onToggleAction = viewModel::toggleAction,
                            onCycleHabit = viewModel::cycleHabitToday,
                            onSpeakAffirmation = viewModel::speakAffirmation,
                            onStopAudio = viewModel::stopSpeaking,
                            onToggleFavoriteAffirmation = viewModel::toggleFavoriteAffirmation
                        )
                    }

                    composable(ApexRoutes.GOALS) {
                        GoalsHubScreen(
                            state = state,
                            onCreateGoal = { navController.navigate(ApexRoutes.GOAL_CREATE) },
                            onOpenGoal = { id -> navController.navigate(ApexRoutes.goalDetail(id)) },
                            onQuickLogProgress = viewModel::recordGoalProgress,
                            onApplyTemplate = viewModel::createFromTemplate,
                            onAddCategory = viewModel::saveCategory,
                            onOpenHabits = { navController.navigate(ApexRoutes.HABITS) }
                        )
                    }

                    composable(ApexRoutes.MANIFEST) {
                        ManifestStudioScreen(
                            state = state,
                            onOpenMorningRitual = { navController.navigate(ApexRoutes.MORNING_RITUAL) },
                            onOpenEveningRitual = { navController.navigate(ApexRoutes.EVENING_RITUAL) },
                            onOpenVisionBoards = { navController.navigate(ApexRoutes.VISION_BOARDS) },
                            onAddAffirmation = { txt, cat, pref -> viewModel.addAffirmation(txt, cat, pref) },
                            onToggleFavorite = viewModel::toggleFavoriteAffirmation,
                            onDeleteAffirmation = viewModel::deleteAffirmation,
                            onSpeakAffirmation = viewModel::speakAffirmation,
                            onSpeakPlaylist = viewModel::speakAffirmationPlaylist,
                            onStopAudio = viewModel::stopSpeaking,
                            onSetTtsRate = viewModel::setTtsRate,
                            onSetTtsLocale = viewModel::setTtsLocale,
                            onSaveWritingSession = { type, intent, notes ->
                                viewModel.saveManifestationSession(type, 5, intent, emptyList(), notes)
                            },
                            onSaveFutureLetter = viewModel::saveFutureSelfLetter,
                            onDeleteFutureLetter = viewModel::deleteFutureSelfLetter
                        )
                    }

                    composable(ApexRoutes.JOURNAL) {
                        JournalScreen(
                            state = state,
                            onSaveEntry = viewModel::saveJournalEntry,
                            onDeleteEntry = viewModel::deleteJournalEntry
                        )
                    }

                    composable(ApexRoutes.PROGRESS) {
                        ProgressAnalyticsScreen(
                            state = state,
                            initialTab = 0,
                            onSaveLifeBalance = viewModel::saveLifeBalance,
                            onAddBucketItem = viewModel::addBucketItem,
                            onToggleBucketItem = viewModel::toggleBucketItem,
                            onConvertBucketToGoal = viewModel::convertBucketToGoal,
                            onDeleteBucketItem = viewModel::deleteBucketItem,
                            onSelectFocusPreset = { mins -> viewModel.selectFocusPreset(mins) },
                            onSetFocusGoal = viewModel::setFocusLinkedGoal,
                            onToggleFocusTimer = viewModel::toggleFocusTimer,
                            onCompleteFocusEarly = viewModel::completeFocusEarly,
                            onOpenSettings = { navController.navigate(ApexRoutes.SETTINGS) }
                        )
                    }

                    composable(ApexRoutes.FOCUS_SHORTCUT) {
                        ProgressAnalyticsScreen(
                            state = state,
                            initialTab = 2,
                            onSaveLifeBalance = viewModel::saveLifeBalance,
                            onAddBucketItem = viewModel::addBucketItem,
                            onToggleBucketItem = viewModel::toggleBucketItem,
                            onConvertBucketToGoal = viewModel::convertBucketToGoal,
                            onDeleteBucketItem = viewModel::deleteBucketItem,
                            onSelectFocusPreset = { mins -> viewModel.selectFocusPreset(mins) },
                            onSetFocusGoal = viewModel::setFocusLinkedGoal,
                            onToggleFocusTimer = viewModel::toggleFocusTimer,
                            onCompleteFocusEarly = viewModel::completeFocusEarly,
                            onOpenSettings = { navController.navigate(ApexRoutes.SETTINGS) }
                        )
                    }

                    composable(ApexRoutes.GOAL_CREATE) {
                        GoalCreationWizardScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onSaveGoal = viewModel::saveGoal
                        )
                    }

                    composable(
                        route = ApexRoutes.GOAL_DETAIL,
                        arguments = listOf(navArgument("goalId") { type = NavType.StringType })
                    ) { entry ->
                        val goalId = entry.arguments?.getString("goalId") ?: return@composable
                        GoalDetailsScreen(
                            goalId = goalId,
                            state = state,
                            obstaclesFlow = remember(goalId) { viewModel.observeObstacles(goalId) },
                            onBack = { navController.popBackStack() },
                            onLogProgress = viewModel::recordGoalProgress,
                            onUpdateStatus = viewModel::updateGoalStatus,
                            onReschedule = viewModel::rescheduleGoal,
                            onDeleteGoal = viewModel::deleteGoal,
                            onAddMilestone = viewModel::addMilestone,
                            onToggleMilestone = viewModel::toggleMilestone,
                            onDeleteMilestone = viewModel::deleteMilestone,
                            onAddAction = viewModel::addAction,
                            onToggleAction = viewModel::toggleAction,
                            onAddObstacle = { gId, obs, plan -> viewModel.addObstacle(gId, obs, plan) },
                            onDeleteObstacle = viewModel::deleteObstacle,
                            onSpeakText = viewModel::speakText
                        )
                    }

                    composable(ApexRoutes.MORNING_RITUAL) {
                        ManifestRitualScreen(
                            isMorning = true,
                            state = state,
                            onBack = { navController.popBackStack() },
                            onSpeakText = viewModel::speakText,
                            onAddAction = { t, top -> viewModel.addAction(t, null, top) },
                            onCompleteRitual = viewModel::saveManifestationSession
                        )
                    }

                    composable(ApexRoutes.EVENING_RITUAL) {
                        ManifestRitualScreen(
                            isMorning = false,
                            state = state,
                            onBack = { navController.popBackStack() },
                            onSpeakText = viewModel::speakText,
                            onAddAction = { t, top -> viewModel.addAction(t, null, top) },
                            onCompleteRitual = viewModel::saveManifestationSession
                        )
                    }

                    composable(ApexRoutes.VISION_BOARDS) {
                        VisionBoardStudioScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onCreateBoard = viewModel::createVisionBoard,
                            onDeleteBoard = viewModel::deleteVisionBoard,
                            onAddElement = viewModel::addVisionElement,
                            onMoveElement = viewModel::updateVisionElementPosition,
                            onDeleteElement = viewModel::deleteVisionElement,
                            onSpeakText = viewModel::speakText
                        )
                    }

                    composable(ApexRoutes.HABITS) {
                        HabitsStudioScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onAddHabit = viewModel::addHabit,
                            onCycleHabitToday = viewModel::cycleHabitToday,
                            onDeleteHabit = viewModel::deleteHabit
                        )
                    }

                    composable(ApexRoutes.SETTINGS) {
                        SettingsAndStudioScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onSelectTheme = viewModel::selectTheme,
                            onUpdateVision = viewModel::updateVision,
                            onUpdateCurrency = viewModel::updateCurrency,
                            onUpdateAccessibility = viewModel::updateAccessibility,
                            onUpdateDashboardCards = viewModel::updateDashboardCards,
                            onSetPrivateModeHidden = viewModel::setPrivateModeHidden,
                            onUpdatePin = viewModel::updatePin,
                            onSaveReminder = viewModel::saveReminder,
                            onToggleReminder = viewModel::toggleReminder,
                            onDeleteReminder = viewModel::deleteReminder,
                            onExportBackup = viewModel::exportBackup,
                            onImportBackup = viewModel::importBackup
                        )
                    }
                }
            }
        }
    }

    if (showSearchDialog) {
        UniversalSearchDialog(
            state = state,
            onDismiss = { showSearchDialog = false },
            onSelectGoal = { id ->
                showSearchDialog = false
                navController.navigate(ApexRoutes.goalDetail(id))
            }
        )
    }
}

@Composable
private fun PinLockScreen(
    onAttemptPin: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { inner ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            ApexCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                    Text("Apex Vision Locked", style = MaterialTheme.typography.headlineMedium)
                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            pin = it.filter { ch -> ch.isDigit() }.take(6)
                            error = false
                        },
                        label = { Text("Enter PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        isError = error,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error) {
                        Text("Incorrect PIN. Please try again.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            if (!onAttemptPin(pin)) error = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Unlock") }
                }
            }
        }
    }
}

@Composable
private fun UniversalSearchDialog(
    state: ApexUiState,
    onDismiss: () -> Unit,
    onSelectGoal: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val matchingGoals = remember(query, state.visibleGoals) {
        if (query.isBlank()) state.visibleGoals.take(5)
        else state.visibleGoals.filter {
            it.title.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true)
        }
    }
    val matchingAff = remember(query, state.visibleAffirmations) {
        if (query.isBlank()) emptyList()
        else state.visibleAffirmations.filter { it.text.contains(query, ignoreCase = true) }.take(3)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Search Apex Vision") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search goals & affirmations") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (matchingGoals.isEmpty() && matchingAff.isEmpty()) {
                    Text("No matching items found.", style = MaterialTheme.typography.bodySmall)
                } else {
                    matchingGoals.forEach { g ->
                        Surface(
                            onClick = { onSelectGoal(g.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(g.title, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    matchingAff.forEach { a ->
                        Text("“${a.text}”", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
