package com.arybishal.arrowmanga

/** Shared sizing for the home/HUD status chips (v0.4.1). */
object HomeChips {
    /** Coin, streak and icon chips all share this exact height. */
    const val HEIGHT_DP = 44
    const val BORDER_DP = 2.5f
    const val SHADOW_OFFSET_DP = 3
    const val HORIZONTAL_PADDING_DP = 12

    fun streakLabel(streak: Int, best: Int): String =
        if (best > 0) "🔥 Streak x$streak · Best x$best" else "🔥 Streak x$streak"

    /**
     * Largest font (16sp down to 10sp) whose estimated text width fits
     * [availableDp]. Fredoka Bold averages ~0.58em per character; the
     * flame emoji is ~1.15em. Conservative so x999 never clips/wraps.
     */
    fun fontSpForWidth(text: String, availableDp: Float): Int {
        var units = 0.0
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            units += when {
                cp > 0xFFFF -> 1.15 // emoji (flame)
                cp == ' '.code -> 0.32
                cp == '·'.code -> 0.35
                else -> 0.58
            }
            i += Character.charCount(cp)
        }
        for (sp in 16 downTo 10) {
            if (units * sp <= availableDp) return sp
        }
        return 10
    }
}
