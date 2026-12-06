package com.mzaini30.gamesantai

import android.app.Activity
import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.view.WindowMetrics
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback

class AdManager(private val activity: Activity) {

    companion object {
        const val BANNER_AD_UNIT_ID = "ca-app-pub-5171594202853468/7126699326"
        const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-5171594202853468/3299134957"
        const val REWARDED_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-5171594202853468/4308964291"
        const val REWARDED_AD_UNIT_ID = "ca-app-pub-5171594202853468/2477007871"
        const val NATIVE_ADVANCED_AD_UNIT_ID = "ca-app-pub-5171594202853468/5406423549"

        private const val INTERSTITIAL_COOLDOWN_MS = 75_000L
    }

    private var bannerAdView: AdView? = null
    private var interstitialAd: InterstitialAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var nativeAd: NativeAd? = null

    private var lastInterstitialShownAt = 0L

    fun loadAll(bannerContainer: FrameLayout) {
        loadBanner(bannerContainer)
        loadInterstitial()
        loadRewardedInterstitial()
        loadRewarded()
        loadNativeAd()
    }

    private fun getAdaptiveBannerSize(): AdSize {
        val density = activity.resources.displayMetrics.density
        val adWidthPixels = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics: WindowMetrics = activity.windowManager.currentWindowMetrics
            metrics.bounds.width().toFloat()
        } else {
            activity.resources.displayMetrics.widthPixels.toFloat()
        }
        val adWidth = (adWidthPixels / density).toInt().coerceAtLeast(320)
        return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, adWidth)
    }

    fun loadBanner(container: FrameLayout) {
        bannerAdView?.destroy()
        val adView = AdView(activity).apply {
            adUnitId = BANNER_AD_UNIT_ID
            setAdSize(getAdaptiveBannerSize())
        }
        container.removeAllViews()
        container.addView(adView)
        bannerAdView = adView
        adView.loadAd(AdRequest.Builder().build())
    }

    fun loadInterstitial() {
        if (interstitialAd != null) return
        InterstitialAd.load(
            activity,
            INTERSTITIAL_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                }
            }
        )
    }

    fun showInterstitial(force: Boolean = false, onClosed: (() -> Unit)? = null): Boolean {
        val now = System.currentTimeMillis()
        if (!force && lastInterstitialShownAt > 0L && now - lastInterstitialShownAt < INTERSTITIAL_COOLDOWN_MS) {
            onClosed?.invoke()
            return false
        }
        val ad = interstitialAd
        if (ad == null) {
            loadInterstitial()
            onClosed?.invoke()
            return false
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                lastInterstitialShownAt = System.currentTimeMillis()
                loadInterstitial()
                onClosed?.invoke()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                loadInterstitial()
                onClosed?.invoke()
            }
        }
        ad.show(activity)
        return true
    }

    fun loadRewardedInterstitial() {
        if (rewardedInterstitialAd != null) return
        RewardedInterstitialAd.load(
            activity,
            REWARDED_INTERSTITIAL_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : RewardedInterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedInterstitialAd) {
                    rewardedInterstitialAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedInterstitialAd = null
                }
            }
        )
    }

    fun showRewardedInterstitial(onRewarded: () -> Unit, onUnavailable: () -> Unit): Boolean {
        val ad = rewardedInterstitialAd
        if (ad == null) {
            loadRewardedInterstitial()
            onUnavailable()
            return false
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedInterstitialAd = null
                loadRewardedInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedInterstitialAd = null
                loadRewardedInterstitial()
                onUnavailable()
            }
        }
        ad.show(activity) { _ ->
            onRewarded()
        }
        return true
    }

    fun loadRewarded() {
        if (rewardedAd != null) return
        RewardedAd.load(
            activity,
            REWARDED_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                }
            }
        )
    }

    fun showRewarded(onRewarded: () -> Unit, onUnavailable: () -> Unit): Boolean {
        val ad = rewardedAd
        if (ad == null) {
            loadRewarded()
            onUnavailable()
            return false
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                loadRewarded()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                loadRewarded()
                onUnavailable()
            }
        }
        ad.show(activity) { _ ->
            onRewarded()
        }
        return true
    }

    fun loadNativeAd() {
        val loader = AdLoader.Builder(activity, NATIVE_ADVANCED_AD_UNIT_ID)
            .forNativeAd { ad ->
                if (activity.isDestroyed || activity.isFinishing) {
                    ad.destroy()
                    return@forNativeAd
                }
                nativeAd?.destroy()
                nativeAd = ad
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    // Will retry on next request
                }
            })
            .withNativeAdOptions(NativeAdOptions.Builder().build())
            .build()
        loader.loadAd(AdRequest.Builder().build())
    }

    fun showNativeAdOverlay(overlay: View, slot: FrameLayout): Boolean {
        val ad = nativeAd
        if (ad == null) {
            loadNativeAd()
            return false
        }
        val adView = LayoutInflater.from(activity)
            .inflate(R.layout.view_native_ad, slot, false) as NativeAdView
        populateNativeAdView(ad, adView)
        slot.removeAllViews()
        slot.addView(adView)
        overlay.visibility = View.VISIBLE
        // Preload fresh native ad for next display
        nativeAd = null
        loadNativeAd()
        return true
    }

    private fun populateNativeAdView(ad: NativeAd, adView: NativeAdView) {
        val headlineView = adView.findViewById<TextView>(R.id.ad_headline)
        val advertiserView = adView.findViewById<TextView>(R.id.ad_advertiser)
        val bodyView = adView.findViewById<TextView>(R.id.ad_body)
        val ctaView = adView.findViewById<Button>(R.id.ad_call_to_action)
        val iconView = adView.findViewById<ImageView>(R.id.ad_app_icon)
        val mediaView = adView.findViewById<MediaView>(R.id.ad_media)

        adView.headlineView = headlineView
        adView.advertiserView = advertiserView
        adView.bodyView = bodyView
        adView.callToActionView = ctaView
        adView.iconView = iconView
        adView.mediaView = mediaView

        headlineView.text = ad.headline
        mediaView.mediaContent = ad.mediaContent

        if (ad.body.isNullOrBlank()) {
            bodyView.visibility = View.GONE
        } else {
            bodyView.visibility = View.VISIBLE
            bodyView.text = ad.body
        }

        if (ad.advertiser.isNullOrBlank()) {
            advertiserView.visibility = View.GONE
        } else {
            advertiserView.visibility = View.VISIBLE
            advertiserView.text = ad.advertiser
        }

        if (ad.callToAction.isNullOrBlank()) {
            ctaView.visibility = View.GONE
        } else {
            ctaView.visibility = View.VISIBLE
            ctaView.text = ad.callToAction
        }

        if (ad.icon == null) {
            iconView.visibility = View.GONE
        } else {
            iconView.setImageDrawable(ad.icon?.drawable)
            iconView.visibility = View.VISIBLE
        }

        adView.setNativeAd(ad)
    }

    fun onPause() {
        bannerAdView?.pause()
    }

    fun onResume() {
        bannerAdView?.resume()
    }

    fun onDestroy() {
        bannerAdView?.destroy()
        bannerAdView = null
        nativeAd?.destroy()
        nativeAd = null
    }
}
