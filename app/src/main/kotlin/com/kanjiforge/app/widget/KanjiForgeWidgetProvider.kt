package com.kanjiforge.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.kanjiforge.app.MainActivity
import com.kanjiforge.app.R
import com.kanjiforge.app.data.user.AppDatabase
import com.kanjiforge.app.ui.navigation.LaunchTargets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class KanjiForgeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val now = System.currentTimeMillis()
                val zone = ZoneId.systemDefault()
                val localStart = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
                val dao = AppDatabase.get(appContext).studyDao()
                val dueKanji = dao.countDueReviews("kanji", now)
                val dueWords = dao.countDueReviews("word", now)
                val reviewedToday = dao.countReviewedSince(localStart)

                for (widgetId in appWidgetIds) {
                    val views = buildViews(appContext, dueKanji, dueWords, reviewedToday)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, KanjiForgeWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val intent = Intent(appContext, KanjiForgeWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            appContext.sendBroadcast(intent)
        }

        private fun buildViews(
            context: Context,
            dueKanji: Int,
            dueWords: Int,
            reviewedToday: Int,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_kanjiforge)
            val totalDue = dueKanji + dueWords
            views.setTextViewText(R.id.widget_due_count, totalDue.toString())
            views.setTextViewText(
                R.id.widget_due_detail,
                "$dueKanji kanji · $dueWords words due",
            )
            views.setTextViewText(
                R.id.widget_reviewed_today,
                "$reviewedToday reviewed today",
            )
            val openIntent = Intent(context, MainActivity::class.java).apply {
                action = LaunchTargets.ACTION_DAILY_REVIEW
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                101,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            val wordsIntent = Intent(context, MainActivity::class.java).apply {
                action = LaunchTargets.ACTION_DUE_WORDS
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val wordsPendingIntent = PendingIntent.getActivity(
                context,
                102,
                wordsIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_words_action, wordsPendingIntent)
            return views
        }
    }
}
