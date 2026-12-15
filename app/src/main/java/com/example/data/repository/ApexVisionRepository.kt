package com.example.data.repository

import android.content.Context
import com.example.core.database.*
import com.example.core.datastore.UserPreferencesRepository
import com.example.core.model.HabitCompletionStatus
import com.example.engine.BackupEncryptionEngine
import com.example.engine.GoalHierarchyEngine
import com.example.engine.GoalProgressEngine
import com.example.engine.HabitAnalyticsEngine
import com.example.engine.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class ApexVisionRepository(
    private val context: Context,
    private val db: ApexVisionDatabase,
    val preferences: UserPreferencesRepository
) {
    private val categoryDao = db.lifeCategoryDao()
    private val goalDao = db.goalDao()
    private val habitDao = db.habitDao()
    private val manifestationDao = db.manifestationDao()
    private val visionBoardDao = db.visionBoardDao()
    private val growthDao = db.journalAndGrowthDao()

    val categories: Flow<List<LifeCategoryEntity>> = categoryDao.observeActiveCategories()
    val allCategories: Flow<List<LifeCategoryEntity>> = categoryDao.observeAllCategories()
    val goals: Flow<List<GoalEntity>> = goalDao.observeAllGoals()
    val milestones: Flow<List<MilestoneEntity>> = goalDao.observeAllMilestones()
    val actions: Flow<List<GoalActionEntity>> = goalDao.observeAllActions()
    val progressEntries: Flow<List<GoalProgressEntryEntity>> = goalDao.observeAllProgressEntries()
    val habits: Flow<List<HabitEntity>> = habitDao.observeAllHabits()
    val habitCompletions: Flow<List<HabitCompletionEntity>> = habitDao.observeAllCompletions()
    val affirmations: Flow<List<AffirmationEntity>> = manifestationDao.observeAllAffirmations()
    val manifestationSessions: Flow<List<ManifestationSessionEntity>> = manifestationDao.observeAllSessions()
    val futureSelfLetters: Flow<List<FutureSelfLetterEntity>> = manifestationDao.observeFutureSelfLetters()
    val visionBoards: Flow<List<VisionBoardEntity>> = visionBoardDao.observeAllBoards()
    val visionBoardElements: Flow<List<VisionBoardElementEntity>> = visionBoardDao.observeAllElements()
    val journalEntries: Flow<List<JournalEntryEntity>> = growthDao.observeAllJournalEntries()
    val lifeBalanceHistory: Flow<List<LifeBalanceEntity>> = growthDao.observeLifeBalanceHistory()
    val bucketList: Flow<List<BucketListItemEntity>> = growthDao.observeBucketList()
    val focusSessions: Flow<List<FocusSessionEntity>> = growthDao.observeFocusSessions()
    val achievements: Flow<List<AchievementEntity>> = growthDao.observeAchievements()
    val reminders: Flow<List<ReminderRuleEntity>> = growthDao.observeReminders()

    fun observeObstaclesForGoal(goalId: String): Flow<List<GoalObstacleEntity>> =
        goalDao.observeObstaclesForGoal(goalId)

    suspend fun ensureSeeded() {
        if (categoryDao.countCategories() == 0) {
            categoryDao.upsertAll(ApexSeedCatalog.defaultCategories)
        }
        if (manifestationDao.countAffirmations() == 0) {
            manifestationDao.upsertAffirmations(ApexSeedCatalog.defaultAffirmations)
        }
        if (growthDao.countAchievements() == 0) {
            growthDao.upsertAchievements(ApexSeedCatalog.defaultAchievements)
        }
        if (visionBoardDao.countBoards() == 0) {
            val boardId = "board_life_vision"
            visionBoardDao.upsertBoard(
                VisionBoardEntity(
                    id = boardId,
                    title = "My Life Vision",
                    templateName = "Minimal Manifestation",
                    backgroundHex = "#0B1120",
                    accentHex = "#A78BFA"
                )
            )
            visionBoardDao.upsertElements(
                listOf(
                    VisionBoardElementEntity(
                        id = "el_seed_img",
                        boardId = boardId,
                        elementType = "IMAGE",
                        contentText = "Calm Sanctuary",
                        drawableResName = "img_vision_inspiration_1797288523536",
                        posX = 0.05f,
                        posY = 0.06f,
                        widthFraction = 0.54f,
                        heightFraction = 0.42f,
                        zIndex = 0
                    ),
                    VisionBoardElementEntity(
                        id = "el_seed_quote",
                        boardId = boardId,
                        elementType = "AFFIRMATION",
                        contentText = "Visualize. Believe. Act. Achieve.",
                        posX = 0.44f,
                        posY = 0.54f,
                        widthFraction = 0.50f,
                        heightFraction = 0.26f,
                        bgHex = "#1E293B",
                        textHex = "#F5C76B",
                        zIndex = 1
                    )
                )
            )
        }
    }

    // Categories
    suspend fun saveCategory(category: LifeCategoryEntity) = categoryDao.upsert(category)
    suspend fun archiveCategory(id: String, archived: Boolean) = categoryDao.setArchived(id, archived)

    // Goals with cycle validation
    suspend fun saveGoal(goal: GoalEntity, initialMilestones: List<String> = emptyList()): Result<GoalEntity> {
        val existing = goalDao.getAllGoalsSnapshot()
        if (GoalHierarchyEngine.wouldCreateCycle(goal.id, goal.parentGoalId, existing)) {
            return Result.failure(IllegalArgumentException("Cannot link parent goal: this would create a circular dependency."))
        }
        val stamped = goal.copy(updatedAtMillis = System.currentTimeMillis())
        goalDao.upsertGoal(stamped)
        if (initialMilestones.isNotEmpty()) {
            val entities = initialMilestones.mapIndexed { idx, title ->
                MilestoneEntity(
                    goalId = stamped.id,
                    title = title,
                    weight = 1.0,
                    sortOrder = idx
                )
            }
            goalDao.upsertMilestones(entities)
        }
        growthDao.unlockAchievement("ach_first_goal", System.currentTimeMillis(), stamped.id)
        if (stamped.status == "COMPLETED") {
            growthDao.unlockAchievement("ach_first_complete", System.currentTimeMillis(), stamped.id)
        }
        return Result.success(stamped)
    }

    suspend fun deleteGoal(id: String) = goalDao.deleteGoalById(id)

    suspend fun recordGoalProgress(
        goalId: String,
        newValue: Double,
        note: String,
        source: String = "MANUAL"
    ) {
        val current = goalDao.getGoalById(goalId) ?: return
        val delta = newValue - current.currentValue
        goalDao.insertProgressEntry(
            GoalProgressEntryEntity(
                goalId = goalId,
                previousValue = current.currentValue,
                newValue = newValue,
                deltaValue = delta,
                note = note.trim(),
                source = source
            )
        )
        val updatedGoal = current.copy(
            currentValue = newValue,
            updatedAtMillis = System.currentTimeMillis()
        )
        val snapshot = GoalProgressEngine.calculateProgress(updatedGoal)
        val nextStatus = if (snapshot.rawRatio >= 1.0 && current.status != "COMPLETED") {
            "COMPLETED"
        } else if (current.status == "NOT_STARTED" || current.status == "PLANNED") {
            "IN_PROGRESS"
        } else {
            current.status
        }
        goalDao.upsertGoal(updatedGoal.copy(status = nextStatus))

        if (nextStatus == "COMPLETED") {
            growthDao.unlockAchievement("ach_first_complete", System.currentTimeMillis(), goalId)
        }
        if (current.financialType != "NONE" && delta != 0.0) {
            growthDao.unlockAchievement("ach_first_finance", System.currentTimeMillis(), goalId)
        }
    }

    suspend fun updateGoalStatus(goalId: String, status: String) {
        val current = goalDao.getGoalById(goalId) ?: return
        goalDao.upsertGoal(current.copy(status = status, updatedAtMillis = System.currentTimeMillis()))
        if (status == "COMPLETED") {
            growthDao.unlockAchievement("ach_first_complete", System.currentTimeMillis(), goalId)
        }
    }

    suspend fun rescheduleGoal(goalId: String, newTargetEpochDay: Long) {
        val current = goalDao.getGoalById(goalId) ?: return
        val nextStatus = if (current.status == "BEHIND_SCHEDULE" || current.status == "AT_RISK") "IN_PROGRESS" else current.status
        goalDao.upsertGoal(
            current.copy(
                targetDateEpochDay = newTargetEpochDay,
                status = nextStatus,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    // Milestones
    suspend fun saveMilestone(milestone: MilestoneEntity) = goalDao.upsertMilestone(milestone)

    suspend fun toggleMilestone(milestone: MilestoneEntity) {
        val nowCompleted = !milestone.isCompleted
        goalDao.upsertMilestone(
            milestone.copy(
                isCompleted = nowCompleted,
                completedAtMillis = if (nowCompleted) System.currentTimeMillis() else null
            )
        )
        if (nowCompleted) {
            growthDao.unlockAchievement("ach_first_milestone", System.currentTimeMillis(), milestone.goalId)
        }
    }

    suspend fun deleteMilestone(id: String) = goalDao.deleteMilestoneById(id)

    // Daily Actions
    suspend fun saveAction(action: GoalActionEntity) = goalDao.upsertAction(action)

    suspend fun toggleAction(action: GoalActionEntity) {
        val nextDone = !action.isCompleted
        goalDao.upsertAction(
            action.copy(
                isCompleted = nextDone,
                status = if (nextDone) "COMPLETED" else "PENDING",
                completedAtMillis = if (nextDone) System.currentTimeMillis() else null
            )
        )
    }

    suspend fun deleteAction(id: String) = goalDao.deleteActionById(id)

    // Obstacles
    suspend fun saveObstacle(obstacle: GoalObstacleEntity) = goalDao.upsertObstacle(obstacle)
    suspend fun deleteObstacle(id: String) = goalDao.deleteObstacleById(id)

    // Habits
    suspend fun saveHabit(habit: HabitEntity) = habitDao.upsertHabit(habit)
    suspend fun deleteHabit(id: String) = habitDao.deleteHabitById(id)

    suspend fun setHabitDayStatus(habitId: String, epochDay: Long, status: HabitCompletionStatus?) {
        if (status == null) {
            habitDao.deleteCompletion(habitId, epochDay)
        } else {
            val existing = habitDao.getCompletion(habitId, epochDay)
            habitDao.upsertCompletion(
                HabitCompletionEntity(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    habitId = habitId,
                    epochDay = epochDay,
                    status = status.name
                )
            )
            val all = habitDao.observeAllCompletions().first()
            val analytics = HabitAnalyticsEngine.analyze(habitId, all, epochDay)
            if (analytics.currentStreak >= 7) {
                growthDao.unlockAchievement("ach_habit_streak_7", System.currentTimeMillis(), null)
            }
        }
    }

    // Affirmations & Manifestation
    suspend fun saveAffirmation(affirmation: AffirmationEntity) = manifestationDao.upsertAffirmation(affirmation)
    suspend fun deleteAffirmation(id: String) = manifestationDao.deleteAffirmationById(id)

    suspend fun toggleFavoriteAffirmation(affirmation: AffirmationEntity) {
        manifestationDao.upsertAffirmation(affirmation.copy(isFavorite = !affirmation.isFavorite))
    }

    suspend fun recordAffirmationSpoken(affirmation: AffirmationEntity) {
        manifestationDao.upsertAffirmation(affirmation.copy(timesSpoken = affirmation.timesSpoken + 1))
    }

    suspend fun saveManifestationSession(session: ManifestationSessionEntity) {
        manifestationDao.insertSession(session)
        growthDao.unlockAchievement("ach_first_manifest", System.currentTimeMillis(), null)
    }

    suspend fun saveFutureSelfLetter(letter: FutureSelfLetterEntity) = manifestationDao.upsertLetter(letter)
    suspend fun deleteFutureSelfLetter(id: String) = manifestationDao.deleteLetterById(id)

    // Vision Boards
    suspend fun saveVisionBoard(board: VisionBoardEntity) {
        visionBoardDao.upsertBoard(board)
        growthDao.unlockAchievement("ach_first_board", System.currentTimeMillis(), null)
    }

    suspend fun deleteVisionBoard(id: String) = visionBoardDao.deleteBoardById(id)
    suspend fun saveVisionElement(element: VisionBoardElementEntity) = visionBoardDao.upsertElement(element)
    suspend fun deleteVisionElement(id: String) = visionBoardDao.deleteElementById(id)

    // Journal, Life Balance, Bucket List, Focus
    suspend fun saveJournalEntry(entry: JournalEntryEntity) {
        growthDao.upsertJournalEntry(entry)
        growthDao.unlockAchievement("ach_first_journal", System.currentTimeMillis(), entry.linkedGoalId)
    }

    suspend fun deleteJournalEntry(id: String) = growthDao.deleteJournalEntryById(id)

    suspend fun saveLifeBalance(entity: LifeBalanceEntity) {
        growthDao.upsertLifeBalance(entity)
        growthDao.unlockAchievement("ach_life_balance", System.currentTimeMillis(), null)
    }

    suspend fun saveBucketItem(item: BucketListItemEntity) = growthDao.upsertBucketItem(item)
    suspend fun deleteBucketItem(id: String) = growthDao.deleteBucketItemById(id)

    suspend fun saveFocusSession(session: FocusSessionEntity) {
        growthDao.insertFocusSession(session)
        growthDao.unlockAchievement("ach_first_focus", System.currentTimeMillis(), session.linkedGoalId)
    }

    // Reminders
    suspend fun saveReminder(rule: ReminderRuleEntity) {
        growthDao.upsertReminder(rule)
        ReminderScheduler.scheduleReminder(context, rule)
    }

    suspend fun deleteReminder(id: String) {
        growthDao.deleteReminderById(id)
        ReminderScheduler.cancelReminder(context, id)
    }

    // Encrypted Offline Backup & Restore (AES-256-GCM; password never stored in backup)
    suspend fun exportEncryptedBackup(passphrase: String): Result<String> = runCatching {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val goalsArr = JSONArray()
        goalDao.getAllGoalsSnapshot().forEach { g ->
            goalsArr.put(JSONObject().apply {
                put("id", g.id)
                put("title", g.title)
                put("description", g.description)
                put("categoryId", g.categoryId)
                put("parentGoalId", g.parentGoalId ?: JSONObject.NULL)
                put("horizon", g.horizon)
                put("measurementType", g.measurementType)
                put("status", g.status)
                put("priority", g.priority)
                put("startDateEpochDay", g.startDateEpochDay)
                put("targetDateEpochDay", g.targetDateEpochDay)
                put("startingValue", g.startingValue)
                put("currentValue", g.currentValue)
                put("targetValue", g.targetValue)
                put("unit", g.unit)
                put("reasonWhy", g.reasonWhy)
                put("linkedAffirmation", g.linkedAffirmation)
                put("financialType", g.financialType)
                put("isPrivate", g.isPrivate)
            })
        }
        root.put("goals", goalsArr)

        val journalArr = JSONArray()
        growthDao.observeAllJournalEntries().first().forEach { j ->
            journalArr.put(JSONObject().apply {
                put("id", j.id)
                put("title", j.title)
                put("content", j.content)
                put("journalType", j.journalType)
                put("moodType", j.moodType ?: JSONObject.NULL)
                put("epochDay", j.epochDay)
                put("isPrivate", j.isPrivate)
            })
        }
        root.put("journalEntries", journalArr)

        val habitsArr = JSONArray()
        habitDao.observeAllHabits().first().forEach { h ->
            habitsArr.put(JSONObject().apply {
                put("id", h.id)
                put("name", h.name)
                put("routineGroup", h.routineGroup)
                put("colorHex", h.colorHex)
                put("reminderTimeText", h.reminderTimeText)
            })
        }
        root.put("habits", habitsArr)

        val affArr = JSONArray()
        manifestationDao.observeAllAffirmations().first().filter { it.isCustom }.forEach { a ->
            affArr.put(JSONObject().apply {
                put("id", a.id)
                put("text", a.text)
                put("category", a.category)
                put("formatPrefix", a.formatPrefix)
            })
        }
        root.put("customAffirmations", affArr)

        BackupEncryptionEngine.encrypt(root.toString(), passphrase)
    }

    suspend fun importEncryptedBackup(payload: String, passphrase: String): Result<String> = runCatching {
        val jsonStr = BackupEncryptionEngine.decrypt(payload.trim(), passphrase)
        val root = JSONObject(jsonStr)
        var restoredGoals = 0
        var restoredJournals = 0
        var restoredHabits = 0

        val goalsArr = root.optJSONArray("goals") ?: JSONArray()
        for (i in 0 until goalsArr.length()) {
            val o = goalsArr.getJSONObject(i)
            goalDao.upsertGoal(
                GoalEntity(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    description = o.optString("description"),
                    categoryId = o.optString("categoryId", "cat_growth"),
                    parentGoalId = if (o.isNull("parentGoalId")) null else o.optString("parentGoalId"),
                    horizon = o.optString("horizon", "YEARLY"),
                    measurementType = o.optString("measurementType", "NUMERIC"),
                    status = o.optString("status", "IN_PROGRESS"),
                    priority = o.optString("priority", "HIGH"),
                    startDateEpochDay = o.optLong("startDateEpochDay", 0L),
                    targetDateEpochDay = o.optLong("targetDateEpochDay", 0L),
                    startingValue = o.optDouble("startingValue", 0.0),
                    currentValue = o.optDouble("currentValue", 0.0),
                    targetValue = o.optDouble("targetValue", 100.0),
                    unit = o.optString("unit", "%"),
                    reasonWhy = o.optString("reasonWhy"),
                    linkedAffirmation = o.optString("linkedAffirmation"),
                    financialType = o.optString("financialType", "NONE"),
                    isPrivate = o.optBoolean("isPrivate", false)
                )
            )
            restoredGoals++
        }

        val journalArr = root.optJSONArray("journalEntries") ?: JSONArray()
        for (i in 0 until journalArr.length()) {
            val o = journalArr.getJSONObject(i)
            growthDao.upsertJournalEntry(
                JournalEntryEntity(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    content = o.getString("content"),
                    journalType = o.optString("journalType", "DAILY"),
                    moodType = if (o.isNull("moodType")) null else o.optString("moodType"),
                    epochDay = o.optLong("epochDay", 0L),
                    isPrivate = o.optBoolean("isPrivate", true)
                )
            )
            restoredJournals++
        }

        val habitsArr = root.optJSONArray("habits") ?: JSONArray()
        for (i in 0 until habitsArr.length()) {
            val o = habitsArr.getJSONObject(i)
            habitDao.upsertHabit(
                HabitEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    routineGroup = o.optString("routineGroup", "Morning"),
                    colorHex = o.optString("colorHex", "#A78BFA"),
                    reminderTimeText = o.optString("reminderTimeText", "07:30")
                )
            )
            restoredHabits++
        }

        val affArr = root.optJSONArray("customAffirmations") ?: JSONArray()
        for (i in 0 until affArr.length()) {
            val o = affArr.getJSONObject(i)
            manifestationDao.upsertAffirmation(
                AffirmationEntity(
                    id = o.getString("id"),
                    text = o.getString("text"),
                    category = o.optString("category", "Personal Growth"),
                    formatPrefix = o.optString("formatPrefix", "I am"),
                    isCustom = true
                )
            )
        }

        "Restored $restoredGoals goals, $restoredHabits habits, and $restoredJournals journal entries."
    }
}
