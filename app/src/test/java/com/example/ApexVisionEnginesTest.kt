package com.example

import com.example.core.database.GoalEntity
import com.example.core.database.HabitCompletionEntity
import com.example.core.database.MilestoneEntity
import com.example.core.model.GoalHorizon
import com.example.core.model.GoalMeasurementType
import com.example.core.model.HabitCompletionStatus
import com.example.engine.GoalDecompositionEngine
import com.example.engine.GoalHierarchyEngine
import com.example.engine.GoalProgressEngine
import com.example.engine.HabitAnalyticsEngine
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class ApexVisionEnginesTest {

    @Test
    fun numericIncreasingGoal_calculatesRatioAndOverachievement() {
        val goal = GoalEntity(
            id = "g1",
            title = "Read 20 Books",
            categoryId = "cat_growth",
            horizon = GoalHorizon.YEARLY.name,
            measurementType = GoalMeasurementType.NUMERIC.name,
            startDateEpochDay = 100L,
            targetDateEpochDay = 200L,
            startingValue = 0.0,
            currentValue = 25.0,
            targetValue = 20.0,
            unit = "books"
        )
        val snap = GoalProgressEngine.calculateProgress(goal)
        assertEquals(1.25, snap.rawRatio, 0.001)
        assertEquals(100f, snap.displayPercent, 0.01f)
        assertTrue(snap.isOverachieved)
        assertEquals(25f, snap.overachievementPercent, 0.01f)
    }

    @Test
    fun reductionGoal_calculatesDebtPayoffCorrectly() {
        val debt = GoalEntity(
            id = "g_debt",
            title = "Clear Credit Card",
            categoryId = "cat_finance",
            horizon = GoalHorizon.YEARLY.name,
            measurementType = GoalMeasurementType.REDUCTION.name,
            startDateEpochDay = 0L,
            targetDateEpochDay = 100L,
            startingValue = 100_000.0,
            currentValue = 40_000.0,
            targetValue = 0.0,
            unit = "₹"
        )
        val snap = GoalProgressEngine.calculateProgress(debt)
        assertEquals(0.60, snap.rawRatio, 0.001)
        assertEquals(60f, snap.displayPercent, 0.01f)
    }

    @Test
    fun weightedMilestones_excludesOptionalAndWeightsRequired() {
        val goal = GoalEntity(
            id = "g_launch",
            title = "Launch Android App",
            categoryId = "cat_software",
            horizon = GoalHorizon.QUARTERLY.name,
            measurementType = GoalMeasurementType.MILESTONE_BASED.name,
            startDateEpochDay = 0L,
            targetDateEpochDay = 90L
        )
        val milestones = listOf(
            MilestoneEntity("m1", "g_launch", "Architecture", weight = 1.0, isCompleted = true),
            MilestoneEntity("m2", "g_launch", "Core Build", weight = 3.0, isCompleted = true),
            MilestoneEntity("m3", "g_launch", "Launch", weight = 1.0, isCompleted = false),
            MilestoneEntity("m4", "g_launch", "Optional Bonus", weight = 5.0, isCompleted = false, isOptional = true)
        )
        val snap = GoalProgressEngine.calculateProgress(goal, milestones)
        assertEquals(0.80, snap.rawRatio, 0.001)
        assertEquals(80f, snap.displayPercent, 0.01f)
    }

    @Test
    fun zeroDenominatorGoal_doesNotProduceNaN() {
        val goal = GoalEntity(
            id = "g_zero",
            title = "Edge Case",
            categoryId = "cat_growth",
            horizon = GoalHorizon.MONTHLY.name,
            measurementType = GoalMeasurementType.NUMERIC.name,
            startDateEpochDay = 10L,
            targetDateEpochDay = 20L,
            startingValue = 50.0,
            currentValue = 50.0,
            targetValue = 50.0
        )
        val snap = GoalProgressEngine.calculateProgress(goal)
        assertFalse(snap.rawRatio.isNaN())
        assertEquals(100f, snap.displayPercent, 0.01f)
    }

    @Test
    fun projectionEngine_computesRemainingAndRequiredDailyAverage() {
        val goal = GoalEntity(
            id = "g_fin",
            title = "Emergency Fund",
            categoryId = "cat_finance",
            horizon = GoalHorizon.YEARLY.name,
            measurementType = GoalMeasurementType.FINANCIAL.name,
            startDateEpochDay = 100L,
            targetDateEpochDay = 200L,
            startingValue = 0.0,
            currentValue = 20_000.0,
            targetValue = 100_000.0,
            unit = "₹"
        )
        val snap = GoalProgressEngine.calculateProgress(goal)
        val proj = GoalProgressEngine.calculateProjection(goal, todayEpochDay = 120L, progressSnapshot = snap)
        assertEquals(80L, proj.daysRemaining)
        assertEquals(BigDecimal("80000.00"), proj.remainingAmount)
        assertEquals(BigDecimal("1000.00"), proj.requiredDailyAverage)
    }

    @Test
    fun hierarchyEngine_preventsSelfAndMultiHopCycles() {
        val gA = GoalEntity("A", "Vision", categoryId = "c", horizon = "LIFETIME", measurementType = "COMPLETION", startDateEpochDay = 0, targetDateEpochDay = 10, parentGoalId = null)
        val gB = GoalEntity("B", "Yearly", categoryId = "c", horizon = "YEARLY", measurementType = "COMPLETION", startDateEpochDay = 0, targetDateEpochDay = 10, parentGoalId = "A")
        val gC = GoalEntity("C", "Monthly", categoryId = "c", horizon = "MONTHLY", measurementType = "COMPLETION", startDateEpochDay = 0, targetDateEpochDay = 10, parentGoalId = "B")
        val all = listOf(gA, gB, gC)

        assertTrue(GoalHierarchyEngine.wouldCreateCycle("A", "A", all))
        assertTrue(GoalHierarchyEngine.wouldCreateCycle("A", "C", all))
        assertFalse(GoalHierarchyEngine.wouldCreateCycle("C", "A", all))
        assertEquals(listOf("A", "B"), GoalHierarchyEngine.getAncestorChain("C", all).map { it.id })
    }

    @Test
    fun decompositionEngine_breaksDownAnnualTarget() {
        val plan = GoalDecompositionEngine.decompose("Annual Revenue", 1_000_000.0, 365L, "₹")
        assertEquals(4, plan.suggestedMilestones.size)
        assertTrue(plan.dailyTarget > BigDecimal.ZERO)
        assertTrue(plan.monthlyTarget > plan.weeklyTarget)
    }

    @Test
    fun habitAnalytics_graceSkipPreservesStreakWithoutCountingAgainstRate() {
        val today = 20_000L
        val completions = listOf(
            HabitCompletionEntity("c1", "h1", today, HabitCompletionStatus.COMPLETED.name),
            HabitCompletionEntity("c2", "h1", today - 1, HabitCompletionStatus.SKIPPED.name),
            HabitCompletionEntity("c3", "h1", today - 2, HabitCompletionStatus.COMPLETED.name),
            HabitCompletionEntity("c4", "h1", today - 3, HabitCompletionStatus.COMPLETED.name)
        )
        val stats = HabitAnalyticsEngine.analyze("h1", completions, today)
        assertEquals(3, stats.currentStreak)
        assertEquals(3, stats.longestStreak)
        assertEquals(1, stats.skippedCount)
        assertEquals(28, stats.last28Days.size)
    }

    @Test
    fun backupEncryption_roundTripsAndRejectsWrongPassphrase() {
        val secretJson = """{"goals":[{"id":"1","title":"Private Goal"}]}"""
        val encrypted = com.example.engine.BackupEncryptionEngine.encrypt(secretJson, "StrongPass2026!")

        assertTrue(encrypted.startsWith("APEXVISION_ENC_V1:"))
        assertFalse(encrypted.contains("Private Goal"))
        assertFalse(encrypted.contains("StrongPass2026!"))

        val decrypted = com.example.engine.BackupEncryptionEngine.decrypt(encrypted, "StrongPass2026!")
        assertEquals(secretJson, decrypted)

        assertThrows(Exception::class.java) {
            com.example.engine.BackupEncryptionEngine.decrypt(encrypted, "WrongPassphrase!")
        }
    }
}
