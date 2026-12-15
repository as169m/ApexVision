package com.example.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "life_categories")
data class LifeCategoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val iconKey: String,
    val colorHex: String,
    val description: String = "",
    val priority: Int = 2,
    val visionStatement: String = "",
    val isArchived: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "goals",
    indices = [Index("categoryId"), Index("parentGoalId"), Index("horizon"), Index("status")]
)
data class GoalEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val categoryId: String,
    val parentGoalId: String? = null,
    val horizon: String,
    val measurementType: String,
    val status: String = "IN_PROGRESS",
    val priority: String = "HIGH",
    val startDateEpochDay: Long,
    val targetDateEpochDay: Long,
    val startingValue: Double = 0.0,
    val currentValue: Double = 0.0,
    val targetValue: Double = 100.0,
    val unit: String = "%",
    val reasonWhy: String = "",
    val expectedBenefits: String = "",
    val motivationStatement: String = "",
    val linkedAffirmation: String = "",
    val reviewFrequencyDays: Int = 7,
    val financialType: String = "NONE",
    val monthlyContributionMinor: Long = 0L,
    val isPrivate: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "goal_milestones",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId")]
)
data class MilestoneEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val goalId: String,
    val title: String,
    val description: String = "",
    val targetDateEpochDay: Long? = null,
    val targetValue: Double? = null,
    val weight: Double = 1.0,
    val isCompleted: Boolean = false,
    val isOptional: Boolean = false,
    val completedAtMillis: Long? = null,
    val celebrationMessage: String = "",
    val sortOrder: Int = 0
)

@Entity(
    tableName = "goal_actions",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("goalId"), Index("scheduledDateEpochDay")]
)
data class GoalActionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val goalId: String? = null,
    val title: String,
    val scheduledDateEpochDay: Long,
    val isCompleted: Boolean = false,
    val isTopPriority: Boolean = false,
    val priorityOrder: Int = 0,
    val status: String = "PENDING",
    val completedAtMillis: Long? = null,
    val notes: String = ""
)

@Entity(
    tableName = "goal_progress_entries",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId"), Index("recordedAtMillis")]
)
data class GoalProgressEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val goalId: String,
    val previousValue: Double,
    val newValue: Double,
    val deltaValue: Double,
    val recordedAtMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val source: String = "MANUAL"
)

@Entity(
    tableName = "goal_obstacles",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId")]
)
data class GoalObstacleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val goalId: String,
    val obstacle: String,
    val likelihood: String = "Medium",
    val impact: String = "High",
    val ifThenPlan: String,
    val preventiveAction: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "habits", indices = [Index("categoryId"), Index("linkedGoalId")])
data class HabitEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val categoryId: String? = null,
    val linkedGoalId: String? = null,
    val frequencyType: String = "DAILY",
    val daysOfWeekMask: Int = 0b1111111,
    val targetCountPerDay: Int = 1,
    val unit: String = "times",
    val colorHex: String = "#A78BFA",
    val iconKey: String = "bolt",
    val reminderTimeText: String = "07:30",
    val routineGroup: String = "Morning",
    val isPaused: Boolean = false,
    val isPrivate: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habit_completions",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habitId", "epochDay"], unique = true)]
)
data class HabitCompletionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val habitId: String,
    val epochDay: Long,
    val status: String = "COMPLETED",
    val valueCompleted: Int = 1,
    val note: String = "",
    val recordedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "affirmations", indices = [Index("category"), Index("linkedGoalId")])
data class AffirmationEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val text: String,
    val category: String,
    val formatPrefix: String = "I am",
    val linkedGoalId: String? = null,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
    val isPrivate: Boolean = false,
    val timesSpoken: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "manifestation_sessions", indices = [Index("epochDay"), Index("sessionType")])
data class ManifestationSessionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val sessionType: String,
    val epochDay: Long,
    val durationMinutes: Int = 5,
    val intentionText: String = "",
    val gratitudeItemsPipe: String = "",
    val reflectionNotes: String = "",
    val completedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "future_self_letters")
data class FutureSelfLetterEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val writtenDateEpochDay: Long,
    val unlockDateEpochDay: Long,
    val isSealed: Boolean = false,
    val isPrivate: Boolean = true,
    val relatedGoalId: String? = null
)

@Entity(tableName = "vision_boards")
data class VisionBoardEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val templateName: String = "Minimal Manifestation",
    val backgroundHex: String = "#0B1120",
    val accentHex: String = "#A78BFA",
    val isPrivate: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "vision_board_elements",
    foreignKeys = [
        ForeignKey(
            entity = VisionBoardEntity::class,
            parentColumns = ["id"],
            childColumns = ["boardId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("boardId")]
)
data class VisionBoardElementEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val boardId: String,
    val elementType: String,
    val contentText: String = "",
    val imageUri: String? = null,
    val drawableResName: String? = null,
    val linkedGoalId: String? = null,
    val posX: Float = 0.1f,
    val posY: Float = 0.1f,
    val widthFraction: Float = 0.45f,
    val heightFraction: Float = 0.28f,
    val rotationDeg: Float = 0f,
    val bgHex: String = "#1E293B",
    val textHex: String = "#F8FAFC",
    val zIndex: Int = 0
)

@Entity(tableName = "journal_entries", indices = [Index("epochDay"), Index("journalType")])
data class JournalEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val journalType: String = "DAILY",
    val moodType: String? = null,
    val epochDay: Long,
    val tagsCsv: String = "",
    val linkedGoalId: String? = null,
    val isFavorite: Boolean = false,
    val isPrivate: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "life_balance_assessments", indices = [Index("epochDay")])
data class LifeBalanceEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val epochDay: Long,
    val career: Int = 5,
    val finance: Int = 5,
    val health: Int = 5,
    val family: Int = 5,
    val relationships: Int = 5,
    val personalGrowth: Int = 5,
    val recreation: Int = 5,
    val purpose: Int = 5,
    val environment: Int = 5,
    val emotionalWellbeing: Int = 5,
    val notes: String = ""
)

@Entity(tableName = "bucket_list_items")
data class BucketListItemEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String = "Experiences",
    val estimatedCostMinor: Long = 0L,
    val targetYear: Int? = null,
    val priority: String = "MEDIUM",
    val isCompleted: Boolean = false,
    val convertedGoalId: String? = null,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "focus_sessions", indices = [Index("linkedGoalId")])
data class FocusSessionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val linkedGoalId: String? = null,
    val plannedMinutes: Int,
    val completedMinutes: Int,
    val startedAtMillis: Long,
    val completedAtMillis: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    val iconKey: String,
    val isUnlocked: Boolean = false,
    val unlockedAtMillis: Long? = null,
    val relatedGoalId: String? = null
)

@Entity(tableName = "reminder_rules")
data class ReminderRuleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val body: String,
    val linkedGoalId: String? = null,
    val hour: Int,
    val minute: Int,
    val daysOfWeekMask: Int = 0b1111111,
    val category: String = "GOAL",
    val isEnabled: Boolean = true,
    val isPrivate: Boolean = false,
    val lastTriggeredEpochDay: Long = -1L
)
