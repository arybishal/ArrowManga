package com.arybishal.arrowmanga

/** Coin / hint economy (locked 2026-12-20; coin values 2026-12-22). */
object Economy {
    const val FREE_HINTS_AT_START = 5
    const val HINT_COST_COINS = 100
    /** One rewarded ad = one hint. */
    const val REWARDED_AD_COINS = 100
    /** Board coin touched by a sliding arrow. */
    const val BOARD_COIN_VALUE = 1
    // v0.3.10 (user order): completing a level pays NO coins.
    // Only board coins collected during play are earned.

    enum class HintCharge { FREE, PAID, NOT_ENOUGH_COINS }

    /** Decide how a hint is paid for. Pure logic, unit-tested. */
    fun hintCharge(freeHints: Int, coins: Int, cost: Int = HINT_COST_COINS): HintCharge = when {
        freeHints > 0 -> HintCharge.FREE
        coins >= cost -> HintCharge.PAID
        else -> HintCharge.NOT_ENOUGH_COINS
    }

    /**
     * First completion? A level with stars, or below the highest
     * unlocked level, was already completed (incl. before this update).
     */
    fun isFirstCompletion(level: Int, completedLevels: Set<Int>, highestUnlocked: Int): Boolean =
        level !in completedLevels && level >= highestUnlocked

    /** Winning streak: +1 per first-completion win; replay unchanged. */
    fun nextWinStreak(current: Int, firstCompletion: Boolean): Int =
        if (firstCompletion) current.coerceAtLeast(0) + 1 else current.coerceAtLeast(0)

    /** Game Over resets the winning streak. */
    fun winStreakAfterLoss(): Int = 0

    data class WinReward(
        val collectedCoins: Int,
        /** Coins actually banked into the persistent balance. */
        val bankedCoins: Int,
        val firstCompletion: Boolean
    )

    /**
     * ONLY board coins collected during play bank, and only on first
     * completion; replays bank 0 (anti-farming). Level completion
     * itself pays nothing (v0.3.10). Pure logic, unit-tested.
     */
    fun winReward(collectedCoins: Int, firstCompletion: Boolean): WinReward {
        val collected = collectedCoins.coerceAtLeast(0)
        val banked = if (firstCompletion) collected else 0
        return WinReward(collected, banked, firstCompletion)
    }
}
