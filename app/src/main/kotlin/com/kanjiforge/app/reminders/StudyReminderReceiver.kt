package com.kanjiforge.app.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.kanjiforge.app.KanjiForgeApplication
import com.kanjiforge.app.MainActivity
import com.kanjiforge.app.R
import com.kanjiforge.app.data.user.AppDatabase
import com.kanjiforge.app.domain.StudyPreferences
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != ACTION_REMIND && action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = (appContext as? KanjiForgeApplication)?.container ?: return@launch
                val prefs = container.studyStore.preferences.first()
                StudyReminderScheduler.sync(appContext, prefs)

                if (action == ACTION_REMIND && prefs.reminderEnabled) {
                    val now = System.currentTimeMillis()
                    val dao = AppDatabase.get(appContext).studyDao()
                    val dueKanji = dao.countDueReviews("kanji", now)
                    val dueWords = dao.countDueReviews("word", now)
                    val totalDue = dueKanji + dueWords
                    if (totalDue > 0 && shouldSendReminder(dao, prefs, now)) {
                        postReminderNotification(
                            context = appContext,
                            dueKanji = dueKanji,
                            dueWords = dueWords,
                            customMessage = prefs.reminderCustomMessage,
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun shouldSendReminder(
        dao: com.kanjiforge.app.data.user.StudyDao,
        prefs: StudyPreferences,
        now: Long,
    ): Boolean {
        if (!prefs.reminderRequireStreak && !prefs.reminderUseStudyTarget) return true
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val sessions = dao.allSessions()
        if (prefs.reminderRequireStreak) {
            val yesterday = today.minusDays(1)
            val hasRecentActivity = sessions.any { s ->
                val d = Instant.ofEpochMilli(s.finishedAt).atZone(zone).toLocalDate()
                d == today || d == yesterday
            } || dao.allReviews().any { r ->
                val d = Instant.ofEpochMilli(r.lastReviewedAt).atZone(zone).toLocalDate()
                d == today || d == yesterday
            }
            if (!hasRecentActivity) return false
        }
        if (prefs.reminderUseStudyTarget) {
            val todayMillis = sessions
                .filter { s -> Instant.ofEpochMilli(s.finishedAt).atZone(zone).toLocalDate() == today }
                .sumOf { s -> (s.finishedAt - s.startedAt).coerceAtLeast(0L) }
            val targetMillis = prefs.dailyTargetMinutes.coerceAtLeast(1) * 60_000L
            if (todayMillis >= targetMillis) return false
        }
        return true
    }

    companion object {
        const val ACTION_REMIND = "com.kanjiforge.app.action.DAILY_REMINDER"
        private const val CHANNEL_ID = "kanjiforge_reminders"
        private const val NOTIFICATION_ID = 4012
        private const val TARGET_NOTIFICATION_ID = 4013

        fun postReminderNotification(
            context: Context,
            dueKanji: Int,
            dueWords: Int,
            customMessage: String = "",
        ): Boolean {
            if (!hasNotificationPermission(context)) return false
            val manager = ensureChannel(context) ?: return false
            val parts = buildList {
                if (dueKanji > 0) add("$dueKanji kanji")
                if (dueWords > 0) add("$dueWords words")
            }.joinToString(" and ").ifBlank { "items" }
            val totalDue = dueKanji + dueWords
            val body = customMessage
                .takeIf { it.isNotBlank() }
                ?.replace("{due}", totalDue.toString())
                ?: "You have $parts due for review today."
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("KanjiForge reviews ready")
                .setContentText(body)
                .setContentIntent(buildOpenIntent(context))
                .setAutoCancel(true)
                .build()
            manager.notify(NOTIFICATION_ID, notification)
            return true
        }

        fun sendTestNotification(context: Context, prefs: StudyPreferences): Boolean {
            if (!hasNotificationPermission(context)) return false
            val manager = ensureChannel(context) ?: return false
            val body = prefs.reminderCustomMessage
                .takeIf { it.isNotBlank() }
                ?.replace("{due}", "12")
                ?: "Time to study! Your KanjiForge daily reminders are working."
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("KanjiForge test reminder")
                .setContentText(body)
                .setContentIntent(buildOpenIntent(context))
                .setAutoCancel(true)
                .build()
            manager.notify(NOTIFICATION_ID, notification)
            return true
        }

        fun postTargetReachedNotification(context: Context, targetMinutes: Int): Boolean {
            if (!hasNotificationPermission(context)) return false
            val manager = ensureChannel(context) ?: return false
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Daily study target reached!")
                .setContentText("You completed your $targetMinutes min KanjiForge study goal today.")
                .setContentIntent(buildOpenIntent(context))
                .setAutoCancel(true)
                .build()
            manager.notify(TARGET_NOTIFICATION_ID, notification)
            return true
        }

        private fun hasNotificationPermission(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }

        private fun ensureChannel(context: Context): NotificationManager? {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Daily study reminders",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Offline reminder when kanji or word reviews are due."
                }
                manager.createNotificationChannel(channel)
            }
            return manager
        }

        private fun buildOpenIntent(context: Context): PendingIntent {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
