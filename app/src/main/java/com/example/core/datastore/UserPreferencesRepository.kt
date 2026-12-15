package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AppThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.apexDataStore: DataStore<Preferences> by preferencesDataStore(name = "apex_vision_prefs")

data class UserPrefs(
    val onboardingCompleted: Boolean = false,
    val preferredName: String = "",
    val personalVision: String = "",
    val yearlyThemeWord: String = "Clarity",
    val dailyIntention: String = "",
    val selectedTheme: AppThemeId = AppThemeId.VISION_PURPLE,
    val customAccentHex: String = "#A78BFA",
    val currencySymbol: String = "₹",
    val morningTime: String = "07:00",
    val eveningTime: String = "21:00",
    val reducedMotion: Boolean = false,
    val highContrast: Boolean = false,
    val gamificationEnabled: Boolean = true,
    val privateModeHidden: Boolean = false,
    val pinHash: String = "",
    val showVisionBanner: Boolean = true,
    val showAffirmationCard: Boolean = true,
    val showTopPriorities: Boolean = true,
    val showHabitsCard: Boolean = true,
    val showQuoteCard: Boolean = true,
    val showFocusCard: Boolean = true,
    val activeGoalLimit: Int = 5
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val PREFERRED_NAME = stringPreferencesKey("preferred_name")
        val PERSONAL_VISION = stringPreferencesKey("personal_vision")
        val YEARLY_THEME_WORD = stringPreferencesKey("yearly_theme_word")
        val DAILY_INTENTION = stringPreferencesKey("daily_intention")
        val SELECTED_THEME = stringPreferencesKey("selected_theme")
        val CUSTOM_ACCENT = stringPreferencesKey("custom_accent")
        val CURRENCY = stringPreferencesKey("currency_symbol")
        val MORNING_TIME = stringPreferencesKey("morning_time")
        val EVENING_TIME = stringPreferencesKey("evening_time")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val GAMIFICATION = booleanPreferencesKey("gamification_enabled")
        val PRIVATE_HIDDEN = booleanPreferencesKey("private_hidden")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val SHOW_VISION = booleanPreferencesKey("show_vision")
        val SHOW_AFFIRMATION = booleanPreferencesKey("show_affirmation")
        val SHOW_PRIORITIES = booleanPreferencesKey("show_priorities")
        val SHOW_HABITS = booleanPreferencesKey("show_habits")
        val SHOW_QUOTE = booleanPreferencesKey("show_quote")
        val SHOW_FOCUS = booleanPreferencesKey("show_focus")
        val ACTIVE_GOAL_LIMIT = intPreferencesKey("active_goal_limit")
    }

    val prefsFlow: Flow<UserPrefs> = context.apexDataStore.data.map { p ->
        val themeName = p[Keys.SELECTED_THEME] ?: AppThemeId.VISION_PURPLE.name
        val theme = AppThemeId.entries.firstOrNull { it.name == themeName } ?: AppThemeId.VISION_PURPLE
        UserPrefs(
            onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
            preferredName = p[Keys.PREFERRED_NAME] ?: "",
            personalVision = p[Keys.PERSONAL_VISION] ?: "",
            yearlyThemeWord = p[Keys.YEARLY_THEME_WORD] ?: "Clarity",
            dailyIntention = p[Keys.DAILY_INTENTION] ?: "",
            selectedTheme = theme,
            customAccentHex = p[Keys.CUSTOM_ACCENT] ?: "#A78BFA",
            currencySymbol = p[Keys.CURRENCY] ?: "₹",
            morningTime = p[Keys.MORNING_TIME] ?: "07:00",
            eveningTime = p[Keys.EVENING_TIME] ?: "21:00",
            reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
            highContrast = p[Keys.HIGH_CONTRAST] ?: false,
            gamificationEnabled = p[Keys.GAMIFICATION] ?: true,
            privateModeHidden = p[Keys.PRIVATE_HIDDEN] ?: false,
            pinHash = p[Keys.PIN_HASH] ?: "",
            showVisionBanner = p[Keys.SHOW_VISION] ?: true,
            showAffirmationCard = p[Keys.SHOW_AFFIRMATION] ?: true,
            showTopPriorities = p[Keys.SHOW_PRIORITIES] ?: true,
            showHabitsCard = p[Keys.SHOW_HABITS] ?: true,
            showQuoteCard = p[Keys.SHOW_QUOTE] ?: true,
            showFocusCard = p[Keys.SHOW_FOCUS] ?: true,
            activeGoalLimit = p[Keys.ACTIVE_GOAL_LIMIT] ?: 5
        )
    }

    suspend fun completeOnboarding(
        name: String,
        vision: String,
        theme: AppThemeId,
        currency: String,
        morningTime: String,
        eveningTime: String
    ) {
        context.apexDataStore.edit { p ->
            p[Keys.ONBOARDING_DONE] = true
            p[Keys.PREFERRED_NAME] = name.trim()
            p[Keys.PERSONAL_VISION] = vision.trim()
            p[Keys.SELECTED_THEME] = theme.name
            p[Keys.CURRENCY] = currency
            p[Keys.MORNING_TIME] = morningTime
            p[Keys.EVENING_TIME] = eveningTime
        }
    }

    suspend fun updateVision(vision: String, yearlyWord: String) {
        context.apexDataStore.edit { p ->
            p[Keys.PERSONAL_VISION] = vision.trim()
            p[Keys.YEARLY_THEME_WORD] = yearlyWord.trim().ifBlank { "Clarity" }
        }
    }

    suspend fun updateDailyIntention(intention: String) {
        context.apexDataStore.edit { p -> p[Keys.DAILY_INTENTION] = intention.trim() }
    }

    suspend fun updateTheme(theme: AppThemeId, customAccentHex: String? = null) {
        context.apexDataStore.edit { p ->
            p[Keys.SELECTED_THEME] = theme.name
            if (customAccentHex != null) p[Keys.CUSTOM_ACCENT] = customAccentHex
        }
    }

    suspend fun updateCurrency(symbol: String) {
        context.apexDataStore.edit { p -> p[Keys.CURRENCY] = symbol }
    }

    suspend fun updateAccessibility(reducedMotion: Boolean, highContrast: Boolean, gamification: Boolean) {
        context.apexDataStore.edit { p ->
            p[Keys.REDUCED_MOTION] = reducedMotion
            p[Keys.HIGH_CONTRAST] = highContrast
            p[Keys.GAMIFICATION] = gamification
        }
    }

    suspend fun updateDashboardCards(
        vision: Boolean,
        affirmation: Boolean,
        priorities: Boolean,
        habits: Boolean,
        quote: Boolean,
        focus: Boolean
    ) {
        context.apexDataStore.edit { p ->
            p[Keys.SHOW_VISION] = vision
            p[Keys.SHOW_AFFIRMATION] = affirmation
            p[Keys.SHOW_PRIORITIES] = priorities
            p[Keys.SHOW_HABITS] = habits
            p[Keys.SHOW_QUOTE] = quote
            p[Keys.SHOW_FOCUS] = focus
        }
    }

    suspend fun setPrivateModeHidden(hidden: Boolean) {
        context.apexDataStore.edit { p -> p[Keys.PRIVATE_HIDDEN] = hidden }
    }

    suspend fun setPin(rawPin: String) {
        val hash = if (rawPin.isBlank()) "" else sha256(rawPin)
        context.apexDataStore.edit { p -> p[Keys.PIN_HASH] = hash }
    }

    fun verifyPin(rawPin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return true
        return sha256(rawPin) == storedHash
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(("apex_salt_v1:$input").toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
