package com.weatherwall.app

import android.annotation.SuppressLint
import android.app.Presentation
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Build
import android.os.Bundle
import android.service.wallpaper.WallpaperService
import android.view.Display
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient

class WeatherWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = WebWallpaperEngine()

    inner class WebWallpaperEngine : Engine(),
        SharedPreferences.OnSharedPreferenceChangeListener {

        private var virtualDisplay: VirtualDisplay? = null
        private var presentation: WebPresentation? = null
        private var webView: WebView? = null
        private var isReceiverRegistered = false

        private val unlockReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_USER_PRESENT) {
                    val prefs = Prefs.get(applicationContext)
                    if (prefs.getBoolean(Prefs.KEY_SWITCH_ON_UNLOCK, true)) {
                        switchToNextUrl()
                    }
                }
            }
        }

        @SuppressLint("UnspecifiedRegisterReceiverFlag")
        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)

            Prefs.get(applicationContext).registerOnSharedPreferenceChangeListener(this)

            val filter = IntentFilter(Intent.ACTION_USER_PRESENT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(unlockReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(unlockReceiver, filter)
            }
            isReceiverRegistered = true
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder,
            format: Int,
            width: Int,
            height: Int
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            if (width <= 0 || height <= 0) return

            teardownDisplay()

            val displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val densityDpi = resources.displayMetrics.densityDpi

            virtualDisplay = displayManager.createVirtualDisplay(
                "WeatherWallDisplay",
                width,
                height,
                densityDpi,
                holder.surface,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY
            )

            virtualDisplay?.display?.let { display ->
                presentation = WebPresentation(applicationContext, display).apply {
                    show()
                }
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            if (visible) {
                webView?.onResume()
                webView?.resumeTimers()
            } else {
                webView?.onPause()
                webView?.pauseTimers()
            }
        }

        override fun onTouchEvent(event: MotionEvent) {
            super.onTouchEvent(event)
            if (Prefs.get(applicationContext).getBoolean(Prefs.KEY_INTERACTIVE, true)) {
                webView?.dispatchTouchEvent(event)
            }
        }

        override fun onSharedPreferenceChanged(prefs: SharedPreferences?, key: String?) {
            if (key == Prefs.KEY_URLS) {
                loadCurrentUrl()
            }
        }

        override fun onDestroy() {
            super.onDestroy()
            Prefs.get(applicationContext).unregisterOnSharedPreferenceChangeListener(this)
            if (isReceiverRegistered) {
                unregisterReceiver(unlockReceiver)
                isReceiverRegistered = false
            }
            teardownDisplay()
        }

        private fun teardownDisplay() {
            presentation?.dismiss()
            presentation = null
            webView?.destroy()
            webView = null
            virtualDisplay?.release()
            virtualDisplay = null
        }

        private fun currentUrl(): String {
            val urls = Prefs.getUrls(applicationContext)
            val prefs = Prefs.get(applicationContext)
            val idx = prefs.getInt(Prefs.KEY_INDEX, 0) % urls.size
            return urls[idx]
        }

        private fun loadCurrentUrl() {
            webView?.post {
                webView?.loadUrl(currentUrl())
            }
        }

        private fun switchToNextUrl() {
            val urls = Prefs.getUrls(applicationContext)
            if (urls.size <= 1) return
            val prefs = Prefs.get(applicationContext)
            val nextIdx = (prefs.getInt(Prefs.KEY_INDEX, 0) + 1) % urls.size
            prefs.edit().putInt(Prefs.KEY_INDEX, nextIdx).apply()
            loadCurrentUrl()
        }

        inner class WebPresentation(context: Context, display: Display) :
            Presentation(context, display) {

            @SuppressLint("SetJavaScriptEnabled")
            override fun onCreate(savedInstanceState: Bundle?) {
                super.onCreate(savedInstanceState)

                val wv = WebView(context).apply {
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (url != null && url.contains("earth.nullschool.net")) {
                                val hideUiJs = """
                                    (function() {
                                        var style = document.createElement('style');
                                        style.innerHTML = '#details, #menu, #sponsor, #notice, #earth, .card { display: none !important; }';
                                        document.head.appendChild(style);
                                        function hideBanners() {
                                            document.querySelectorAll('div, button, a').forEach(function(el) {
                                                var txt = (el.innerText || '').trim().toLowerCase();
                                                if (txt === 'earth' || txt.indexOf('get the app') !== -1) {
                                                    if (el.children.length <= 3) {
                                                        el.style.display = 'none';
                                                    }
                                                }
                                            });
                                        }
                                        hideBanners();
                                        setTimeout(hideBanners, 1500);
                                        setTimeout(hideBanners, 4000);
                                    })();
                                """.trimIndent()
                                view?.evaluateJavascript(hideUiJs, null)
                            }
                        }
                    }
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        setSupportZoom(true)
                        builtInZoomControls = true
                        displayZoomControls = false
                        mediaPlaybackRequiresUserGesture = false
                        cacheMode = WebSettings.LOAD_DEFAULT
                    }
                    loadUrl(currentUrl())
                }
                webView = wv
                setContentView(wv)
            }
        }
    }
}
