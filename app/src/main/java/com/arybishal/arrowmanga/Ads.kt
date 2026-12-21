package com.arybishal.arrowmanga

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/*
 * AdMob (owner's real IDs, supplied 2026-12-20):
 *  - App ID is also in AndroidManifest APPLICATION_ID meta-data.
 *  - INTERSTITIAL_UNIT_ID: real interstitial, level-complete break.
 *  - REWARDED_UNIT_ID: real rewarded unit, Watch Ad = +100 coins,
 *    granted ONLY on the onUserEarnedReward callback.
 * New ad units may take up to ~1 hour to start serving; no-fill /
 * offline is handled gracefully (no coins, friendly message).
 */
/**
 * Real AdMob interstitials, policy-safe placement only:
 * shown at the level-complete natural break (when the player taps
 * Next / Replay / Home on the win dialog), at most every
 * [AdConfig.INTERSTITIAL_EVERY_N_WINS] completed levels and never
 * within [AdConfig.INTERSTITIAL_MIN_INTERVAL_MS] of the previous one.
 * Never on app open, never mid-gameplay. No-fill/offline/failure is
 * graceful: the pending navigation just proceeds.
 */
object InterstitialAds {
    private var ad: InterstitialAd? = null
    private var loading = false
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        runCatching {
            MobileAds.initialize(context.applicationContext) { preload(context); RewardedAds.preload(context) }
        }
    }

    fun preload(context: Context) {
        if (ad != null || loading) return
        loading = true
        runCatching {
            InterstitialAd.load(
                context.applicationContext,
                AdConfig.INTERSTITIAL_UNIT_ID,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(loaded: InterstitialAd) {
                        ad = loaded; loading = false
                    }
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        ad = null; loading = false
                    }
                }
            )
        }.onFailure { loading = false }
    }

    /**
     * If an interstitial is due and loaded, show it (pausing BGM via
     * [onAdShowing], resuming via [onAdClosed]) and run [proceed]
     * after it closes/fails. Otherwise run [proceed] immediately.
     * Returns true if an ad was shown (caller resets its win counter).
     */
    fun maybeShow(
        activity: Activity,
        winsSinceLastAd: Int,
        lastShownMs: Long,
        onAdShowing: () -> Unit,
        onAdClosed: () -> Unit,
        proceed: () -> Unit
    ): Boolean {
        val current = ad
        if (current == null ||
            !InterstitialPolicy.isDue(winsSinceLastAd, System.currentTimeMillis(), lastShownMs)
        ) {
            preload(activity)
            proceed()
            return false
        }
        ad = null
        var proceeded = false
        fun finish() {
            if (proceeded) return
            proceeded = true
            onAdClosed()
            preload(activity)
            proceed()
        }
        current.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() { onAdShowing() }
            override fun onAdDismissedFullScreenContent() { finish() }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { finish() }
        }
        runCatching { current.show(activity) }.onFailure { finish() }
        return true
    }
}

/**
 * Real AdMob rewarded ads: Watch Ad = +100 coins, granted ONLY from
 * onUserEarnedReward. Closing early / no-fill / offline grants
 * nothing and reports via onUnavailable. BGM pause/resume via
 * onAdShowing/onAdClosed. Preloads the next ad after each show.
 */
object RewardedAds {
    private var ad: RewardedAd? = null
    private var loading = false

    fun preload(context: Context) {
        if (ad != null || loading) return
        loading = true
        runCatching {
            RewardedAd.load(
                context.applicationContext,
                AdConfig.REWARDED_UNIT_ID,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(loaded: RewardedAd) {
                        ad = loaded; loading = false
                    }
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        ad = null; loading = false
                    }
                }
            )
        }.onFailure { loading = false }
    }

    fun show(
        activity: Activity,
        onAdShowing: () -> Unit,
        onAdClosed: () -> Unit,
        onReward: () -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        val current = ad
        if (current == null) {
            preload(activity)
            onUnavailable("Ad not ready yet — new ad units can take up to an hour to start serving. Try again in a bit.")
            return
        }
        ad = null
        var rewarded = false
        var finished = false
        fun finish() {
            if (finished) return
            finished = true
            onAdClosed()
            preload(activity)
            if (!rewarded) onUnavailable("Ad closed before the reward — no coins added.")
        }
        current.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() { onAdShowing() }
            override fun onAdDismissedFullScreenContent() { finish() }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { finish() }
        }
        runCatching {
            current.show(activity) {
                // onUserEarnedReward — the ONLY place coins are granted.
                rewarded = true
                onReward()
            }
        }.onFailure { finish() }
    }
}
