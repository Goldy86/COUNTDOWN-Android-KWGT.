package com.countdown.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Native Android home-screen widget. It displays the latest event synced by COUNTDOWN. */
class CountdownWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateOne(context, manager, it) }
    }

    companion object {
        private const val PREFS = "countdown_widget_state"
        private const val KEY_TITLE = "event_title"
        private const val KEY_DATE = "event_date"
        private const val KEY_TIMESTAMP = "event_timestamp"
        private const val KEY_HAS_EVENT = "has_event"

        fun saveAndRefresh(context: Context, title: String, date: String, timestamp: Long, hasEvent: Boolean) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_TITLE, title)
                .putString(KEY_DATE, date)
                .putLong(KEY_TIMESTAMP, timestamp)
                .putBoolean(KEY_HAS_EVENT, hasEvent)
                .apply()
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, CountdownWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) ids.forEach { updateOne(context, manager, it) }
        }

        private fun updateOne(context: Context, manager: AppWidgetManager, id: Int) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val views = RemoteViews(context.packageName, R.layout.countdown_widget)
            val hasEvent = prefs.getBoolean(KEY_HAS_EVENT, false)
            val title = prefs.getString(KEY_TITLE, "")?.takeIf { it.isNotBlank() } ?: "Нет событий"
            val timestamp = prefs.getLong(KEY_TIMESTAMP, 0L)
            views.setTextViewText(R.id.widget_title, title)

            if (hasEvent && timestamp > System.currentTimeMillis() / 1000L) {
                val date = Date(timestamp * 1000L)
                val dateText = SimpleDateFormat("d MMM yyyy · HH:mm", Locale.getDefault()).format(date)
                views.setTextViewText(R.id.widget_date, dateText)
                val remaining = timestamp * 1000L - System.currentTimeMillis()
                val base = SystemClock.elapsedRealtime() + remaining
                views.setViewVisibility(R.id.widget_countdown, View.VISIBLE)
                views.setChronometer(R.id.widget_countdown, base, null, true)
                if (android.os.Build.VERSION.SDK_INT >= 24) views.setChronometerCountDown(R.id.widget_countdown, true)
            } else {
                views.setTextViewText(R.id.widget_date, if (hasEvent) "Событие уже наступило" else "Открой COUNTDOWN и добавь событие")
                views.setViewVisibility(R.id.widget_countdown, View.GONE)
            }

            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            if (launch != null) {
                val pending = PendingIntent.getActivity(
                    context, 0, launch,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_root, pending)
            }
            manager.updateAppWidget(id, views)
        }
    }
}
