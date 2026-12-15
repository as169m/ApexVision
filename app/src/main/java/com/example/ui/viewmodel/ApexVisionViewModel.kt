package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.database.*
import com.example.core.datastore.UserPrefs
import com.example.core.model.*
import com.example.data.repository.ApexVisionRepository
import com.example.engine.AffirmationTtsPlayer
import com.example.engine.GoalProgressEngine
import com.example.engine.HabitAnalyticsEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class FocusTimerState(
    val plannedMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val linkedGoalId: String? = null,
    val startedAtMillis: Long = 0L
)

data class ApexUiState(
    val isReady: Boolean = false,
    val prefs: UserPrefs = UserPrefs(),
    val todayEpochDay: Long = System.currentTimeMillis() / 86_400_000L,
    val isAppLocked: Boolean = false,
    val categories: List<LifeCategoryEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val milestones: List<MilestoneEntity> = emptyList(),
    val actions: List<GoalActionEntity> = emptyList(),
    val progressEntries: List<GoalProgressEntryEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitCompletions: List<HabitCompletionEntity> = emptyList(),
    val affirmations: List<AffirmationEntity> = emptyList(),
    val manifestationSessions: List<ManifestationSessionEntity> = emptyList(),
    val futureSelfLetters: List<FutureSelfLetterEntity> = emptyList(),
    val visionBoards: List<VisionBoardEntity> = emptyList(),
    val visionBoardElements: List<VisionBoardElementEntity> = emptyList(),
    val journalEntries: List<JournalEntryEntity> = emptyList(),
    val lifeBalanceHistory: List<LifeBalanceEntity> = emptyList(),
    val bucketList: List<BucketListItemEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val reminders: List<ReminderRuleEntity> = emptyList(),
    val focusTimer: FocusTimerState = FocusTimerState(),
    val isTtsSpeaking: Boolean = false,
    val ttsRate: Float = 0.92f,
    val ttsLocaleTag: String = "en-US",
    val snackbarMessage: String? = null
) {
    val visibleGoals: List<GoalEntity>
        get() = if (prefs.privateModeHidden) goals.filter { !it.isPrivate } else goals

    val visibleJournal: List<JournalEntryEntity>
        get() = if (prefs.privateModeHidden) journalEntries.filter { !it.isPrivate } else journalEntries

    val visibleAffirmations: List<AffirmationEntity>
        get() = if (prefs.privateModeHidden) affirmations.filter { !it.isPrivate } else affirmations

    val visibleBoards: List<VisionBoardEntity>
        get() = if (prefs.privateModeHidden) visionBoards.filter { !it.isPrivate } else visionBoards

    fun progressForGoal(goal: GoalEntity): GoalProgressSnapshot {
        val goalMilestones = milestones.filter { it.goalId == goal.id }
        return GoalProgressEngine.calculateProgress(goal, goalMilestones)
    }

    fun projectionForGoal(goal: GoalEntity): GoalProjection {
        val snap = progressForGoal(goal)
        return GoalProgressEngine.calculateProjection(goal, todayEpochDay, snap)
    }

    fun analyticsForHabit(habitId: String): HabitAnalyticsSnapshot {
        return HabitAnalyticsEngine.analyze(habitId, habitCompletions, todayEpochDay)
    }
}

class ApexVisionViewModel(
    private val repo: ApexVisionRepository,
    val ttsPlayer: AffirmationTtsPlayer
) : ViewModel() {

    private val _focusTimer = MutableStateFlow(FocusTimerState())
    private val _snackbar = MutableStateFlow<String?>(null)
    private val _pinUnlockedSession = MutableStateFlow(false)
    private var timerJob: Job? = null

    private val coreFlowA = combine(
        repo.preferences.prefsFlow,
        repo.categories,
        repo.goals,
        repo.milestones,
        repo.actions
    ) { prefs, cats, goals, miles, acts ->
        Quint(prefs, cats, goals, miles, acts)
    }

    private val coreFlowB = combine(
        repo.progressEntries,
        repo.habits,
        repo.habitCompletions,
        repo.affirmations,
        repo.manifestationSessions
    ) { prog, habits, comp, aff, sess ->
        Quint(prog, habits, comp, aff, sess)
    }

    private val coreFlowC = combine(
        repo.futureSelfLetters,
        repo.visionBoards,
        repo.visionBoardElements,
        repo.journalEntries,
        repo.lifeBalanceHistory
    ) { letters, boards, els, journal, bal ->
        Quint(letters, boards, els, journal, bal)
    }

    private val coreFlowD = combine(
        repo.bucketList,
        repo.focusSessions,
        repo.achievements,
        repo.reminders,
        _focusTimer
    ) { bucket, focus, ach, rem, timer ->
        Quint(bucket, focus, ach, rem, timer)
    }

    private val uiFlagsFlow = combine(
        ttsPlayer.isSpeaking,
        ttsPlayer.speechRate,
        ttsPlayer.selectedLocaleTag,
        _snackbar,
        _pinUnlockedSession
    ) { speaking, rate, locale, snack, unlocked ->
        Quint(speaking, rate, locale, snack, unlocked)
    }

    val uiState: StateFlow<ApexUiState> = combine(
        coreFlowA,
        coreFlowB,
        coreFlowC,
        coreFlowD,
        uiFlagsFlow
    ) { a, b, c, d, flags ->
        val prefs = a.first
        val locked = prefs.pinHash.isNotBlank() && !flags.fifth
        ApexUiState(
            isReady = true,
            prefs = prefs,
            todayEpochDay = System.currentTimeMillis() / 86_400_000L,
            isAppLocked = locked,
            categories = a.second,
            goals = a.third,
            milestones = a.fourth,
            actions = a.fifth,
            progressEntries = b.first,
            habits = b.second,
            habitCompletions = b.third,
            affirmations = b.fourth,
            manifestationSessions = b.fifth,
            futureSelfLetters = c.first,
            visionBoards = c.second,
            visionBoardElements = c.third,
            journalEntries = c.fourth,
            lifeBalanceHistory = c.fifth,
            bucketList = d.first,
            focusSessions = d.second,
            achievements = d.third,
            reminders = d.fourth,
            focusTimer = d.fifth,
            isTtsSpeaking = flags.first,
            ttsRate = flags.second,
            ttsLocaleTag = flags.third,
            snackbarMessage = flags.fourth
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ApexUiState()
    )

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
    }

    fun clearSnackbar() {
        _snackbar.value = null
    }

    fun showMessage(msg: String) {
        _snackbar.value = msg
    }

    fun unlockWithPin(pin: String): Boolean {
        val hash = uiState.value.prefs.pinHash
        val ok = repo.preferences.verifyPin(pin, hash)
        if (ok) _pinUnlockedSession.value = true
        return ok
    }

    // Onboarding & Preferences
    fun completeOnboarding(
        name: String,
        vision: String,
        theme: AppThemeId,
        currency: String,
        morningTime: String,
        eveningTime: String
    ) = viewModelScope.launch {
        repo.preferences.completeOnboarding(name, vision, theme, currency, morningTime, eveningTime)
    }

    fun updateVision(vision: String, yearlyWord: String) = viewModelScope.launch {
        repo.preferences.updateVision(vision, yearlyWord)
        showMessage("Personal life vision updated")
    }

    fun updateDailyIntention(intention: String) = viewModelScope.launch {
        repo.preferences.updateDailyIntention(intention)
        showMessage("Daily intention saved")
    }

    fun selectTheme(theme: AppThemeId, customAccentHex: String? = null) = viewModelScope.launch {
        repo.preferences.updateTheme(theme, customAccentHex)
    }

    fun updateCurrency(symbol: String) = viewModelScope.launch {
        repo.preferences.updateCurrency(symbol)
    }

    fun updateAccessibility(reducedMotion: Boolean, highContrast: Boolean, gamification: Boolean) =
        viewModelScope.launch {
            repo.preferences.updateAccessibility(reducedMotion, highContrast, gamification)
        }

    fun updateDashboardCards(
        vision: Boolean,
        affirmation: Boolean,
        priorities: Boolean,
        habits: Boolean,
        quote: Boolean,
        focus: Boolean
    ) = viewModelScope.launch {
        repo.preferences.updateDashboardCards(vision, affirmation, priorities, habits, quote, focus)
    }

    fun setPrivateModeHidden(hidden: Boolean) = viewModelScope.launch {
        repo.preferences.setPrivateModeHidden(hidden)
    }

    fun updatePin(newPin: String) = viewModelScope.launch {
        repo.preferences.setPin(newPin)
        _pinUnlockedSession.value = true
        showMessage(if (newPin.isBlank()) "PIN lock removed" else "App PIN lock enabled")
    }

    // Categories
    fun saveCategory(name: String, colorHex: String, description: String, visionStatement: String) =
        viewModelScope.launch {
            if (name.isBlank()) return@launch
            repo.saveCategory(
                LifeCategoryEntity(
                    name = name.trim(),
                    iconKey = "star",
                    colorHex = colorHex,
                    description = description.trim(),
                    visionStatement = visionStatement.trim(),
                    sortOrder = uiState.value.categories.size
                )
            )
            showMessage("Category \"$name\" added")
        }

    // Goals
    fun saveGoal(goal: GoalEntity, initialMilestones: List<String> = emptyList(), onDone: (Boolean) -> Unit = {}) =
        viewModelScope.launch {
            val result = repo.saveGoal(goal, initialMilestones)
            result.onSuccess {
                showMessage("Goal saved: ${it.title}")
                onDone(true)
            }.onFailure {
                showMessage(it.message ?: "Unable to save goal")
                onDone(false)
            }
        }

    fun createFromTemplate(template: GoalTemplate) = viewModelScope.launch {
        val catId = uiState.value.categories.firstOrNull {
            it.name.equals(template.categoryName, ignoreCase = true)
        }?.id ?: uiState.value.categories.firstOrNull()?.id ?: "cat_growth"
        val today = uiState.value.todayEpochDay
        val days = when (template.horizon) {
            GoalHorizon.QUARTERLY -> 90L
            GoalHorizon.MONTHLY -> 30L
            GoalHorizon.WEEKLY -> 7L
            else -> 365L
        }
        val starting = if (template.measurementType == GoalMeasurementType.REDUCTION) 100000.0 else 0.0
        val goal = GoalEntity(
            title = template.title,
            description = template.description,
            categoryId = catId,
            horizon = template.horizon.name,
            measurementType = template.measurementType.name,
            status = GoalStatus.IN_PROGRESS.name,
            priority = GoalPriority.HIGH.name,
            startDateEpochDay = today,
            targetDateEpochDay = today + days,
            startingValue = starting,
            currentValue = starting,
            targetValue = template.targetValue,
            unit = if (template.unit == "₹") uiState.value.prefs.currencySymbol else template.unit,
            linkedAffirmation = template.sampleAffirmation,
            financialType = template.financialType.name
        )
        repo.saveGoal(goal, template.sampleMilestones)
        showMessage("Created goal from template: ${template.title}")
    }

    fun recordGoalProgress(goalId: String, newValue: Double, note: String) = viewModelScope.launch {
        repo.recordGoalProgress(goalId, newValue, note)
        showMessage("Progress logged")
    }

    fun updateGoalStatus(goalId: String, status: GoalStatus) = viewModelScope.launch {
        repo.updateGoalStatus(goalId, status.name)
        showMessage("Status updated to ${status.label}")
    }

    fun rescheduleGoal(goalId: String, extraDays: Long) = viewModelScope.launch {
        val goal = uiState.value.goals.firstOrNull { it.id == goalId } ?: return@launch
        val base = maxOf(goal.targetDateEpochDay, uiState.value.todayEpochDay)
        repo.rescheduleGoal(goalId, base + extraDays)
        showMessage("Goal rescheduled by +$extraDays days")
    }

    fun deleteGoal(id: String) = viewModelScope.launch {
        repo.deleteGoal(id)
        showMessage("Goal deleted")
    }

    // Milestones & Actions & Obstacles
    fun addMilestone(goalId: String, title: String, weight: Double = 1.0) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        val count = uiState.value.milestones.count { it.goalId == goalId }
        repo.saveMilestone(
            MilestoneEntity(goalId = goalId, title = title.trim(), weight = weight.coerceAtLeast(0.1), sortOrder = count)
        )
    }

    fun toggleMilestone(m: MilestoneEntity) = viewModelScope.launch { repo.toggleMilestone(m) }
    fun deleteMilestone(id: String) = viewModelScope.launch { repo.deleteMilestone(id) }

    fun addAction(title: String, goalId: String? = null, isTopPriority: Boolean = false) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        repo.saveAction(
            GoalActionEntity(
                goalId = goalId,
                title = title.trim(),
                scheduledDateEpochDay = uiState.value.todayEpochDay,
                isTopPriority = isTopPriority
            )
        )
    }

    fun toggleAction(action: GoalActionEntity) = viewModelScope.launch { repo.toggleAction(action) }
    fun deleteAction(id: String) = viewModelScope.launch { repo.deleteAction(id) }

    fun observeObstacles(goalId: String): Flow<List<GoalObstacleEntity>> = repo.observeObstaclesForGoal(goalId)

    fun addObstacle(goalId: String, obstacle: String, ifThenPlan: String, impact: String = "High") =
        viewModelScope.launch {
            if (obstacle.isBlank() || ifThenPlan.isBlank()) return@launch
            repo.saveObstacle(
                GoalObstacleEntity(
                    goalId = goalId,
                    obstacle = obstacle.trim(),
                    ifThenPlan = ifThenPlan.trim(),
                    impact = impact
                )
            )
            showMessage("If-Then obstacle plan saved")
        }

    fun deleteObstacle(id: String) = viewModelScope.launch { repo.deleteObstacle(id) }

    // Habits
    fun addHabit(name: String, routineGroup: String, linkedGoalId: String?, colorHex: String) = viewModelScope.launch {
        if (name.isBlank()) return@launch
        repo.saveHabit(
            HabitEntity(
                name = name.trim(),
                routineGroup = routineGroup,
                linkedGoalId = linkedGoalId,
                colorHex = colorHex
            )
        )
        showMessage("Habit added")
    }

    fun deleteHabit(id: String) = viewModelScope.launch { repo.deleteHabit(id) }

    fun cycleHabitToday(habitId: String) = viewModelScope.launch {
        val today = uiState.value.todayEpochDay
        val current = uiState.value.habitCompletions.firstOrNull { it.habitId == habitId && it.epochDay == today }
        val next = when (current?.status) {
            null -> HabitCompletionStatus.COMPLETED
            HabitCompletionStatus.COMPLETED.name -> HabitCompletionStatus.SKIPPED
            else -> null
        }
        repo.setHabitDayStatus(habitId, today, next)
    }

    // Affirmations & Manifestation
    fun addAffirmation(text: String, category: String, formatPrefix: String, linkedGoalId: String? = null) =
        viewModelScope.launch {
            if (text.isBlank()) return@launch
            repo.saveAffirmation(
                AffirmationEntity(
                    text = text.trim(),
                    category = category,
                    formatPrefix = formatPrefix,
                    linkedGoalId = linkedGoalId,
                    isCustom = true
                )
            )
            showMessage("Affirmation saved")
        }

    fun toggleFavoriteAffirmation(a: AffirmationEntity) = viewModelScope.launch { repo.toggleFavoriteAffirmation(a) }
    fun deleteAffirmation(id: String) = viewModelScope.launch { repo.deleteAffirmation(id) }

    fun speakAffirmation(a: AffirmationEntity) {
        ttsPlayer.speak(a.text)
        viewModelScope.launch { repo.recordAffirmationSpoken(a) }
    }

    fun speakText(text: String) = ttsPlayer.speak(text)
    fun speakAffirmationPlaylist(items: List<AffirmationEntity>) = ttsPlayer.speakPlaylist(items.map { it.text })
    fun stopSpeaking() = ttsPlayer.stop()
    fun setTtsRate(rate: Float) = ttsPlayer.setRate(rate)
    fun setTtsLocale(tag: String) = ttsPlayer.setLocale(tag)

    fun saveManifestationSession(
        sessionType: String,
        durationMinutes: Int,
        intention: String,
        gratitudes: List<String>,
        notes: String
    ) = viewModelScope.launch {
        val today = uiState.value.todayEpochDay
        repo.saveManifestationSession(
            ManifestationSessionEntity(
                sessionType = sessionType,
                epochDay = today,
                durationMinutes = durationMinutes,
                intentionText = intention.trim(),
                gratitudeItemsPipe = gratitudes.filter { it.isNotBlank() }.joinToString("|"),
                reflectionNotes = notes.trim()
            )
        )
        if (intention.isNotBlank()) {
            repo.preferences.updateDailyIntention(intention.trim())
        }
        if (gratitudes.any { it.isNotBlank() }) {
            repo.saveJournalEntry(
                JournalEntryEntity(
                    title = "$sessionType Gratitude & Intention",
                    content = buildString {
                        if (intention.isNotBlank()) append("Intention: $intention\n\n")
                        append("Gratitude:\n")
                        gratitudes.filter { it.isNotBlank() }.forEachIndexed { idx, g ->
                            append("${idx + 1}. $g\n")
                        }
                        if (notes.isNotBlank()) append("\nReflection:\n$notes")
                    },
                    journalType = JournalType.GRATITUDE.name,
                    epochDay = today
                )
            )
        }
        showMessage("$sessionType session completed")
    }

    fun saveFutureSelfLetter(title: String, content: String, unlockInDays: Long, isSealed: Boolean) =
        viewModelScope.launch {
            if (title.isBlank() || content.isBlank()) return@launch
            val today = uiState.value.todayEpochDay
            repo.saveFutureSelfLetter(
                FutureSelfLetterEntity(
                    title = title.trim(),
                    content = content.trim(),
                    writtenDateEpochDay = today,
                    unlockDateEpochDay = today + unlockInDays.coerceAtLeast(1L),
                    isSealed = isSealed
                )
            )
            showMessage(if (isSealed) "Letter sealed until future date" else "Draft letter saved")
        }

    fun deleteFutureSelfLetter(id: String) = viewModelScope.launch { repo.deleteFutureSelfLetter(id) }

    // Vision Boards
    fun createVisionBoard(title: String, templateName: String, bgHex: String, accentHex: String) =
        viewModelScope.launch {
            if (title.isBlank()) return@launch
            repo.saveVisionBoard(
                VisionBoardEntity(
                    title = title.trim(),
                    templateName = templateName,
                    backgroundHex = bgHex,
                    accentHex = accentHex
                )
            )
            showMessage("Vision board \"$title\" created")
        }

    fun deleteVisionBoard(id: String) = viewModelScope.launch { repo.deleteVisionBoard(id) }

    fun addVisionElement(
        boardId: String,
        type: VisionElementType,
        text: String,
        imageUri: String? = null,
        drawableResName: String? = null,
        linkedGoalId: String? = null,
        bgHex: String = "#1E293B",
        textHex: String = "#F8FAFC"
    ) = viewModelScope.launch {
        val count = uiState.value.visionBoardElements.count { it.boardId == boardId }
        val offset = (count % 5) * 0.08f
        repo.saveVisionElement(
            VisionBoardElementEntity(
                boardId = boardId,
                elementType = type.name,
                contentText = text.trim(),
                imageUri = imageUri,
                drawableResName = drawableResName,
                linkedGoalId = linkedGoalId,
                posX = (0.06f + offset).coerceAtMost(0.45f),
                posY = (0.08f + offset).coerceAtMost(0.55f),
                widthFraction = if (type == VisionElementType.IMAGE) 0.50f else 0.46f,
                heightFraction = if (type == VisionElementType.IMAGE) 0.34f else 0.24f,
                bgHex = bgHex,
                textHex = textHex,
                zIndex = count
            )
        )
    }

    fun updateVisionElementPosition(element: VisionBoardElementEntity, newX: Float, newY: Float, newScale: Float? = null) =
        viewModelScope.launch {
            val w = if (newScale != null) (element.widthFraction * newScale).coerceIn(0.24f, 0.92f) else element.widthFraction
            val h = if (newScale != null) (element.heightFraction * newScale).coerceIn(0.14f, 0.72f) else element.heightFraction
            repo.saveVisionElement(
                element.copy(
                    posX = newX.coerceIn(0f, (1f - w).coerceAtLeast(0f)),
                    posY = newY.coerceIn(0f, (1f - h).coerceAtLeast(0f)),
                    widthFraction = w,
                    heightFraction = h
                )
            )
        }

    fun deleteVisionElement(id: String) = viewModelScope.launch { repo.deleteVisionElement(id) }

    // Journal, Life Balance, Bucket List
    fun saveJournalEntry(
        title: String,
        content: String,
        type: JournalType,
        mood: MoodType?,
        linkedGoalId: String? = null,
        isPrivate: Boolean = true
    ) = viewModelScope.launch {
        if (title.isBlank() && content.isBlank()) return@launch
        repo.saveJournalEntry(
            JournalEntryEntity(
                title = title.trim().ifBlank { type.label },
                content = content.trim(),
                journalType = type.name,
                moodType = mood?.name,
                epochDay = uiState.value.todayEpochDay,
                linkedGoalId = linkedGoalId,
                isPrivate = isPrivate
            )
        )
        showMessage("Journal entry saved privately")
    }

    fun deleteJournalEntry(id: String) = viewModelScope.launch { repo.deleteJournalEntry(id) }

    fun saveLifeBalance(scores: Map<String, Int>, notes: String) = viewModelScope.launch {
        repo.saveLifeBalance(
            LifeBalanceEntity(
                epochDay = uiState.value.todayEpochDay,
                career = scores["Career"] ?: 5,
                finance = scores["Finance"] ?: 5,
                health = scores["Health"] ?: 5,
                family = scores["Family"] ?: 5,
                relationships = scores["Relationships"] ?: 5,
                personalGrowth = scores["Growth"] ?: 5,
                recreation = scores["Recreation"] ?: 5,
                purpose = scores["Purpose"] ?: 5,
                environment = scores["Environment"] ?: 5,
                emotionalWellbeing = scores["Emotional"] ?: 5,
                notes = notes.trim()
            )
        )
        showMessage("Life Balance snapshot saved")
    }

    fun addBucketItem(title: String, category: String, targetYear: Int?, estimatedCost: Long) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        repo.saveBucketItem(
            BucketListItemEntity(
                title = title.trim(),
                category = category,
                targetYear = targetYear,
                estimatedCostMinor = estimatedCost * 100L
            )
        )
        showMessage("Added to Bucket List")
    }

    fun toggleBucketItem(item: BucketListItemEntity) = viewModelScope.launch {
        repo.saveBucketItem(item.copy(isCompleted = !item.isCompleted))
    }

    fun convertBucketToGoal(item: BucketListItemEntity) = viewModelScope.launch {
        val catId = uiState.value.categories.firstOrNull()?.id ?: "cat_travel"
        val today = uiState.value.todayEpochDay
        val goalId = UUID.randomUUID().toString()
        val goal = GoalEntity(
            id = goalId,
            title = item.title,
            description = "Converted from Bucket List (${item.category})",
            categoryId = catId,
            horizon = GoalHorizon.YEARLY.name,
            measurementType = GoalMeasurementType.COMPLETION.name,
            startDateEpochDay = today,
            targetDateEpochDay = today + 365L,
            targetValue = 1.0,
            unit = "done"
        )
        repo.saveGoal(goal)
        repo.saveBucketItem(item.copy(convertedGoalId = goalId))
        showMessage("Converted \"${item.title}\" into a Yearly Goal")
    }

    fun deleteBucketItem(id: String) = viewModelScope.launch { repo.deleteBucketItem(id) }

    // Focus Timer
    fun selectFocusPreset(minutes: Int, linkedGoalId: String? = _focusTimer.value.linkedGoalId) {
        timerJob?.cancel()
        _focusTimer.value = FocusTimerState(
            plannedMinutes = minutes,
            remainingSeconds = minutes * 60,
            isRunning = false,
            linkedGoalId = linkedGoalId
        )
    }

    fun setFocusLinkedGoal(goalId: String?) {
        _focusTimer.update { it.copy(linkedGoalId = goalId) }
    }

    fun toggleFocusTimer() {
        val current = _focusTimer.value
        if (current.isRunning) {
            timerJob?.cancel()
            _focusTimer.update { it.copy(isRunning = false) }
        } else {
            val startMillis = if (current.startedAtMillis == 0L) System.currentTimeMillis() else current.startedAtMillis
            _focusTimer.update { it.copy(isRunning = true, startedAtMillis = startMillis) }
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_focusTimer.value.remainingSeconds > 0 && _focusTimer.value.isRunning) {
                    delay(1000L)
                    _focusTimer.update { st ->
                        st.copy(remainingSeconds = (st.remainingSeconds - 1).coerceAtLeast(0))
                    }
                }
                if (_focusTimer.value.remainingSeconds == 0 && _focusTimer.value.isRunning) {
                    val finished = _focusTimer.value
                    _focusTimer.value = FocusTimerState(
                        plannedMinutes = finished.plannedMinutes,
                        remainingSeconds = finished.plannedMinutes * 60,
                        isRunning = false,
                        linkedGoalId = finished.linkedGoalId
                    )
                    repo.saveFocusSession(
                        FocusSessionEntity(
                            linkedGoalId = finished.linkedGoalId,
                            plannedMinutes = finished.plannedMinutes,
                            completedMinutes = finished.plannedMinutes,
                            startedAtMillis = finished.startedAtMillis
                        )
                    )
                    showMessage("Focus session complete (${finished.plannedMinutes} min logged)")
                }
            }
        }
    }

    fun completeFocusEarly() = viewModelScope.launch {
        timerJob?.cancel()
        val st = _focusTimer.value
        val elapsedMins = ((st.plannedMinutes * 60 - st.remainingSeconds) / 60).coerceAtLeast(1)
        repo.saveFocusSession(
            FocusSessionEntity(
                linkedGoalId = st.linkedGoalId,
                plannedMinutes = st.plannedMinutes,
                completedMinutes = elapsedMins,
                startedAtMillis = if (st.startedAtMillis == 0L) System.currentTimeMillis() else st.startedAtMillis
            )
        )
        _focusTimer.value = FocusTimerState(
            plannedMinutes = st.plannedMinutes,
            remainingSeconds = st.plannedMinutes * 60,
            isRunning = false,
            linkedGoalId = st.linkedGoalId
        )
        showMessage("Logged $elapsedMins focus minutes")
    }

    // Reminders
    fun saveReminder(title: String, body: String, hour: Int, minute: Int, category: String, isPrivate: Boolean) =
        viewModelScope.launch {
            if (title.isBlank()) return@launch
            repo.saveReminder(
                ReminderRuleEntity(
                    title = title.trim(),
                    body = body.trim().ifBlank { "Take one intentional step toward your goals." },
                    hour = hour,
                    minute = minute,
                    category = category,
                    isPrivate = isPrivate,
                    isEnabled = true
                )
            )
            showMessage("Reminder scheduled for %02d:%02d".format(hour, minute))
        }

    fun toggleReminder(rule: ReminderRuleEntity) = viewModelScope.launch {
        repo.saveReminder(rule.copy(isEnabled = !rule.isEnabled))
    }

    fun deleteReminder(id: String) = viewModelScope.launch { repo.deleteReminder(id) }

    // Backup & Restore
    fun exportBackup(passphrase: String, onResult: (Result<String>) -> Unit) = viewModelScope.launch {
        onResult(repo.exportEncryptedBackup(passphrase))
    }

    fun importBackup(payload: String, passphrase: String, onResult: (Result<String>) -> Unit) = viewModelScope.launch {
        val res = repo.importEncryptedBackup(payload, passphrase)
        res.onSuccess { showMessage(it) }
        onResult(res)
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}

private data class Quint<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)

class ApexVisionViewModelFactory(
    private val repo: ApexVisionRepository,
    private val ttsPlayer: AffirmationTtsPlayer
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return ApexVisionViewModel(repo, ttsPlayer) as T
    }
}
