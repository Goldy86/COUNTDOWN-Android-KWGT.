package com.countdown.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.os.Bundle
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.webkit.WebViewAssetLoader

class MainActivity : ComponentActivity() {
    private lateinit var webView: WebView
    private lateinit var kwgtSync: CountdownKwgtSync
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var fullscreenView: View? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
    private var originalSystemUiVisibility = 0
    private var originalWindowFlags = 0

    private val imagePicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val callback = filePathCallback
        filePathCallback = null
        if (callback != null) {
            val uris = if (result.resultCode == Activity.RESULT_OK) {
                WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
            } else null
            callback.onReceiveValue(uris)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        webView.addJavascriptInterface(CountdownWidgetBridge(this) { runOnUiThread { showWidgetHelp() } }, "CountdownWidgetBridge")
        setContentView(webView)

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = false
            allowContentAccess = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
                assetLoader.shouldInterceptRequest(request.url)

            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                kwgtSync.start()
                view.evaluateJavascript(WIDGET_HELP_BUTTON_JS, null)
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                if (fullscreenView != null) {
                    callback.onCustomViewHidden()
                    return
                }
                fullscreenView = view
                fullscreenCallback = callback
                val decor = window.decorView as ViewGroup
                originalSystemUiVisibility = decor.systemUiVisibility
                originalWindowFlags = window.attributes.flags
                webView.visibility = View.GONE
                decor.addView(view, ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                ))
                window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
                decor.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    )
            }

            override fun onHideCustomView() {
                val view = fullscreenView ?: return
                val decor = window.decorView as ViewGroup
                decor.removeView(view)
                fullscreenView = null
                webView.visibility = View.VISIBLE
                decor.systemUiVisibility = originalSystemUiVisibility
                window.attributes = window.attributes.apply { flags = originalWindowFlags }
                fullscreenCallback?.onCustomViewHidden()
                fullscreenCallback = null
            }

            override fun onShowFileChooser(
                view: WebView,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams
            ): Boolean {
                this@MainActivity.filePathCallback?.onReceiveValue(null)
                this@MainActivity.filePathCallback = filePathCallback
                return try {
                    val intent = fileChooserParams.createIntent().apply {
                        type = "image/*"
                        action = Intent.ACTION_GET_CONTENT
                        addCategory(Intent.CATEGORY_OPENABLE)
                    }
                    imagePicker.launch(Intent.createChooser(intent, "Выбрать фотографию"))
                    true
                } catch (_: Exception) {
                    this@MainActivity.filePathCallback = null
                    filePathCallback.onReceiveValue(null)
                    false
                }
            }
        }

        kwgtSync = CountdownKwgtSync(this, webView)
        webView.loadUrl("https://appassets.androidplatform.net/assets/index.html")
    }


    private fun showWidgetHelp() {
        val brands = arrayOf("Huawei", "HONOR", "Google Pixel", "Samsung", "Xiaomi и другие Android")
        val instructions = arrayOf(
            "1. Открой главный экран.\n2. Удерживай палец на пустом месте или сведи два пальца.\n3. Выбери «Виджеты».\n4. Найди COUNTDOWN.\n5. Удерживай нужный размер и перетащи на экран.",
            "1. На главном экране удерживай пустое место.\n2. Нажми «Виджеты».\n3. Найди COUNTDOWN.\n4. Перетащи виджет на рабочий стол.\n5. При необходимости измени его размер.",
            "1. Удерживай пустое место на главном экране.\n2. Нажми «Виджеты».\n3. Найди COUNTDOWN в списке приложений.\n4. Удерживай виджет и перетащи его на экран.",
            "1. Удерживай пустое место на главном экране.\n2. Нажми «Виджеты».\n3. Найди COUNTDOWN.\n4. Выбери виджет и нажми «Добавить» или перетащи его на экран.",
            "1. Удерживай пустое место на главном экране или сведи два пальца.\n2. Открой раздел «Виджеты».\n3. Найди COUNTDOWN.\n4. Перетащи виджет на рабочий стол."
        )
        AlertDialog.Builder(this)
            .setTitle("Как добавить виджет")
            .setItems(brands) { _, which ->
                AlertDialog.Builder(this)
                    .setTitle("COUNTDOWN · ${brands[which]}")
                    .setMessage(instructions[which] + "\n\nЕсли COUNTDOWN не отображается в списке, проверь, что установлена последняя версия приложения.")
                    .setPositiveButton("Понятно", null)
                    .show()
            }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private companion object {
        val WIDGET_HELP_BUTTON_JS = """
            (function () {
              if (document.getElementById('countdown-widget-help')) return;
              var button = document.createElement('button');
              button.id = 'countdown-widget-help';
              button.type = 'button';
              button.textContent = '＋ Добавить виджет';
              button.setAttribute('aria-label', 'Инструкция по добавлению виджета COUNTDOWN');
              var style = document.createElement('style');
              style.id = 'countdown-widget-help-style';
              style.textContent = 'body{padding-bottom:calc(88px + env(safe-area-inset-bottom))!important}#countdown-widget-help{position:fixed;left:50%;right:auto;bottom:calc(12px + env(safe-area-inset-bottom));transform:translateX(-50%);z-index:2147483647;width:min(320px,calc(100% - 32px));box-sizing:border-box;text-align:center;border:1px solid #6f5bb3;border-radius:16px;padding:14px 18px;background:#171329;color:#eee9ff;font:700 15px system-ui;box-shadow:0 6px 24px #0007}body:has(:fullscreen) #countdown-widget-help{display:none}';
              document.head.appendChild(style);
              button.style.cssText = '';
              button.addEventListener('click', function () {
                if (window.CountdownWidgetBridge) window.CountdownWidgetBridge.showWidgetHelp();
              });
              document.body.appendChild(button);
            })();
        """.trimIndent()
    }

    override fun onDestroy() {
        if (fullscreenView != null) webView.webChromeClient?.onHideCustomView()
        if (::kwgtSync.isInitialized) kwgtSync.stop()
        filePathCallback?.onReceiveValue(null)
        filePathCallback = null
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.destroy()
        }
        super.onDestroy()
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (fullscreenView != null) {
            webView.webChromeClient?.onHideCustomView()
        } else if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
