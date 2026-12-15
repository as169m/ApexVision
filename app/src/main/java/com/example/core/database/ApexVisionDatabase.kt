package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.core.model.FinancialGoalType
import com.example.core.model.GoalHorizon
import com.example.core.model.GoalMeasurementType
import com.example.core.model.GoalTemplate
import com.example.core.model.MotivationalQuote

@Database(
    entities = [
        LifeCategoryEntity::class,
        GoalEntity::class,
        MilestoneEntity::class,
        GoalActionEntity::class,
        GoalProgressEntryEntity::class,
        GoalObstacleEntity::class,
        HabitEntity::class,
        HabitCompletionEntity::class,
        AffirmationEntity::class,
        ManifestationSessionEntity::class,
        FutureSelfLetterEntity::class,
        VisionBoardEntity::class,
        VisionBoardElementEntity::class,
        JournalEntryEntity::class,
        LifeBalanceEntity::class,
        BucketListItemEntity::class,
        FocusSessionEntity::class,
        AchievementEntity::class,
        ReminderRuleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ApexVisionDatabase : RoomDatabase() {
    abstract fun lifeCategoryDao(): LifeCategoryDao
    abstract fun goalDao(): GoalDao
    abstract fun habitDao(): HabitDao
    abstract fun manifestationDao(): ManifestationDao
    abstract fun visionBoardDao(): VisionBoardDao
    abstract fun journalAndGrowthDao(): JournalAndGrowthDao

    companion object {
        @Volatile
        private var INSTANCE: ApexVisionDatabase? = null

        fun getInstance(context: Context): ApexVisionDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ApexVisionDatabase::class.java,
                    "apex_vision.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

object ApexSeedCatalog {

    val defaultCategories: List<LifeCategoryEntity> = listOf(
        LifeCategoryEntity("cat_finance", "Financial Freedom", "savings", "#10B981", "Savings, investments, debt elimination & sustainable income", 4, "", false, 0),
        LifeCategoryEntity("cat_career", "Career & Mastery", "work", "#38BDF8", "Professional advancement, skills & leadership", 4, "", false, 1),
        LifeCategoryEntity("cat_business", "Business & Projects", "rocket", "#A78BFA", "Products, freelancing & independent ventures", 3, "", false, 2),
        LifeCategoryEntity("cat_health", "Health & Vitality", "favorite", "#22C55E", "Fitness, sleep, nutrition & physical energy", 4, "", false, 3),
        LifeCategoryEntity("cat_growth", "Personal Growth", "auto_awesome", "#F5C76B", "Mindset, discipline, reading & lifelong learning", 3, "", false, 4),
        LifeCategoryEntity("cat_software", "Software & Tech", "code", "#60A5FA", "Engineering craft, apps & certifications", 3, "", false, 5),
        LifeCategoryEntity("cat_mindfulness", "Mental Well-being", "spa", "#C4B5FD", "Calm focus, gratitude & emotional resilience", 3, "", false, 6),
        LifeCategoryEntity("cat_family", "Family & Home", "home", "#F472B6", "Meaningful time, dream home & loved ones", 3, "", false, 7),
        LifeCategoryEntity("cat_travel", "Travel & Experiences", "flight", "#FB923C", "Exploration, adventure & memorable milestones", 2, "", false, 8),
        LifeCategoryEntity("cat_creativity", "Creativity & Craft", "palette", "#E879F9", "Writing, art, design & original creation", 2, "", false, 9)
    )

    val defaultAffirmations: List<AffirmationEntity> = listOf(
        AffirmationEntity("aff_1", "I turn clear vision into steady, meaningful daily action.", "Consistency", "I am", null, true, false),
        AffirmationEntity("aff_2", "I manage my money intentionally and build lasting financial discipline.", "Financial Discipline", "I choose", null, true, false),
        AffirmationEntity("aff_3", "I improve my craft every week through focused learning and practice.", "Career Growth", "I am becoming", null, false, false),
        AffirmationEntity("aff_4", "I am capable of building valuable projects through patience and persistence.", "Business Growth", "I am", null, false, false),
        AffirmationEntity("aff_5", "I honor my energy with healthy routines that support my long-term ambitions.", "Health Habits", "I choose", null, false, false),
        AffirmationEntity("aff_6", "When obstacles appear, I adapt calmly and take the next practical step.", "Resilience", "I can", null, false, false),
        AffirmationEntity("aff_7", "I appreciate the progress I have already made while working toward what comes next.", "Gratitude", "I appreciate", null, false, false),
        AffirmationEntity("aff_8", "I protect my focus for the three priorities that matter most today.", "Focus", "I commit to", null, false, false),
        AffirmationEntity("aff_9", "I am becoming more organized, disciplined, and confident with every promise I keep to myself.", "Self-Confidence", "I am becoming", null, false, false),
        AffirmationEntity("aff_10", "Small disciplined actions compounded over months create extraordinary results.", "Discipline", "I believe", null, false, false)
    )

    // Locked by default: never fabricate earned achievements before real user actions.
    val defaultAchievements: List<AchievementEntity> = listOf(
        AchievementEntity("ach_first_goal", "First Horizon Set", "Create your first personal goal.", "Goals", "flag"),
        AchievementEntity("ach_first_complete", "Summit Reached", "Complete a goal from start to finish.", "Goals", "emoji_events"),
        AchievementEntity("ach_first_milestone", "Milestone Unlocked", "Complete your first goal milestone.", "Milestones", "military_tech"),
        AchievementEntity("ach_habit_streak_7", "Seven-Day Rhythm", "Maintain a 7-day habit consistency streak.", "Habits", "local_fire_department"),
        AchievementEntity("ach_first_manifest", "Mindful Morning", "Complete your first manifestation ritual.", "Manifestation", "self_improvement"),
        AchievementEntity("ach_first_board", "Visual Architect", "Build your first digital vision board.", "Vision", "dashboard"),
        AchievementEntity("ach_first_journal", "Reflective Writer", "Save your first personal or gratitude journal entry.", "Journal", "edit_note"),
        AchievementEntity("ach_first_focus", "Deep Work Spark", "Finish a focused work session linked to a goal.", "Focus", "timer"),
        AchievementEntity("ach_first_finance", "Steward of Wealth", "Log your first financial goal contribution.", "Finance", "savings"),
        AchievementEntity("ach_life_balance", "Centered Compass", "Complete a Life Balance Wheel reflection.", "Reflection", "donut_large")
    )

    val originalQuotes: List<MotivationalQuote> = listOf(
        MotivationalQuote("q1", "Your future is built through the quiet, deliberate actions you complete today.", "Consistency"),
        MotivationalQuote("q2", "Clarity turns distant wishes into milestones you can actually walk toward.", "Focus"),
        MotivationalQuote("q3", "Discipline is simply keeping the promises you made to your future self.", "Discipline"),
        MotivationalQuote("q4", "Visualize the summit to inspire your climb, then focus on the very next foothold.", "Personal Growth"),
        MotivationalQuote("q5", "Financial calm grows from intentional choices repeated month after month.", "Financial Responsibility"),
        MotivationalQuote("q6", "Progress rarely moves in a straight line; returning after a pause is what matters.", "Resilience"),
        MotivationalQuote("q7", "Gratitude anchors your mind in what is strong so you can build what is next.", "Gratitude"),
        MotivationalQuote("q8", "Mastery belongs to those who show up for thirty focused minutes even on busy days.", "Learning")
    )

    val goalTemplates: List<GoalTemplate> = listOf(
        GoalTemplate(
            id = "tpl_emergency",
            title = "Build an Emergency Fund",
            description = "Create a dedicated 6-month financial safety cushion through steady monthly contributions.",
            categoryName = "Financial Freedom",
            horizon = GoalHorizon.YEARLY,
            measurementType = GoalMeasurementType.FINANCIAL,
            targetValue = 300000.0,
            unit = "₹",
            financialType = FinancialGoalType.EMERGENCY_FUND,
            sampleMilestones = listOf("First ₹50,000 milestone", "Three-month buffer", "Full six-month fund"),
            sampleAffirmation = "I build financial security steadily with every intentional saving decision."
        ),
        GoalTemplate(
            id = "tpl_debt_free",
            title = "Become Debt-Free",
            description = "Systematically reduce outstanding personal or credit balances ahead of schedule.",
            categoryName = "Financial Freedom",
            horizon = GoalHorizon.YEARLY,
            measurementType = GoalMeasurementType.REDUCTION,
            targetValue = 0.0,
            unit = "₹",
            financialType = FinancialGoalType.DEBT_REPAYMENT,
            sampleMilestones = listOf("Audit all balances", "Clear highest-interest balance", "Zero debt milestone"),
            sampleAffirmation = "Every repayment expands my financial freedom and peace of mind."
        ),
        GoalTemplate(
            id = "tpl_launch_app",
            title = "Launch a Mobile Application",
            description = "Design, engineer, test, and publish an independent Android application.",
            categoryName = "Software & Tech",
            horizon = GoalHorizon.QUARTERLY,
            measurementType = GoalMeasurementType.MILESTONE_BASED,
            targetValue = 100.0,
            unit = "%",
            sampleMilestones = listOf("Architecture & prototype", "Core feature complete", "Testing & polish", "Store launch"),
            sampleAffirmation = "I ship meaningful software by breaking complex builds into daily commits."
        ),
        GoalTemplate(
            id = "tpl_read_24",
            title = "Read 24 Books This Year",
            description = "Read two non-fiction or craft books every month with brief key takeaways.",
            categoryName = "Personal Growth",
            horizon = GoalHorizon.YEARLY,
            measurementType = GoalMeasurementType.NUMERIC,
            targetValue = 24.0,
            unit = "books",
            sampleMilestones = listOf("6 books (Q1)", "12 books (Mid-year)", "18 books (Q3)", "24 books completed"),
            sampleAffirmation = "Daily reading sharpens my perspective and compounds my knowledge."
        ),
        GoalTemplate(
            id = "tpl_freelance_rev",
            title = "Grow Freelance & Business Revenue",
            description = "Build recurring client work and deliver high-value software projects.",
            categoryName = "Business & Projects",
            horizon = GoalHorizon.YEARLY,
            measurementType = GoalMeasurementType.FINANCIAL,
            targetValue = 1000000.0,
            unit = "₹",
            financialType = FinancialGoalType.BUSINESS_REVENUE,
            sampleMilestones = listOf("₹2.5L Q1 revenue", "₹5L Mid-year", "₹7.5L Q3", "₹10L annual target"),
            sampleAffirmation = "I deliver dependable value and attract rewarding long-term collaborations."
        ),
        GoalTemplate(
            id = "tpl_fitness",
            title = "Complete 200 Active Workouts",
            description = "Build lifelong physical strength and stamina with consistent weekly movement.",
            categoryName = "Health & Vitality",
            horizon = GoalHorizon.YEARLY,
            measurementType = GoalMeasurementType.NUMERIC,
            targetValue = 200.0,
            unit = "workouts",
            sampleMilestones = listOf("50 sessions", "100 sessions", "150 sessions", "200 sessions"),
            sampleAffirmation = "I treat movement as a daily investment in clarity, vitality, and strength."
        )
    )
}
