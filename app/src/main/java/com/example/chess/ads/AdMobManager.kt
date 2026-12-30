package com.example.chess.ads

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.Bundle
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AdConfig {
    // Production IDs supplied by publisher (verify in AdMob console before release):
    const val PROD_APP_ID = "ca-app-pub-4223271609836011~2816817012"
    const val PROD_REWARDED_INTERSTITIAL_ID = "ca-app-pub-4223271609836011/2625245327"
    const val PROD_APP_OPEN_ID = "ca-app-pub-4223271609836011/1499865911"
    const val PROD_INTERSTITIAL_ID = "ca-app-pub-4223271609836011/9106893196"

    // Official Google Mobile Ads TEST IDs used during development:
    const val TEST_REWARDED_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/5354046379"
    const val TEST_APP_OPEN_ID = "ca-app-pub-3940256099942544/9257395921"
    const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"

    // Flip to false ONLY in verified signed release builds after AdMob console verification
    const val USE_TEST_IDS = true

    val rewardedInterstitialUnitId: String
        get() = if (USE_TEST_IDS) TEST_REWARDED_INTERSTITIAL_ID else PROD_REWARDED_INTERSTITIAL_ID
    val appOpenUnitId: String
        get() = if (USE_TEST_IDS) TEST_APP_OPEN_ID else PROD_APP_OPEN_ID
    val interstitialUnitId: String
        get() = if (USE_TEST_IDS) TEST_INTERSTITIAL_ID else PROD_INTERSTITIAL_ID
}

data class AdStatusState(
    val initialized: Boolean = false,
    val kidsModeActive: Boolean = false,
    val rewardedReady: Boolean = false,
    val interstitialReady: Boolean = false,
    val lastMessage: String = ""
)

class AdMobManager(private val context: Context) {
    private val _status = MutableStateFlow(AdStatusState())
    val status: StateFlow<AdStatusState> = _status.asStateFlow()

    private var appOpenAd: AppOpenAd? = null
    private var interstitialAd: InterstitialAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null

    private var isLoadingAppOpen = false
    private var isLoadingInterstitial = false
    private var isLoadingRewarded = false
    private var isShowingAd = false
    private var lastInterstitialShownMs = 0L

    @Volatile var kidsModeEnabled: Boolean = false
        private set

    fun initialize(kidsMode: Boolean) {
        kidsModeEnabled = kidsMode
        if (AdConfig.USE_TEST_IDS && isEmulator()) {
            // Avoids triggering harmless emulator WebView Chromium 'Seed missing signature' error log in preview
            _status.value = _status.value.copy(
                initialized = false,
                kidsModeActive = kidsMode,
                lastMessage = "Preview emulator mode (ads active on real devices)"
            )
            return
        }
        applyRequestConfiguration(kidsMode)
        try {
            MobileAds.initialize(context) {
                _status.value = _status.value.copy(
                    initialized = true,
                    kidsModeActive = kidsMode
                )
                if (!kidsMode) {
                    preloadAppOpen()
                    preloadInterstitial()
                }
                preloadRewardedInterstitial()
            }
        } catch (_: Exception) {
            _status.value = _status.value.copy(
                initialized = false,
                lastMessage = "Ads unavailable offline"
            )
        }
    }

    private fun isEmulator(): Boolean =
        (Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.contains("unknown") ||
            Build.MODEL.contains("google_sdk") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.PRODUCT.contains("sdk_gphone"))

    fun updateKidsMode(enabled: Boolean) {
        kidsModeEnabled = enabled
        applyRequestConfiguration(enabled)
        if (enabled) {
            // Strictly clear non-family-safe interstitial/app-open caches in Kids Mode
            appOpenAd = null
            interstitialAd = null
        } else if (_status.value.initialized) {
            preloadAppOpen()
            preloadInterstitial()
        }
        _status.value = _status.value.copy(
            kidsModeActive = enabled,
            interstitialReady = interstitialAd != null
        )
    }

    private fun applyRequestConfiguration(kidsMode: Boolean) {
        val builder = RequestConfiguration.Builder()
        if (kidsMode) {
            builder.setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE)
                .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE)
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
        } else {
            builder.setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_UNSPECIFIED)
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG)
        }
        try {
            MobileAds.setRequestConfiguration(builder.build())
        } catch (_: Exception) {
        }
    }

    private fun buildAdRequest(): AdRequest {
        val builder = AdRequest.Builder()
        if (kidsModeEnabled) {
            // Disable personalized ads for children
            val extras = Bundle().apply { putString("npa", "1") }
            builder.addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
        }
        return builder.build()
    }

    fun preloadAppOpen() {
        if (kidsModeEnabled || isLoadingAppOpen || appOpenAd != null) return
        isLoadingAppOpen = true
        try {
            AppOpenAd.load(
                context,
                AdConfig.appOpenUnitId,
                buildAdRequest(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        appOpenAd = ad
                        isLoadingAppOpen = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        appOpenAd = null
                        isLoadingAppOpen = false
                    }
                }
            )
        } catch (_: Exception) {
            appOpenAd = null
            isLoadingAppOpen = false
        }
    }

    fun preloadInterstitial() {
        if (kidsModeEnabled || isLoadingInterstitial || interstitialAd != null) return
        isLoadingInterstitial = true
        try {
            InterstitialAd.load(
                context,
                AdConfig.interstitialUnitId,
                buildAdRequest(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isLoadingInterstitial = false
                        _status.value = _status.value.copy(interstitialReady = true)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                        isLoadingInterstitial = false
                        _status.value = _status.value.copy(interstitialReady = false)
                    }
                }
            )
        } catch (_: Exception) {
            interstitialAd = null
            isLoadingInterstitial = false
            _status.value = _status.value.copy(interstitialReady = false)
        }
    }

    fun preloadRewardedInterstitial() {
        if (isLoadingRewarded || rewardedInterstitialAd != null) return
        isLoadingRewarded = true
        try {
            RewardedInterstitialAd.load(
                context,
                AdConfig.rewardedInterstitialUnitId,
                buildAdRequest(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        rewardedInterstitialAd = ad
                        isLoadingRewarded = false
                        _status.value = _status.value.copy(rewardedReady = true)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedInterstitialAd = null
                        isLoadingRewarded = false
                        _status.value = _status.value.copy(rewardedReady = false)
                    }
                }
            )
        } catch (_: Exception) {
            rewardedInterstitialAd = null
            isLoadingRewarded = false
            _status.value = _status.value.copy(rewardedReady = false)
        }
    }

    /** Only show between finished matches in Classic Mode; never during active play/lessons/puzzles. */
    fun showInterstitialAfterMatch(activity: Activity, isMatchFinished: Boolean, onDismissed: () -> Unit) {
        if (!isMatchFinished || kidsModeEnabled || isShowingAd) {
            onDismissed()
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastInterstitialShownMs < 180_000L) {
            onDismissed()
            return
        }
        val ad = interstitialAd ?: run {
            preloadInterstitial()
            onDismissed()
            return
        }
        isShowingAd = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingAd = false
                interstitialAd = null
                lastInterstitialShownMs = System.currentTimeMillis()
                _status.value = _status.value.copy(interstitialReady = false)
                preloadInterstitial()
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                isShowingAd = false
                interstitialAd = null
                _status.value = _status.value.copy(interstitialReady = false)
                onDismissed()
            }
        }
        ad.show(activity)
    }

    /** Optional user-initiated reward flow; never grants reward unless SDK callback confirms it. */
    fun showOptionalRewardedAd(
        activity: Activity,
        onRewardEarned: (Int) -> Unit,
        onClosedOrUnavailable: (String) -> Unit
    ) {
        if (isShowingAd) return
        val ad = rewardedInterstitialAd
        if (ad == null) {
            preloadRewardedInterstitial()
            onClosedOrUnavailable("Ad not available right now. Try again online.")
            return
        }
        var earned = false
        isShowingAd = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingAd = false
                rewardedInterstitialAd = null
                _status.value = _status.value.copy(rewardedReady = false)
                preloadRewardedInterstitial()
                if (!earned) onClosedOrUnavailable("Reward skipped")
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                isShowingAd = false
                rewardedInterstitialAd = null
                _status.value = _status.value.copy(rewardedReady = false)
                onClosedOrUnavailable("Ad failed to display")
            }
        }
        ad.show(activity) { rewardItem ->
            earned = true
            onRewardEarned(rewardItem.amount.coerceAtLeast(1))
        }
    }

    fun showAppOpenIfAllowed(activity: Activity, onScreenCanResume: () -> Unit) {
        if (kidsModeEnabled || isShowingAd) {
            onScreenCanResume()
            return
        }
        val ad = appOpenAd ?: run {
            preloadAppOpen()
            onScreenCanResume()
            return
        }
        isShowingAd = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingAd = false
                appOpenAd = null
                preloadAppOpen()
                onScreenCanResume()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                isShowingAd = false
                appOpenAd = null
                onScreenCanResume()
            }
        }
        ad.show(activity)
    }
}
