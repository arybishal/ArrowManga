package com.arybishal.arrowmanga

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdsTest {
    @Test fun interstitialDueOnlyEveryFourWins() {
        assertFalse(InterstitialPolicy.isDue(0, 1_000_000L, 0L))
        assertFalse(InterstitialPolicy.isDue(3, 1_000_000L, 0L))
        assertTrue(InterstitialPolicy.isDue(4, 1_000_000L, 0L))
        assertTrue(InterstitialPolicy.isDue(7, 1_000_000L, 0L))
    }

    @Test fun interstitialFrequencyCap() {
        val last = 1_000_000L
        assertFalse(InterstitialPolicy.isDue(4, last + 10_000L, last))
        assertFalse(InterstitialPolicy.isDue(4, last + 89_999L, last))
        assertTrue(InterstitialPolicy.isDue(4, last + 90_000L, last))
    }

    @Test fun realAdMobIds() {
        assertEquals("ca-app-pub-7157236073951823~9173729424", AdConfig.ADMOB_APP_ID)
        assertEquals("ca-app-pub-7157236073951823/4430181978", AdConfig.INTERSTITIAL_UNIT_ID)
        assertEquals("ca-app-pub-7157236073951823/3698041468", AdConfig.REWARDED_UNIT_ID)
        assertFalse(AdConfig.REWARDED_USING_TEST_ID)
        assertTrue(AdConfig.REWARDED_UNIT_ID != AdConfig.INTERSTITIAL_UNIT_ID)
    }
}
