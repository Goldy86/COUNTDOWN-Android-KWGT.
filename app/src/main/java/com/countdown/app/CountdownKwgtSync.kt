package com.countdown.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import org.json.JSONObject

/**
 * Reads COUNTDOWN's existing localStorage from its WebView and forwards the
 * nearest future event to KWGT using Kustom's documented SEND_VAR broadcast.
 * No HTML or photo-storage code needs to be changed.
 */
class CountdownKwgtSync(
    context: Context,
    private val webView: WebView
) {
    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var lastPayload: String? = null
    private var evaluationInFlight = false

    private val poller = object : Runnable {
        override fun run() {
            if (!running) return
            syncOnce()
            handler.postDelayed(this, POLL_INTERVAL_MS)
        }
    }

    /** Call from WebViewClient.onPageFinished, after the page has loaded. */
    fun start() {
        if (running) return
        running = true
        handler.removeCallbacks(poller)
        poller.run()
    }

    /** Call from Activity.onDestroy. */
    fun stop() {
        running = false
        handler.removeCallbacks(poller)
    }

    /** May also be called after an explicit event save for a faster update. */
    fun syncNow() {
        if (Looper.myLooper() == Looper.getMainLooper()) syncOnce()
        else handler.post { syncOnce() }
    }

    private fun syncOnce() {
        if (!running || evaluationInFlight) return
        evaluationInFlight = true
        webView.evaluateJavascript(READ_COUNTDOWN_STATE_JS) { result ->
            evaluationInFlight = false
            if (result.isNullOrBlank() || result == "null") return@evaluateJavascript
            try {
                val payload = JSONObject(result)
                val serialized = payload.toString()
                if (serialized != lastPayload) {
                    sendToKwgt(payload)
                    lastPayload = serialized
                } else {
                    // Refresh the four visible number tiles while COUNTDOWN is open.
                    CountdownWidgetProvider.refreshAll(appContext)
                }
            } catch (_: Exception) {
                // A temporary page-load/JSON issue must not affect COUNTDOWN.
            }
        }
    }

    private fun sendToKwgt(data: JSONObject) {
        val names = arrayOf(
            "event_title",
            "event_date",
            "event_timestamp",
            "event_color",
            "has_event"
        )
        val values = arrayOf(
            data.optString("event_title", ""),
            data.optString("event_date", ""),
            data.optString("event_timestamp", "0"),
            data.optString("event_color", "#a78bfa"),
            data.optString("has_event", "0")
        )
        val intent = android.content.Intent(ACTION_SEND_VAR).apply {
            putExtra(EXTRA_EXT_NAME, "countdown")
            putExtra(EXTRA_VAR_NAME_ARRAY, names)
            putExtra(EXTRA_VAR_VALUE_ARRAY, values)
        }
        appContext.sendBroadcast(intent)
        val timestamp = data.optString("event_timestamp", "0").toLongOrNull() ?: 0L
        CountdownWidgetProvider.saveAndRefresh(
            appContext,
            data.optString("event_title", ""),
            timestamp,
            data.optString("has_event", "0") == "1"
        )
    }

    private companion object {
        const val POLL_INTERVAL_MS = 1_000L
        const val ACTION_SEND_VAR = "org.kustom.action.SEND_VAR"
        const val EXTRA_EXT_NAME = "org.kustom.action.EXT_NAME"
        const val EXTRA_VAR_NAME_ARRAY = "org.kustom.action.VAR_NAME_ARRAY"
        const val EXTRA_VAR_VALUE_ARRAY = "org.kustom.action.VAR_VALUE_ARRAY"

        // These are the actual keys and event fields used by the supplied HTML.

        val READ_COUNTDOWN_STATE_JS = """
            (function () {
              var raw = localStorage.getItem('countdown-events-v1') || '[]';
              var events;
              try { events = JSON.parse(raw); } catch (_) { events = []; }
              var now = Date.now();
              var selectedId = localStorage.getItem('countdown-primary-event-v1') || '';
              var upcoming = Array.isArray(events)
                ? (events.find(function (e) {
                    return e && e.id === selectedId && e.date && Number.isFinite(new Date(e.date).getTime()) && new Date(e.date).getTime() > now;
                  }) || events.filter(function (e) {
                    return e && e.date && Number.isFinite(new Date(e.date).getTime()) && new Date(e.date).getTime() > now;
                  }).sort(function (a, b) { return new Date(a.date) - new Date(b.date); })[0])
                : null;
              var date = upcoming ? new Date(upcoming.date) : null;
              return {
                event_title: upcoming ? String(upcoming.title || '') : '',
                event_date: date ? date.toISOString() : '',
                event_timestamp: date ? String(Math.floor(date.getTime() / 1000)) : '0',
                event_color: localStorage.getItem('countdown-theme-v1') || '#a78bfa',
                has_event: upcoming ? '1' : '0'
              };
            })();
        """.trimIndent()
    }
}
