package com.countdown.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class CountdownWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateOne(context, manager, it) }
    }

    companion object {
        private const val PREFS = "countdown_widget_state"
        private const val KEY_TITLE = "event_title"
        private const val KEY_TIMESTAMP = "event_timestamp"
        private const val KEY_HAS_EVENT = "has_event"
        private const val PHOTO_FILE = "countdown_widget_background.jpg"

        fun saveAndRefresh(context: Context, title: String, timestamp: Long, hasEvent: Boolean) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_TITLE, title)
                .putLong(KEY_TIMESTAMP, timestamp)
                .putBoolean(KEY_HAS_EVENT, hasEvent)
                .apply()
            refreshAll(context)
        }

        fun savePhoto(context: Context, bytes: ByteArray) {
            try {
                context.openFileOutput(PHOTO_FILE, Context.MODE_PRIVATE).use { it.write(bytes) }
            } catch (_: Exception) { }
            refreshAll(context)
        }

        fun clearPhoto(context: Context) {
            context.deleteFile(PHOTO_FILE)
            refreshAll(context)
        }

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CountdownWidgetProvider::class.java))
            ids.forEach { updateOne(context, manager, it) }
        }

        private fun roundedDarkBitmap(source: Bitmap, radius: Float): Bitmap {
            val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val scale = maxOf(
                source.width.toFloat() / output.width,
                source.height.toFloat() / output.height
            )
            val matrix = Matrix().apply { setScale(scale, scale) }
            shader.setLocalMatrix(matrix)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.shader = shader
                alpha = 150
            }
            canvas.drawRoundRect(
                RectF(0f, 0f, output.width.toFloat(), output.height.toFloat()),
                radius, radius, paint
            )
            return output
        }

        private fun updateOne(context: Context, manager: AppWidgetManager, id: Int) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val views = RemoteViews(context.packageName, R.layout.countdown_widget)
            val hasEvent = prefs.getBoolean(KEY_HAS_EVENT, false)
            val title = prefs.getString(KEY_TITLE, "")?.takeIf { it.isNotBlank() } ?: "Нет событий"
            val timestamp = prefs.getLong(KEY_TIMESTAMP, 0L)
            views.setTextViewText(R.id.widget_title, title)

            val photo = context.getFileStreamPath(PHOTO_FILE)
            if (photo.exists()) {
                BitmapFactory.decodeFile(photo.absolutePath)?.let {
                    val rounded = roundedDarkBitmap(it, 64f)
                    views.setImageViewBitmap(R.id.widget_photo, rounded)
                    if (rounded !== it) it.recycle()
                }
            } else {
                views.setImageViewResource(R.id.widget_photo, R.drawable.countdown_widget_placeholder)
            }

            val remaining = timestamp - System.currentTimeMillis() / 1000L
            if (hasEvent && remaining > 0L) {
                val days = TimeUnit.SECONDS.toDays(remaining)
                val hours = TimeUnit.SECONDS.toHours(remaining) % 24
                val minutes = TimeUnit.SECONDS.toMinutes(remaining) % 60
                views.setTextViewText(R.id.widget_days, days.toString())
                views.setTextViewText(R.id.widget_hours, "%02d".format(hours))
                views.setTextViewText(R.id.widget_minutes, "%02d".format(minutes))
                views.setTextViewText(
                    R.id.widget_date,
                    SimpleDateFormat("d MMMM yyyy 'г. в' HH:mm", Locale("ru")).format(Date(timestamp * 1000L))
                )
                val chronometerBase = SystemClock.elapsedRealtime() + remaining * 1000L
                views.setChronometer(R.id.widget_seconds_chrono, chronometerBase, "%s", true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    views.setChronometerCountDown(R.id.widget_seconds_chrono, true)
                }
            } else {
                views.setTextViewText(
                    R.id.widget_date,
                    if (hasEvent) "Событие уже наступило" else "Добавь событие в COUNTDOWN"
                )
                views.setTextViewText(R.id.widget_days, "0")
                views.setTextViewText(R.id.widget_hours, "00")
                views.setTextViewText(R.id.widget_minutes, "00")
                views.setChronometer(R.id.widget_seconds_chrono, SystemClock.elapsedRealtime(), "%s", false)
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
