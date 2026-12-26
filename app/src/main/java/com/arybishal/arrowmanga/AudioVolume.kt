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

/**
 * When the BGM should be playing, and how loud (unit-tested).
 *
 * v0.3.10: SFX (incl. winner/game-over jingles) NEVER pause the
 * music — they only duck its volume briefly. The old code paused
 * BGM and resumed after a Compose `delay`, which was cancelled
 * when the player left the dialog quickly, leaving music stopped.
 * Music stops only for: toggle off, app backgrounded, or a
 * full-screen ad showing.
 */
object MusicPolicy {
    /** Volume multiplier while a jingle overlays the music. */
    const val DUCK_FACTOR = 0.25f

    fun shouldPlay(musicOn: Boolean, foreground: Boolean, adShowing: Boolean): Boolean =
        musicOn && foreground && !adShowing

    /** Effective BGM gain for slider percent + duck state. */
    fun gain(percent: Int, ducked: Boolean): Float =
        AudioVolume.musicGain(percent) * if (ducked) DUCK_FACTOR else 1f
}
