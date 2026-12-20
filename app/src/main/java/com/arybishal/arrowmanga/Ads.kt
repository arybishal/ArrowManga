package com.arybishal.arrowmanga

/*
 * Rewarded ads: watch one ad = +50 coins (Economy.REWARDED_AD_COINS),
 * granted ONLY from the reward callback.
 *
 * PLACEHOLDER: the IDs below are Google's official TEST IDs. They show
 * test ads and earn nothing. Before Play/production earning, replace
 * BOTH with the owner's real AdMob app ID + rewarded unit ID (single
 * place: this object) and add the Play Services Ads SDK dependency +
 * manifest APPLICATION_ID meta-data. The AdMob SDK is not in the
 * offline build toolchain cache, so this build ships the abstraction
 * + a clearly-labelled test-ad dialog (StubRewardedAds) instead of
 * the real SDK flow; swap the implementation behind this interface.
 */
object AdConfig {
    // Google official TEST IDs — replace with real AdMob IDs for production.
    const val ADMOB_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val REWARDED_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    const val USING_TEST_IDS = true
}

interface RewardedAds {
    /** Preload the next rewarded ad (no-op for the stub). */
    fun preload()
    /**
     * Show a rewarded ad. [onReward] fires only when the reward is
     * earned; [onUnavailable] on load failure / no-fill / offline /
     * closed early — no coins are granted then.
     */
    fun show(onReward: () -> Unit, onUnavailable: (String) -> Unit)
}

/**
 * Stub used until the real AdMob SDK + IDs are wired: the UI shows a
 * labelled test-ad countdown dialog and calls back through the same
 * reward path, so grant logic is exercised end to end.
 */
class StubRewardedAds : RewardedAds {
    override fun preload() { /* test stub: nothing to preload */ }
    override fun show(onReward: () -> Unit, onUnavailable: (String) -> Unit) {
        // The test-ad dialog in the UI drives the reward callback.
        onUnavailable("test-ad-dialog")
    }
}
