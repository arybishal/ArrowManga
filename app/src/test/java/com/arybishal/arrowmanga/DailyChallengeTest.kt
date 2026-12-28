package com.arybishal.arrowmanga

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyChallengeTest {
    @Test fun sameDateSameLevelNewDayNewBand() {
        val day = 20400L // fixed epoch day
        assertEquals(DailyChallenge.levelFor(day), DailyChallenge.levelFor(day))
        // Bands rotate Hard -> Expert -> Master over consecutive days.
        val bands = (0..2).map { DailyChallenge.bandLabel(day + it) }.toSet()
        assertEquals(setOf("Hard", "Expert", "Master"), bands)
        for (d in day until day + 90) {
            val lvl = DailyChallenge.levelFor(d)
            when (DailyChallenge.bandLabel(d)) {
                "Hard" -> assertTrue(lvl in 32..60)
                "Expert" -> assertTrue(lvl in 61..120)
                else -> assertTrue(lvl in 121..250)
            }
        }
    }

    @Test fun rewardFirstTry100Later50Replay0() {
        assertEquals(100, DailyChallenge.reward(attempts = 1, lastRewardedEpochDay = -1, epochDay = 100))
        assertEquals(50, DailyChallenge.reward(attempts = 2, lastRewardedEpochDay = -1, epochDay = 100))
        assertEquals(50, DailyChallenge.reward(attempts = 9, lastRewardedEpochDay = 99, epochDay = 100))
        // Already rewarded today / clock moved back: no repeat.
        assertEquals(0, DailyChallenge.reward(attempts = 1, lastRewardedEpochDay = 100, epochDay = 100))
        assertEquals(0, DailyChallenge.reward(attempts = 1, lastRewardedEpochDay = 100, epochDay = 99))
    }

    @Test fun effectiveDateNeverMovesBackwards() {
        assertEquals(100L, DailyChallenge.effectiveEpochDay(today = 99, storedEpochDay = 100, lastRewardedEpochDay = -1))
        assertEquals(100L, DailyChallenge.effectiveEpochDay(today = 90, storedEpochDay = -1, lastRewardedEpochDay = 100))
        assertEquals(101L, DailyChallenge.effectiveEpochDay(today = 101, storedEpochDay = 100, lastRewardedEpochDay = 100))
    }
}
