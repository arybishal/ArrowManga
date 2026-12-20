package com.arybishal.arrowmanga

/* Pure ad config/policy (no Android/GMS imports) so unit tests can load it. */
object AdConfig {
    const val ADMOB_APP_ID = "ca-app-pub-7157236073951823~9173729424"
    const val INTERSTITIAL_UNIT_ID = "ca-app-pub-7157236073951823/4430181978"
    const val REWARDED_UNIT_ID = "ca-app-pub-7157236073951823/3698041468"
    const val REWARDED_USING_TEST_ID = false

    /** Interstitial cadence: at most one per this many completed levels. */
    const val INTERSTITIAL_EVERY_N_WINS = 4
    /** Hard frequency cap: never two interstitials closer than this. */
    const val INTERSTITIAL_MIN_INTERVAL_MS = 90_000L
}

/** Pure cadence rule (unit-tested): due only at a natural break. */
object InterstitialPolicy {
    fun isDue(winsSinceLastAd: Int, nowMs: Long, lastShownMs: Long): Boolean =
        winsSinceLastAd >= AdConfig.INTERSTITIAL_EVERY_N_WINS &&
            (lastShownMs <= 0L || nowMs - lastShownMs >= AdConfig.INTERSTITIAL_MIN_INTERVAL_MS)
}

