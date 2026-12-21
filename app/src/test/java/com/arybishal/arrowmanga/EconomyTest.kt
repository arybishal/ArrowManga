package com.arybishal.arrowmanga

import org.junit.Assert.assertEquals
import org.junit.Test

class EconomyTest {
    @Test fun freeHintsUsedFirst() {
        assertEquals(Economy.HintCharge.FREE, Economy.hintCharge(5, 0))
        assertEquals(Economy.HintCharge.FREE, Economy.hintCharge(1, 500))
    }
    @Test fun paidHintCosts100() {
        assertEquals(100, Economy.HINT_COST_COINS)
        assertEquals(Economy.HintCharge.PAID, Economy.hintCharge(0, 100))
        assertEquals(Economy.HintCharge.PAID, Economy.hintCharge(0, 250))
    }
    @Test fun notEnoughCoins() {
        assertEquals(Economy.HintCharge.NOT_ENOUGH_COINS, Economy.hintCharge(0, 99))
        assertEquals(Economy.HintCharge.NOT_ENOUGH_COINS, Economy.hintCharge(0, 0))
    }
    @Test fun economyConstants() {
        assertEquals(5, Economy.FREE_HINTS_AT_START)
        assertEquals(100, Economy.REWARDED_AD_COINS)
        // One rewarded ad = one hint.
        assertEquals(Economy.HINT_COST_COINS, Economy.REWARDED_AD_COINS)
        assertEquals(1, Economy.BOARD_COIN_VALUE)
        assertEquals(10, Economy.LEVEL_COMPLETE_COINS)
    }

    @Test fun winBanksCollectedPlusFlat10OnFirstCompletion() {
        val r = Economy.winReward(collectedCoins = 7, firstCompletion = true)
        assertEquals(7, r.collectedCoins)
        assertEquals(10, r.levelBonus)
        assertEquals(17, r.bankedCoins)
        // No board coins: still exactly +10.
        assertEquals(10, Economy.winReward(0, true).bankedCoins)
    }
    @Test fun replayBanksNothing() {
        val r = Economy.winReward(collectedCoins = 12, firstCompletion = false)
        assertEquals(12, r.collectedCoins)
        assertEquals(0, r.bankedCoins)
    }
    @Test fun firstCompletionDetection() {
        // New player on level 1.
        assertEquals(true, Economy.isFirstCompletion(1, emptySet(), 1))
        // Frontier level, not yet completed.
        assertEquals(true, Economy.isFirstCompletion(15, (1..14).toSet(), 15))
        // Already has stars = replay (incl. pre-update completions).
        assertEquals(false, Economy.isFirstCompletion(14, (1..14).toSet(), 15))
        // Below highest unlocked even without stars data = completed before.
        assertEquals(false, Economy.isFirstCompletion(3, emptySet(), 15))
        // Level 500 completed: stars present, highest stays 500.
        assertEquals(false, Economy.isFirstCompletion(500, setOf(500), 500))
        assertEquals(true, Economy.isFirstCompletion(500, emptySet(), 500))
    }

    @Test fun winningStreak() {
        assertEquals(1, Economy.nextWinStreak(0, true))
        assertEquals(6, Economy.nextWinStreak(5, true))
        // Replay win does not inflate the streak.
        assertEquals(5, Economy.nextWinStreak(5, false))
        assertEquals(0, Economy.winStreakAfterLoss())
    }
}
