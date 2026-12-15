package com.example.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LifeCategoryDao {
    @Query("SELECT * FROM life_categories WHERE isArchived = 0 ORDER BY sortOrder ASC, name ASC")
    fun observeActiveCategories(): Flow<List<LifeCategoryEntity>>

    @Query("SELECT * FROM life_categories ORDER BY sortOrder ASC")
    fun observeAllCategories(): Flow<List<LifeCategoryEntity>>

    @Query("SELECT COUNT(*) FROM life_categories")
    suspend fun countCategories(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(categories: List<LifeCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: LifeCategoryEntity)

    @Query("UPDATE life_categories SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean)
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY updatedAtMillis DESC")
    fun observeAllGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE id = :id")
    fun observeGoalById(id: String): Flow<GoalEntity?>

    @Query("SELECT * FROM goals WHERE id = :id")
    suspend fun getGoalById(id: String): GoalEntity?

    @Query("SELECT * FROM goals")
    suspend fun getAllGoalsSnapshot(): List<GoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: GoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoals(goals: List<GoalEntity>)

    @Delete
    suspend fun deleteGoal(goal: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoalById(id: String)

    // Milestones
    @Query("SELECT * FROM goal_milestones WHERE goalId = :goalId ORDER BY sortOrder ASC, targetDateEpochDay ASC")
    fun observeMilestonesForGoal(goalId: String): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM goal_milestones ORDER BY sortOrder ASC")
    fun observeAllMilestones(): Flow<List<MilestoneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilestone(milestone: MilestoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilestones(milestones: List<MilestoneEntity>)

    @Query("DELETE FROM goal_milestones WHERE id = :id")
    suspend fun deleteMilestoneById(id: String)

    // Daily actions
    @Query("SELECT * FROM goal_actions ORDER BY isTopPriority DESC, priorityOrder ASC, scheduledDateEpochDay ASC")
    fun observeAllActions(): Flow<List<GoalActionEntity>>

    @Query("SELECT * FROM goal_actions WHERE goalId = :goalId ORDER BY scheduledDateEpochDay ASC")
    fun observeActionsForGoal(goalId: String): Flow<List<GoalActionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAction(action: GoalActionEntity)

    @Query("DELETE FROM goal_actions WHERE id = :id")
    suspend fun deleteActionById(id: String)

    // Progress entries
    @Query("SELECT * FROM goal_progress_entries WHERE goalId = :goalId ORDER BY recordedAtMillis DESC")
    fun observeProgressEntries(goalId: String): Flow<List<GoalProgressEntryEntity>>

    @Query("SELECT * FROM goal_progress_entries ORDER BY recordedAtMillis DESC")
    fun observeAllProgressEntries(): Flow<List<GoalProgressEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgressEntry(entry: GoalProgressEntryEntity)

    // Obstacles
    @Query("SELECT * FROM goal_obstacles WHERE goalId = :goalId ORDER BY createdAtMillis DESC")
    fun observeObstaclesForGoal(goalId: String): Flow<List<GoalObstacleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertObstacle(obstacle: GoalObstacleEntity)

    @Query("DELETE FROM goal_obstacles WHERE id = :id")
    suspend fun deleteObstacleById(id: String)
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY routineGroup ASC, createdAtMillis ASC")
    fun observeAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_completions ORDER BY epochDay DESC")
    fun observeAllCompletions(): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId AND epochDay = :epochDay LIMIT 1")
    suspend fun getCompletion(habitId: String, epochDay: Long): HabitCompletionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletion(completion: HabitCompletionEntity)

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun deleteCompletion(habitId: String, epochDay: Long)
}

@Dao
interface ManifestationDao {
    @Query("SELECT * FROM affirmations ORDER BY isFavorite DESC, createdAtMillis DESC")
    fun observeAllAffirmations(): Flow<List<AffirmationEntity>>

    @Query("SELECT COUNT(*) FROM affirmations")
    suspend fun countAffirmations(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAffirmation(affirmation: AffirmationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAffirmations(affirmations: List<AffirmationEntity>)

    @Query("DELETE FROM affirmations WHERE id = :id")
    suspend fun deleteAffirmationById(id: String)

    @Query("SELECT * FROM manifestation_sessions ORDER BY completedAtMillis DESC")
    fun observeAllSessions(): Flow<List<ManifestationSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ManifestationSessionEntity)

    @Query("SELECT * FROM future_self_letters ORDER BY unlockDateEpochDay ASC")
    fun observeFutureSelfLetters(): Flow<List<FutureSelfLetterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLetter(letter: FutureSelfLetterEntity)

    @Query("DELETE FROM future_self_letters WHERE id = :id")
    suspend fun deleteLetterById(id: String)
}

@Dao
interface VisionBoardDao {
    @Query("SELECT * FROM vision_boards ORDER BY createdAtMillis DESC")
    fun observeAllBoards(): Flow<List<VisionBoardEntity>>

    @Query("SELECT COUNT(*) FROM vision_boards")
    suspend fun countBoards(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBoard(board: VisionBoardEntity)

    @Query("DELETE FROM vision_boards WHERE id = :id")
    suspend fun deleteBoardById(id: String)

    @Query("SELECT * FROM vision_board_elements WHERE boardId = :boardId ORDER BY zIndex ASC")
    fun observeElementsForBoard(boardId: String): Flow<List<VisionBoardElementEntity>>

    @Query("SELECT * FROM vision_board_elements ORDER BY zIndex ASC")
    fun observeAllElements(): Flow<List<VisionBoardElementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertElement(element: VisionBoardElementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertElements(elements: List<VisionBoardElementEntity>)

    @Query("DELETE FROM vision_board_elements WHERE id = :id")
    suspend fun deleteElementById(id: String)
}

@Dao
interface JournalAndGrowthDao {
    @Query("SELECT * FROM journal_entries ORDER BY epochDay DESC, createdAtMillis DESC")
    fun observeAllJournalEntries(): Flow<List<JournalEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalEntry(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteJournalEntryById(id: String)

    @Query("SELECT * FROM life_balance_assessments ORDER BY epochDay DESC")
    fun observeLifeBalanceHistory(): Flow<List<LifeBalanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLifeBalance(entity: LifeBalanceEntity)

    @Query("SELECT * FROM bucket_list_items ORDER BY isCompleted ASC, createdAtMillis DESC")
    fun observeBucketList(): Flow<List<BucketListItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBucketItem(item: BucketListItemEntity)

    @Query("DELETE FROM bucket_list_items WHERE id = :id")
    suspend fun deleteBucketItemById(id: String)

    @Query("SELECT * FROM focus_sessions ORDER BY completedAtMillis DESC")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity)

    @Query("SELECT * FROM achievements ORDER BY isUnlocked DESC, title ASC")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT COUNT(*) FROM achievements")
    suspend fun countAchievements(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(items: List<AchievementEntity>)

    @Query("UPDATE achievements SET isUnlocked = 1, unlockedAtMillis = :unlockedAt, relatedGoalId = :goalId WHERE id = :id AND isUnlocked = 0")
    suspend fun unlockAchievement(id: String, unlockedAt: Long, goalId: String? = null)

    @Query("SELECT * FROM reminder_rules ORDER BY hour ASC, minute ASC")
    fun observeReminders(): Flow<List<ReminderRuleEntity>>

    @Query("SELECT * FROM reminder_rules WHERE isEnabled = 1")
    suspend fun getEnabledRemindersSnapshot(): List<ReminderRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(rule: ReminderRuleEntity)

    @Query("DELETE FROM reminder_rules WHERE id = :id")
    suspend fun deleteReminderById(id: String)
}
