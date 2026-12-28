package com.arybishal.arrowmanga

/**
 * Daily Challenge (v0.4.1): one deterministic level per local date.
 * Same level all day, new level next day. Difficulty rotates
 * Hard (32-60) -> Expert (61-120) -> Master (121-250) by date, so
 * it is challenging but fair (never Legend band). Every candidate
 * level is solver-verified in the normal level tests.
 *
 * Reward (user rule): complete on the first attempt = 100 coins;
 * complete on a later attempt = 50 coins; once per day only.
 * An "attempt" is each fresh board start: entering, restarting,
 * try-again after game over, or quitting and re-entering. Pausing
 * does not count. Board coins collected also bank on the win.
 */
object DailyChallenge {
    const val FIRST_TRY_REWARD = 100
    const val LATER_REWARD = 50

    /** Rotating band for a date: 0=Hard, 1=Expert, 2=Master. */
    fun bandFor(epochDay: Long): Int = Math.floorMod(epochDay, 3L).toInt()

    fun bandLabel(epochDay: Long): String = when (bandFor(epochDay)) {
        0 -> "Hard"
        1 -> "Expert"
        else -> "Master"
    }

    /** Deterministic level for the date (same all day). */
    fun levelFor(epochDay: Long): Int {
        val (lo, hi) = when (bandFor(epochDay)) {
            0 -> 32 to 60
            1 -> 61 to 120
            else -> 121 to 250
        }
        // SplitMix-style hash of the date: stable across devices/runs.
        var z = epochDay * -7046029254386353131L + 0x2545F4914F6CDD1DL
        z = (z xor (z ushr 30)) * -4658895280553007687L
        z = (z xor (z ushr 27)) * -7723592293110705685L
        z = z xor (z ushr 31)
        val span = hi - lo + 1
        return lo + Math.floorMod(z, span.toLong()).toInt()
    }

    /**
     * Coins for completing today. [attempts] includes the winning
     * attempt. 0 when this date was already rewarded (or the clock
     * was moved back to an already-rewarded date).
     */
    fun reward(attempts: Int, lastRewardedEpochDay: Long, epochDay: Long): Int = when {
        lastRewardedEpochDay >= epochDay -> 0
        attempts <= 1 -> FIRST_TRY_REWARD
        else -> LATER_REWARD
    }

    /**
     * Effective challenge date: never moves backwards, so setting
     * the phone clock back cannot replay a rewarded day.
     */
    fun effectiveEpochDay(today: Long, storedEpochDay: Long, lastRewardedEpochDay: Long): Long =
        maxOf(today, storedEpochDay, lastRewardedEpochDay)
}
