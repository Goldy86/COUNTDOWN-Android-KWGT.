package com.countdown.app

import android.content.Context
import android.webkit.JavascriptInterface

class CountdownWidgetBridge(
    context: Context,
    private val onHelpRequested: () -> Unit
) {
    private val appContext = context.applicationContext

    @JavascriptInterface
    fun showWidgetHelp() {
        onHelpRequested()
    }
}
