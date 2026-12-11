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
                    if (totalDue > 0) {
                        postNotification(appContext, dueKanji, dueWords)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postNotification(context: Context, dueKanji: Int, dueWords: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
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

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val parts = buildList {
            if (dueKanji > 0) add("$dueKanji kanji")
            if (dueWords > 0) add("$dueWords words")
        }.joinToString(" and ")

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("KanjiForge reviews ready")
            .setContentText("You have $parts due for review today.")
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val ACTION_REMIND = "com.kanjiforge.app.action.DAILY_REMINDER"
        private const val CHANNEL_ID = "kanjiforge_reminders"
        private const val NOTIFICATION_ID = 4012
    }
}
