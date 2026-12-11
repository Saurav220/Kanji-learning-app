package com.kanjiforge.app.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.kanjiforge.app.domain.StudyPreferences
import java.time.Instant
import java.time.ZoneId

object StudyReminderScheduler {
    private const val REQUEST_CODE = 4011

    fun nextReminderTriggerMillis(
        nowMillis: Long,
        hour: Int,
        minute: Int,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zone)
        var target = nowZoned.toLocalDate().atTime(safeHour, safeMinute).atZone(zone)
        if (!target.toInstant().toEpochMilli().let { it > nowMillis }) {
            target = target.plusDays(1)
        }
        return target.toInstant().toEpochMilli()
    }

    fun sync(
        context: Context,
        preferences: StudyPreferences,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(context)
        if (!preferences.reminderEnabled || preferences.vacationMode) {
            alarmManager.cancel(pendingIntent)
            return
        }
        val triggerAt = nextReminderTriggerMillis(
            nowMillis = nowMillis,
            hour = preferences.reminderHour,
            minute = preferences.reminderMinute,
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, StudyReminderReceiver::class.java).apply {
            action = StudyReminderReceiver.ACTION_REMIND
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
