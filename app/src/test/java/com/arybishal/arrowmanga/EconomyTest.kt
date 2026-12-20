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
        assertEquals(50, Economy.REWARDED_AD_COINS)
        // Two rewarded ads = one hint; a normal level clear (100-250) = 1-2 hints.
        assertEquals(Economy.HINT_COST_COINS, 2 * Economy.REWARDED_AD_COINS)
    }
}
