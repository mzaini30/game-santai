package com.mzaini30.gamesantai

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebViewAssetLoader

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var bannerContainer: FrameLayout
    private lateinit var nativeAdOverlay: FrameLayout
    private lateinit var nativeAdSlot: FrameLayout
    private lateinit var adManager: AdManager

    private var backPressedAt = 0L

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        enableImmersiveMode()

        webView = findViewById(R.id.gameWebView)
        bannerContainer = findViewById(R.id.bannerAdContainer)
        nativeAdOverlay = findViewById(R.id.nativeAdOverlay)
        nativeAdSlot = findViewById(R.id.nativeAdSlot)

        findViewById<Button>(R.id.btnCloseNativeAd).setOnClickListener {
            nativeAdOverlay.visibility = View.GONE
        }

        adManager = AdManager(this)
        adManager.loadAll(bannerContainer)

        setupWebView()
        setupBackNavigation()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        webView.setBackgroundColor(Color.parseColor("#73AEB8"))
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
        }

        webView.addJavascriptInterface(WebAppInterface(), "AndroidAds")
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? {
                return assetLoader.shouldInterceptRequest(request.url)
            }
        }

        webView.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (nativeAdOverlay.visibility == View.VISIBLE) {
                    nativeAdOverlay.visibility = View.GONE
                    return
                }
                val now = System.currentTimeMillis()
                if (now - backPressedAt < 2200L) {
                    finish()
                } else {
                    backPressedAt = now
                    Toast.makeText(
                        this@MainActivity,
                        "Tekan kembali sekali lagi untuk keluar",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        })
    }

    private fun enableImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, true)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }

    private fun notifyWebReward(reason: String, amount: Int) {
        val safeReason = reason.replace("'", "")
        webView.post {
            webView.evaluateJavascript(
                "window.onAndroidAdReward && window.onAndroidAdReward('$safeReason', $amount);",
                null
            )
        }
    }

    private fun notifyWebAdInfo(message: String) {
        val safeMsg = message.replace("'", "\\'")
        webView.post {
            webView.evaluateJavascript(
                "window.onAndroidAdMessage && window.onAndroidAdMessage('$safeMsg');",
                null
            )
        }
    }

    inner class WebAppInterface {

        @JavascriptInterface
        fun isAndroidApp(): Boolean = true

        @JavascriptInterface
        fun showInterstitial() {
            runOnUiThread {
                adManager.showInterstitial(force = false)
            }
        }

        @JavascriptInterface
        fun showRewarded(reason: String) {
            runOnUiThread {
                val shown = adManager.showRewarded(
                    onRewarded = { notifyWebReward(reason, 1) },
                    onUnavailable = {
                        // Fallback to Rewarded Interstitial if standard Rewarded is still loading
                        val fallbackShown = adManager.showRewardedInterstitial(
                            onRewarded = { notifyWebReward(reason, 1) },
                            onUnavailable = {
                                notifyWebAdInfo("Iklan hadiah sedang disiapkan, coba sebentar lagi ya.")
                            }
                        )
                        if (!fallbackShown) {
                            adManager.loadRewarded()
                        }
                    }
                )
                if (!shown) {
                    adManager.loadRewarded()
                }
            }
        }

        @JavascriptInterface
        fun showRewardedInterstitial(reason: String) {
            runOnUiThread {
                val shown = adManager.showRewardedInterstitial(
                    onRewarded = { notifyWebReward(reason, 1) },
                    onUnavailable = {
                        // Fallback to Rewarded Ad if Rewarded Interstitial is still loading
                        val fallbackShown = adManager.showRewarded(
                            onRewarded = { notifyWebReward(reason, 1) },
                            onUnavailable = {
                                notifyWebAdInfo("Iklan bonus sedang dimuat, coba lagi sebentar ya.")
                            }
                        )
                        if (!fallbackShown) {
                            adManager.loadRewardedInterstitial()
                        }
                    }
                )
                if (!shown) {
                    adManager.loadRewardedInterstitial()
                }
            }
        }

        @JavascriptInterface
        fun showNativeAd() {
            runOnUiThread {
                val shown = adManager.showNativeAdOverlay(nativeAdOverlay, nativeAdSlot)
                if (!shown) {
                    adManager.loadNativeAd()
                }
            }
        }

        @JavascriptInterface
        fun showAppOpenAd() {
            runOnUiThread {
                (application as? GameSantaiApp)?.appOpenAdManager?.showAdIfAvailable(this@MainActivity)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveMode()
    }

    override fun onPause() {
        adManager.onPause()
        webView.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
        adManager.onResume()
    }

    override fun onDestroy() {
        adManager.onDestroy()
        webView.destroy()
        super.onDestroy()
    }
}
