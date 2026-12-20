package com.arybishal.arrowmanga

/** Coin / hint economy (locked 2026-12-20). */
object Economy {
    const val FREE_HINTS_AT_START = 5
    const val HINT_COST_COINS = 100
    const val REWARDED_AD_COINS = 50

    enum class HintCharge { FREE, PAID, NOT_ENOUGH_COINS }

    /** Decide how a hint is paid for. Pure logic, unit-tested. */
    fun hintCharge(freeHints: Int, coins: Int): HintCharge = when {
        freeHints > 0 -> HintCharge.FREE
        coins >= HINT_COST_COINS -> HintCharge.PAID
        else -> HintCharge.NOT_ENOUGH_COINS
    }
}
