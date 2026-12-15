package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.ApexVisionDatabase
import com.example.core.database.GoalEntity
import com.example.core.database.MilestoneEntity
import com.example.engine.BackupEncryptionEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: ApexVisionDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ApexVisionDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun appNameResource_matchesApexVision() {
        assertEquals("Apex Vision", context.getString(R.string.app_name))
    }

    @Test
    fun roomDatabase_persistsGoalAndCascadesMilestonesOnDelete() = runTest {
        val goal = GoalEntity(
            id = "goal_test_1",
            title = "Build Savings Buffer",
            categoryId = "cat_finance",
            horizon = "YEARLY",
            measurementType = "FINANCIAL",
            startDateEpochDay = 100L,
            targetDateEpochDay = 465L,
            targetValue = 500000.0,
            unit = "₹"
        )
        db.goalDao().upsertGoal(goal)
        db.goalDao().upsertMilestone(MilestoneEntity("ms_1", goal.id, "First 1L", weight = 1.0))

        assertEquals(1, db.goalDao().observeAllGoals().first().size)
        assertEquals(1, db.goalDao().observeMilestonesForGoal(goal.id).first().size)

        db.goalDao().deleteGoalById(goal.id)
        assertTrue(db.goalDao().observeMilestonesForGoal(goal.id).first().isEmpty())
    }

    @Test
    fun backupEncryption_roundTripsAndRejectsWrongPassphrase() {
        val secretJson = """{"goals":[{"id":"1","title":"Private Goal"}]}"""
        val encrypted = BackupEncryptionEngine.encrypt(secretJson, "StrongPass2026!")

        assertTrue(encrypted.startsWith("APEXVISION_ENC_V1:"))
        assertFalse(encrypted.contains("Private Goal"))
        assertFalse(encrypted.contains("StrongPass2026!"))

        val decrypted = BackupEncryptionEngine.decrypt(encrypted, "StrongPass2026!")
        assertEquals(secretJson, decrypted)

        assertThrows(Exception::class.java) {
            BackupEncryptionEngine.decrypt(encrypted, "WrongPassphrase!")
        }
    }
}
