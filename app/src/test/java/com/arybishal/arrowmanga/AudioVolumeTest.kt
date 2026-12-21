package com.arybishal.arrowmanga

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioVolumeTest {
    @Test fun defaultsPreserveOldLevels() {
        assertEquals(0.30f, AudioVolume.musicGain(AudioVolume.DEFAULT_MUSIC_PERCENT), 0.001f)
        assertEquals(0.7f, AudioVolume.sfxGain(0.7f, AudioVolume.DEFAULT_SFX_PERCENT), 0.001f)
    }
    @Test fun zeroIsMute() {
        assertEquals(0f, AudioVolume.musicGain(0), 0.001f)
        assertEquals(0f, AudioVolume.sfxGain(1f, 0), 0.001f)
    }
    @Test fun percentClampedAndScaled() {
        assertEquals(1f, AudioVolume.musicGain(250), 0.001f)
        assertEquals(0f, AudioVolume.musicGain(-5), 0.001f)
        assertEquals(0.45f, AudioVolume.sfxGain(0.9f, 50), 0.001f)
    }
}
