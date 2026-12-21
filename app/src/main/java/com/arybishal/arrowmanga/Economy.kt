package com.arybishal.arrowmanga

/** Coin / hint economy (locked 2026-12-20; coin values 2026-12-22). */
object Economy {
    const val FREE_HINTS_AT_START = 5
    const val HINT_COST_COINS = 100
    /** One rewarded ad = one hint. */
    const val REWARDED_AD_COINS = 100
    /** Board coin touched by a sliding arrow. */
    const val BOARD_COIN_VALUE = 1
    /** Flat bonus for completing a level (first completion only). */
    const val LEVEL_COMPLETE_COINS = 10

    enum class HintCharge { FREE, PAID, NOT_ENOUGH_COINS }

    /** Decide how a hint is paid for. Pure logic, unit-tested. */
    fun hintCharge(freeHints: Int, coins: Int): HintCharge = when {
        freeHints > 0 -> HintCharge.FREE
        coins >= HINT_COST_COINS -> HintCharge.PAID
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
        val levelBonus: Int,
        /** Coins actually banked into the persistent balance. */
        val bankedCoins: Int,
        val firstCompletion: Boolean
    )

    /**
     * Board coins + flat +10 bank only on first completion; replays
     * bank 0 (anti-farming). Pure logic, unit-tested.
     */
    fun winReward(collectedCoins: Int, firstCompletion: Boolean): WinReward {
        val collected = collectedCoins.coerceAtLeast(0)
        val banked = if (firstCompletion) collected + LEVEL_COMPLETE_COINS else 0
        return WinReward(collected, LEVEL_COMPLETE_COINS, banked, firstCompletion)
    }
}
