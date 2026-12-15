package com.example.core.model

import java.math.BigDecimal

enum class GoalHorizon(val label: String, val shortLabel: String, val rank: Int) {
    LIFETIME("Lifetime Vision", "Lifetime", 0),
    TEN_YEAR("10-Year Goal", "10-Yr", 1),
    FIVE_YEAR("5-Year Goal", "5-Yr", 2),
    THREE_YEAR("3-Year Goal", "3-Yr", 3),
    YEARLY("Yearly Goal", "Yearly", 4),
    HALF_YEARLY("Half-Yearly", "6-Mo", 5),
    QUARTERLY("Quarterly Goal", "Quarterly", 6),
    MONTHLY("Monthly Goal", "Monthly", 7),
    WEEKLY("Weekly Goal", "Weekly", 8),
    DAILY("Daily Goal", "Daily", 9)
}

enum class GoalMeasurementType(val label: String, val defaultUnit: String) {
    COMPLETION("Completion", "done"),
    NUMERIC("Numeric Target", "units"),
    FINANCIAL("Financial Target", "₹"),
    PERCENTAGE("Percentage", "%"),
    DURATION("Duration (Hours)", "hrs"),
    FREQUENCY("Weekly Frequency", "days/wk"),
    HABIT_BASED("Habit-Based", "sessions"),
    REDUCTION("Reduction Target", "units"),
    MILESTONE_BASED("Milestone-Based", "milestones"),
    CUSTOM("Custom Metric", "pts")
}

enum class GoalStatus(val label: String, val isActive: Boolean) {
    IDEA("Idea", false),
    PLANNED("Planned", true),
    NOT_STARTED("Not Started", true),
    IN_PROGRESS("In Progress", true),
    ON_TRACK("On Track", true),
    AT_RISK("At Risk", true),
    BEHIND_SCHEDULE("Behind Schedule", true),
    ON_HOLD("On Hold", false),
    COMPLETED("Completed", false),
    CANCELLED("Cancelled", false),
    ARCHIVED("Archived", false)
}

enum class GoalPriority(val label: String, val weight: Int) {
    CRITICAL("Critical", 4),
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1),
    SOMEDAY("Someday", 0)
}

enum class FinancialGoalType(val label: String) {
    NONE("Not Financial"),
    EMERGENCY_FUND("Emergency Fund"),
    SAVINGS_TARGET("Savings Target"),
    DEBT_REPAYMENT("Debt Repayment"),
    ADDITIONAL_INCOME("Additional Income"),
    BUSINESS_REVENUE("Business Revenue"),
    RECURRING_REVENUE("Recurring Revenue"),
    INVESTMENT("Investment Contribution"),
    DREAM_HOME("Dream Home Fund"),
    DREAM_CAR("Dream Car Fund"),
    TRAVEL_FUND("Travel Fund"),
    EDUCATION_FUND("Education Fund")
}

enum class HabitCompletionStatus {
    COMPLETED,
    PARTIAL,
    SKIPPED
}

enum class JournalType(val label: String) {
    DAILY("Daily Journal"),
    MORNING("Morning Pages"),
    EVENING("Evening Reflection"),
    GRATITUDE("Gratitude"),
    MANIFESTATION("Manifestation"),
    FUTURE_SELF("Future Self"),
    VICTORY("Victory Win"),
    FINANCIAL("Financial Reflection"),
    CAREER("Career & Skills"),
    WEEKLY_REVIEW("Weekly Review"),
    MONTHLY_REVIEW("Monthly Review"),
    ANNUAL_REVIEW("Annual Review")
}

enum class MoodType(val label: String, val score: Int) {
    EXCELLENT("Excellent", 5),
    MOTIVATED("Motivated", 5),
    HAPPY("Happy", 4),
    CALM("Calm", 4),
    NEUTRAL("Neutral", 3),
    TIRED("Tired", 2),
    STRESSED("Stressed", 2),
    FRUSTRATED("Frustrated", 1),
    SAD("Sad", 1)
}

enum class VisionElementType {
    IMAGE,
    QUOTE,
    AFFIRMATION,
    GOAL_CARD,
    NOTE
}

enum class AppThemeId(val displayName: String, val isDark: Boolean) {
    VISION_PURPLE("Vision Purple", true),
    ROYAL_GOLD("Royal Gold", true),
    MIDNIGHT_AMOLED("Midnight AMOLED", true),
    COSMIC_DREAMS("Cosmic Dreams", true),
    EMERALD_GROWTH("Emerald Growth", true),
    OCEAN_CALM("Ocean Calm", true),
    SUNRISE("Sunrise", false),
    SUNSET_MOTIVATION("Sunset Motivation", true),
    MINIMAL_WHITE("Minimal White", false),
    FOREST_FOCUS("Forest Focus", true),
    ROSE_QUARTZ("Rose Quartz", false),
    DEEP_NAVY("Deep Navy", true),
    VINTAGE_JOURNAL("Vintage Journal", false),
    MATERIAL_YOU("Material You", true),
    CUSTOM("Custom Theme", true)
}

data class GoalProgressSnapshot(
    val rawRatio: Double,
    val displayPercent: Float,
    val isOverachieved: Boolean,
    val overachievementPercent: Float,
    val formulaUsed: String
)

data class GoalProjection(
    val expectedProgressRatio: Double,
    val actualProgressRatio: Double,
    val progressGapRatio: Double,
    val remainingAmount: BigDecimal,
    val daysRemaining: Long,
    val requiredDailyAverage: BigDecimal?,
    val requiredWeeklyEffort: BigDecimal?,
    val requiredMonthlyContribution: BigDecimal?,
    val estimatedDaysToComplete: Long?,
    val paceLabel: String
)

data class DecompositionPlan(
    val goalTitle: String,
    val totalRemaining: BigDecimal,
    val unit: String,
    val quarterlyTarget: BigDecimal,
    val monthlyTarget: BigDecimal,
    val weeklyTarget: BigDecimal,
    val dailyTarget: BigDecimal,
    val suggestedMilestones: List<String>,
    val suggestedDailyAction: String
)

data class HabitAnalyticsSnapshot(
    val habitId: String,
    val currentStreak: Int,
    val longestStreak: Int,
    val completionRate: Float,
    val totalCompletions: Int,
    val skippedCount: Int,
    val last28Days: List<DayCompletionState>
)

data class DayCompletionState(
    val epochDay: Long,
    val status: HabitCompletionStatus?
)

data class MotivationalQuote(
    val id: String,
    val text: String,
    val category: String,
    val isOriginal: Boolean = true
)

data class GoalTemplate(
    val id: String,
    val title: String,
    val description: String,
    val categoryName: String,
    val horizon: GoalHorizon,
    val measurementType: GoalMeasurementType,
    val targetValue: Double,
    val unit: String,
    val financialType: FinancialGoalType = FinancialGoalType.NONE,
    val sampleMilestones: List<String>,
    val sampleAffirmation: String
)
