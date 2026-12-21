package com.arybishal.arrowmanga

/** Volume slider math (unit-tested). Percent 0..100, 0 = mute. */
object AudioVolume {
    // Defaults preserve pre-slider effective levels: BGM played at
    // 0.30, SFX at their per-sound base levels (multiplier 1.0).
    const val DEFAULT_MUSIC_PERCENT = 30
    const val DEFAULT_SFX_PERCENT = 100

    fun clampPercent(p: Int): Int = p.coerceIn(0, 100)

    /** MediaPlayer volume for a music slider percent. */
    fun musicGain(percent: Int): Float = clampPercent(percent) / 100f

    /** SoundPool volume: per-sound base level scaled by slider. */
    fun sfxGain(base: Float, percent: Int): Float =
        (base * clampPercent(percent) / 100f).coerceIn(0f, 1f)
}
