package com.mzaini30.gamesantai

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd
import java.util.Date

class AppOpenAdManager(private val appContext: Context) {

    companion object {
        const val APP_OPEN_AD_UNIT_ID = "ca-app-pub-5171594202853468/7074728436"
        private const val AD_EXPIRY_HOURS = 4L
        private const val MIN_INTERVAL_MS = 60_000L
    }

    private var appOpenAd: AppOpenAd? = null
    private var isLoadingAd = false
    var isShowingAd = false
        private set

    private var loadTime: Long = 0L
    private var lastShownTime: Long = 0L

    init {
        loadAd(appContext)
    }

    fun loadAd(context: Context) {
        if (isLoadingAd || isAdAvailable()) return
        isLoadingAd = true
        val request = AdRequest.Builder().build()
        AppOpenAd.load(
            context,
            APP_OPEN_AD_UNIT_ID,
            request,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenAd = ad
                    isLoadingAd = false
                    loadTime = Date().time
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    isLoadingAd = false
                }
            }
        )
    }

    private fun wasLoadTimeLessThanNHoursAgo(numHours: Long): Boolean {
        val dateDifference = Date().time - loadTime
        val numMilliSecondsPerHour = 3_600_000L
        return dateDifference < numMilliSecondsPerHour * numHours
    }

    private fun isAdAvailable(): Boolean {
        return appOpenAd != null && wasLoadTimeLessThanNHoursAgo(AD_EXPIRY_HOURS)
    }

    fun showAdIfAvailable(activity: Activity, onComplete: (() -> Unit)? = null) {
        if (isShowingAd) {
            onComplete?.invoke()
            return
        }
        val now = System.currentTimeMillis()
        if (lastShownTime > 0L && now - lastShownTime < MIN_INTERVAL_MS) {
            onComplete?.invoke()
            return
        }
        if (!isAdAvailable()) {
            loadAd(activity)
            onComplete?.invoke()
            return
        }

        appOpenAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                appOpenAd = null
                isShowingAd = false
                lastShownTime = System.currentTimeMillis()
                onComplete?.invoke()
                loadAd(activity)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                appOpenAd = null
                isShowingAd = false
                onComplete?.invoke()
                loadAd(activity)
            }

            override fun onAdShowedFullScreenContent() {
                isShowingAd = true
            }
        }
        isShowingAd = true
        appOpenAd?.show(activity)
    }
}
