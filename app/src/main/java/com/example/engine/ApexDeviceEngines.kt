package com.example.engine

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.database.ApexVisionDatabase
import com.example.core.database.ReminderRuleEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/**
 * Native Android TextToSpeech player for Affirmations & Guided Manifestation audio.
 * Supports English, Hindi, and Marathi voice locales with adjustable pace and clean release.
 */
class AffirmationTtsPlayer(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _speechRate = MutableStateFlow(0.92f)
    val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private val _selectedLocaleTag = MutableStateFlow("en-US")
    val selectedLocaleTag: StateFlow<String> = _selectedLocaleTag.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isReady = true
            tts?.language = Locale.forLanguageTag(_selectedLocaleTag.value)
            tts?.setSpeechRate(_speechRate.value)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }
            })
        }
    }

    fun setRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 1.5f)
        _speechRate.value = clamped
        tts?.setSpeechRate(clamped)
    }

    fun setLocale(tag: String) {
        _selectedLocaleTag.value = tag
        if (isReady) {
            tts?.language = Locale.forLanguageTag(tag)
        }
    }

    fun speak(text: String) {
        if (!isReady || text.isBlank()) return
        tts?.setSpeechRate(_speechRate.value)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun speakPlaylist(items: List<String>) {
        if (!isReady || items.isEmpty()) return
        tts?.setSpeechRate(_speechRate.value)
        items.forEachIndexed { index, text ->
            val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(text, mode, null, "playlist_$index")
            tts?.playSilentUtterance(1400L, TextToSpeech.QUEUE_ADD, "pause_$index")
        }
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}

object ReminderScheduler {
    const val CHANNEL_ID = "apex_vision_reminders"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_ID = "extra_id"
    const val EXTRA_PRIVATE = "extra_private"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Apex Vision Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Goal milestones, daily manifestation, and habit reminders."
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun scheduleReminder(context: Context, rule: ReminderRuleEntity) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_ID, rule.id)
            putExtra(EXTRA_TITLE, rule.title)
            putExtra(EXTRA_BODY, rule.body)
            putExtra(EXTRA_PRIVATE, rule.isPrivate)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            rule.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!rule.isEnabled) {
            alarmManager.cancel(pending)
            return
        }

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, rule.hour.coerceIn(0, 23))
            set(Calendar.MINUTE, rule.minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        // Uses battery-friendly inexact repeating schedule to respect Android OS restrictions without requiring exact alarm exemption.
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pending
        )
    }

    fun cancelReminder(context: Context, ruleId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            ruleId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
    }

    fun showImmediatePreviewNotification(context: Context, title: String, body: String, isPrivate: Boolean) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPending = PendingIntent.getActivity(
            context,
            1001,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val safeTitle = if (isPrivate) "Apex Vision Reminder" else title
        val safeBody = if (isPrivate) "Open Apex Vision to view your private reminder." else body

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(safeTitle)
            .setContentText(safeBody)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(
                if (isPrivate) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC
            )
            .setAutoCancel(true)
            .setContentIntent(tapPending)
            .build()

        NotificationManagerCompat.from(context).notify((title.hashCode() and 0x7FFFFFFF), notification)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Apex Vision"
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "Take one intentional step toward your goals today."
        val isPrivate = intent.getBooleanExtra(ReminderScheduler.EXTRA_PRIVATE, false)
        ReminderScheduler.showImmediatePreviewNotification(context, title, body, isPrivate)
    }
}

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = ApexVisionDatabase.getInstance(context)
                val enabled = db.journalAndGrowthDao().getEnabledRemindersSnapshot()
                enabled.forEach { ReminderScheduler.scheduleReminder(context, it) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
