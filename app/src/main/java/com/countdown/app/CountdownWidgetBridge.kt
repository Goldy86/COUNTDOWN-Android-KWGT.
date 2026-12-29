package com.countdown.app

import android.content.Context
import android.webkit.JavascriptInterface
import android.util.Base64

class CountdownWidgetBridge(
    context: Context,
    private val onHelpRequested: () -> Unit
) {
    private val appContext = context.applicationContext

    @JavascriptInterface
    fun savePhoto(dataUrl: String) {
        try {
            val encoded = dataUrl.substringAfter("base64,", "")
            if (encoded.isBlank()) return
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            CountdownWidgetProvider.savePhoto(appContext, bytes)
        } catch (_: Exception) { }
    }

    @JavascriptInterface
    fun clearPhoto() {
        CountdownWidgetProvider.clearPhoto(appContext)
    }

    @JavascriptInterface
    fun showWidgetHelp() {
        onHelpRequested()
    }
}
