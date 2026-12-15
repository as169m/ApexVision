package com.example.engine

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import com.example.core.database.GoalEntity
import com.example.core.database.HabitCompletionEntity
import com.example.core.database.MilestoneEntity
import com.example.core.model.DayCompletionState
import com.example.core.model.DecompositionPlan
import com.example.core.model.GoalMeasurementType
import com.example.core.model.GoalProgressSnapshot
import com.example.core.model.GoalProjection
import com.example.core.model.HabitAnalyticsSnapshot
import com.example.core.model.HabitCompletionStatus
import java.math.BigDecimal
import java.math.RoundingMode
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.max
import kotlin.math.min

/**
 * Deterministic goal progress & projection engine implementing Section 10, 21, and 84 rules.
 * Keeps raw progress values separate from UI-capped percentages and uses BigDecimal for financial accuracy.
 */
object GoalProgressEngine {

    fun calculateProgress(
        goal: GoalEntity,
        milestones: List<MilestoneEntity> = emptyList(),
        completedHabitOccurrences: Int = 0,
        eligibleHabitOccurrences: Int = 0
    ): GoalProgressSnapshot {
        val type = GoalMeasurementType.entries.firstOrNull { it.name == goal.measurementType }
            ?: GoalMeasurementType.NUMERIC

        return when (type) {
            GoalMeasurementType.COMPLETION -> {
                val done = goal.status == "COMPLETED" || goal.currentValue >= 1.0
                val raw = if (done) 1.0 else 0.0
                GoalProgressSnapshot(raw, (raw * 100f).toFloat(), false, 0f, "Completion (0% or 100%)")
            }

            GoalMeasurementType.MILESTONE_BASED -> {
                val required = milestones.filter { !it.isOptional }.ifEmpty { milestones }
                val totalWeight = required.sumOf { max(0.0, it.weight) }
                val completedWeight = required.filter { it.isCompleted }.sumOf { max(0.0, it.weight) }
                val raw = if (totalWeight <= 0.0) {
                    safeRatio(goal.currentValue - goal.startingValue, goal.targetValue - goal.startingValue)
                } else {
                    completedWeight / totalWeight
                }
                toSnapshot(raw, "Weighted Milestones: CompletedWeight / TotalWeight")
            }

            GoalMeasurementType.HABIT_BASED -> {
                val raw = if (eligibleHabitOccurrences > 0) {
                    completedHabitOccurrences.toDouble() / eligibleHabitOccurrences.toDouble()
                } else {
                    safeRatio(goal.currentValue - goal.startingValue, goal.targetValue - goal.startingValue)
                }
                toSnapshot(raw, "Habit Ratio: CompletedScheduled / EligibleScheduled")
            }

            GoalMeasurementType.REDUCTION -> {
                val denom = goal.startingValue - goal.targetValue
                val raw = if (denom <= 0.0) {
                    if (goal.currentValue <= goal.targetValue) 1.0 else 0.0
                } else {
                    (goal.startingValue - goal.currentValue) / denom
                }
                toSnapshot(raw, "Reduction: (Starting - Current) / (Starting - Target)")
            }

            GoalMeasurementType.FINANCIAL,
            GoalMeasurementType.NUMERIC,
            GoalMeasurementType.PERCENTAGE,
            GoalMeasurementType.DURATION,
            GoalMeasurementType.FREQUENCY,
            GoalMeasurementType.CUSTOM -> {
                val denom = goal.targetValue - goal.startingValue
                val raw = if (denom <= 0.0) {
                    if (goal.currentValue >= goal.targetValue && goal.targetValue > 0.0) 1.0 else 0.0
                } else {
                    (goal.currentValue - goal.startingValue) / denom
                }
                toSnapshot(raw, "Increasing: (Current - Starting) / (Target - Starting)")
            }
        }
    }

    fun calculateProjection(
        goal: GoalEntity,
        todayEpochDay: Long,
        progressSnapshot: GoalProgressSnapshot
    ): GoalProjection {
        val totalDays = max(1L, goal.targetDateEpochDay - goal.startDateEpochDay)
        val elapsedDays = (todayEpochDay - goal.startDateEpochDay).coerceIn(0L, totalDays)
        val remainingDays = max(0L, goal.targetDateEpochDay - todayEpochDay)

        val expectedRatio = (elapsedDays.toDouble() / totalDays.toDouble()).coerceIn(0.0, 1.0)
        val actualRatio = progressSnapshot.rawRatio.coerceAtLeast(0.0)
        val gap = actualRatio - expectedRatio

        val type = GoalMeasurementType.entries.firstOrNull { it.name == goal.measurementType }
            ?: GoalMeasurementType.NUMERIC

        val currentBd = BigDecimal.valueOf(goal.currentValue)
        val targetBd = BigDecimal.valueOf(goal.targetValue)
        val startBd = BigDecimal.valueOf(goal.startingValue)

        val remaining = if (type == GoalMeasurementType.REDUCTION) {
            (currentBd - targetBd).max(BigDecimal.ZERO)
        } else {
            (targetBd - currentBd).max(BigDecimal.ZERO)
        }.setScale(2, RoundingMode.HALF_UP)

        val reqDaily = if (remainingDays > 0 && remaining > BigDecimal.ZERO) {
            remaining.divide(BigDecimal.valueOf(remainingDays), 2, RoundingMode.HALF_UP)
        } else null

        val reqWeekly = reqDaily?.multiply(BigDecimal.valueOf(7))?.setScale(2, RoundingMode.HALF_UP)
        val reqMonthly = reqDaily?.multiply(BigDecimal.valueOf(30))?.setScale(2, RoundingMode.HALF_UP)

        val achievedDelta = if (type == GoalMeasurementType.REDUCTION) {
            (startBd - currentBd).max(BigDecimal.ZERO)
        } else {
            (currentBd - startBd).max(BigDecimal.ZERO)
        }
        val estimatedDays = if (elapsedDays > 0 && achievedDelta > BigDecimal.ZERO && remaining > BigDecimal.ZERO) {
            val dailyPace = achievedDelta.divide(BigDecimal.valueOf(elapsedDays), 6, RoundingMode.HALF_UP)
            if (dailyPace > BigDecimal.ZERO) {
                remaining.divide(dailyPace, 0, RoundingMode.CEILING).toLong()
            } else null
        } else if (remaining.compareTo(BigDecimal.ZERO) == 0) {
            0L
        } else null

        val paceLabel = when {
            actualRatio >= 1.0 -> "Target Reached"
            remainingDays == 0L -> "Review & Reschedule"
            gap >= 0.05 -> "Ahead of Pace (Estimate)"
            gap >= -0.08 -> "On Track (Estimate)"
            else -> "Needs Pace Adjustment (Estimate)"
        }

        return GoalProjection(
            expectedProgressRatio = expectedRatio,
            actualProgressRatio = actualRatio,
            progressGapRatio = gap,
            remainingAmount = remaining,
            daysRemaining = remainingDays,
            requiredDailyAverage = reqDaily,
            requiredWeeklyEffort = reqWeekly,
            requiredMonthlyContribution = reqMonthly,
            estimatedDaysToComplete = estimatedDays,
            paceLabel = paceLabel
        )
    }

    private fun safeRatio(num: Double, denom: Double): Double {
        if (denom == 0.0) return 0.0
        return num / denom
    }

    private fun toSnapshot(raw: Double, formula: String): GoalProgressSnapshot {
        val safeRaw = if (raw.isNaN() || raw.isInfinite()) 0.0 else raw
        val clamped = safeRaw.coerceIn(0.0, 1.0)
        val overachieved = safeRaw > 1.0
        val overPct = if (overachieved) ((safeRaw - 1.0) * 100.0).toFloat() else 0f
        return GoalProgressSnapshot(
            rawRatio = safeRaw,
            displayPercent = (clamped * 100.0).toFloat(),
            isOverachieved = overachieved,
            overachievementPercent = overPct,
            formulaUsed = formula
        )
    }
}

/**
 * Prevents circular parent-child goal dependencies and resolves ancestor/descendant chains.
 */
object GoalHierarchyEngine {

    fun wouldCreateCycle(
        goalId: String,
        proposedParentId: String?,
        allGoals: List<GoalEntity>
    ): Boolean {
        if (proposedParentId == null) return false
        if (proposedParentId == goalId) return true

        val byId = allGoals.associateBy { it.id }
        val visited = mutableSetOf<String>()
        var cursor: String? = proposedParentId
        while (cursor != null) {
            if (cursor == goalId) return true
            if (!visited.add(cursor)) return true
            cursor = byId[cursor]?.parentGoalId
        }
        return false
    }

    fun getChildren(parentId: String, allGoals: List<GoalEntity>): List<GoalEntity> {
        return allGoals.filter { it.parentGoalId == parentId }
    }

    fun getAncestorChain(goalId: String, allGoals: List<GoalEntity>): List<GoalEntity> {
        val byId = allGoals.associateBy { it.id }
        val chain = mutableListOf<GoalEntity>()
        val visited = mutableSetOf<String>()
        var cursor = byId[goalId]?.parentGoalId
        while (cursor != null && visited.add(cursor)) {
            val parent = byId[cursor] ?: break
            chain.add(parent)
            cursor = parent.parentGoalId
        }
        return chain.reversed()
    }
}

/**
 * Converts a large numeric/financial target into mathematical quarterly, monthly, weekly, and daily estimates.
 */
object GoalDecompositionEngine {

    fun decompose(
        title: String,
        remainingAmount: Double,
        remainingDays: Long,
        unit: String
    ): DecompositionPlan {
        val safeRemaining = BigDecimal.valueOf(max(0.0, remainingAmount)).setScale(2, RoundingMode.HALF_UP)
        val safeDays = max(1L, remainingDays)

        val daily = safeRemaining.divide(BigDecimal.valueOf(safeDays), 2, RoundingMode.HALF_UP)
        val weekly = daily.multiply(BigDecimal.valueOf(min(7L, safeDays))).setScale(2, RoundingMode.HALF_UP)
        val monthly = daily.multiply(BigDecimal.valueOf(min(30L, safeDays))).setScale(2, RoundingMode.HALF_UP)
        val quarterly = daily.multiply(BigDecimal.valueOf(min(90L, safeDays))).setScale(2, RoundingMode.HALF_UP)

        val q1 = safeRemaining.multiply(BigDecimal("0.25")).setScale(0, RoundingMode.HALF_UP)
        val q2 = safeRemaining.multiply(BigDecimal("0.50")).setScale(0, RoundingMode.HALF_UP)
        val q3 = safeRemaining.multiply(BigDecimal("0.75")).setScale(0, RoundingMode.HALF_UP)
        val q4 = safeRemaining.setScale(0, RoundingMode.HALF_UP)

        val milestones = listOf(
            "25% Checkpoint ($q1 $unit)",
            "50% Midpoint ($q2 $unit)",
            "75% Momentum ($q3 $unit)",
            "100% Target Complete ($q4 $unit)"
        )

        return DecompositionPlan(
            goalTitle = title,
            totalRemaining = safeRemaining,
            unit = unit,
            quarterlyTarget = quarterly,
            monthlyTarget = monthly,
            weeklyTarget = weekly,
            dailyTarget = daily,
            suggestedMilestones = milestones,
            suggestedDailyAction = "Advance \"$title\" by ~$daily $unit today"
        )
    }
}

/**
 * Deterministic habit analytics distinguishing skipped days from missed days.
 */
object HabitAnalyticsEngine {

    fun analyze(
        habitId: String,
        completions: List<HabitCompletionEntity>,
        todayEpochDay: Long
    ): HabitAnalyticsSnapshot {
        val map = completions
            .filter { it.habitId == habitId }
            .associateBy { it.epochDay }

        var totalCompleted = 0
        var skipped = 0
        map.values.forEach {
            when (it.status) {
                HabitCompletionStatus.COMPLETED.name,
                HabitCompletionStatus.PARTIAL.name -> totalCompleted++
                HabitCompletionStatus.SKIPPED.name -> skipped++
            }
        }

        // Current streak: skipped days preserve grace without adding to streak count
        var currentStreak = 0
        var cursor = todayEpochDay
        val todayEntry = map[todayEpochDay]
        if (todayEntry == null) {
            cursor = todayEpochDay - 1
        }
        while (true) {
            val rec = map[cursor] ?: break
            when (rec.status) {
                HabitCompletionStatus.COMPLETED.name,
                HabitCompletionStatus.PARTIAL.name -> currentStreak++
                HabitCompletionStatus.SKIPPED.name -> { /* Grace skip preserves streak */ }
                else -> break
            }
            cursor--
        }

        // Longest streak across recorded history
        val sortedDays = map.keys.sorted()
        var longest = 0
        var running = 0
        var prevDay: Long? = null
        for (day in sortedDays) {
            val status = map[day]?.status
            if (prevDay != null && day != prevDay + 1) {
                running = 0
            }
            when (status) {
                HabitCompletionStatus.COMPLETED.name,
                HabitCompletionStatus.PARTIAL.name -> {
                    running++
                    if (running > longest) longest = running
                }
                HabitCompletionStatus.SKIPPED.name -> { /* Preserve running streak */ }
                else -> running = 0
            }
            prevDay = day
        }

        val last28 = (27 downTo 0).map { offset ->
            val d = todayEpochDay - offset
            val st = map[d]?.status?.let { s ->
                HabitCompletionStatus.entries.firstOrNull { it.name == s }
            }
            DayCompletionState(d, st)
        }

        val eligible28 = last28.count { it.status != HabitCompletionStatus.SKIPPED }.coerceAtLeast(1)
        val completed28 = last28.count {
            it.status == HabitCompletionStatus.COMPLETED || it.status == HabitCompletionStatus.PARTIAL
        }
        val rate = (completed28.toFloat() / eligible28.toFloat()).coerceIn(0f, 1f)

        return HabitAnalyticsSnapshot(
            habitId = habitId,
            currentStreak = currentStreak,
            longestStreak = max(longest, currentStreak),
            completionRate = rate,
            totalCompletions = totalCompleted,
            skippedCount = skipped,
            last28Days = last28
        )
    }
}

/**
 * Portable AES-256-GCM authenticated encryption using PBKDF2WithHmacSHA256.
 * Never embeds or stores the user passphrase in the output payload.
 */
@OptIn(ExperimentalEncodingApi::class)
object BackupEncryptionEngine {
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val ITERATIONS = 65_536
    private const val KEY_LEN_BITS = 256
    private const val HEADER = "APEXVISION_ENC_V1:"

    fun encrypt(plaintext: String, passphrase: String): String {
        require(passphrase.length >= 6) { "Backup passphrase must be at least 6 characters." }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { rng.nextBytes(it) }

        val secretKey = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        val combined = ByteArray(SALT_LEN + IV_LEN + ciphertext.size)
        System.arraycopy(salt, 0, combined, 0, SALT_LEN)
        System.arraycopy(iv, 0, combined, SALT_LEN, IV_LEN)
        System.arraycopy(ciphertext, 0, combined, SALT_LEN + IV_LEN, ciphertext.size)

        return HEADER + Base64.encode(combined)
    }

    fun decrypt(encodedPayload: String, passphrase: String): String {
        require(encodedPayload.startsWith(HEADER)) { "Unrecognized Apex Vision backup format." }
        val raw = Base64.decode(encodedPayload.removePrefix(HEADER))
        require(raw.size > SALT_LEN + IV_LEN) { "Backup payload is truncated or corrupted." }

        val salt = raw.copyOfRange(0, SALT_LEN)
        val iv = raw.copyOfRange(SALT_LEN, SALT_LEN + IV_LEN)
        val ciphertext = raw.copyOfRange(SALT_LEN + IV_LEN, raw.size)

        val secretKey = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        val plainBytes = cipher.doFinal(ciphertext)
        return String(plainBytes, Charsets.UTF_8)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, ITERATIONS, KEY_LEN_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}
