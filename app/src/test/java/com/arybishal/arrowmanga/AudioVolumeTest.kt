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

class MusicPolicyTest {
    @org.junit.Test fun sfxDuckNeverStopsMusic() {
        // Ducking is volume-only: shouldPlay has no SFX input at all,
        // and ducked gain is lower but never zero at normal volume.
        org.junit.Assert.assertTrue(MusicPolicy.shouldPlay(true, true, false))
        val normal = MusicPolicy.gain(30, ducked = false)
        val ducked = MusicPolicy.gain(30, ducked = true)
        org.junit.Assert.assertEquals(0.30f, normal, 0.001f)
        org.junit.Assert.assertTrue(ducked > 0f && ducked < normal)
    }
    @org.junit.Test fun musicStopsOnlyForToggleBackgroundOrAd() {
        org.junit.Assert.assertFalse(MusicPolicy.shouldPlay(false, true, false))
        org.junit.Assert.assertFalse(MusicPolicy.shouldPlay(true, false, false))
        org.junit.Assert.assertFalse(MusicPolicy.shouldPlay(true, true, true))
        // Ad closed while still backgrounded: stays off until resume.
        org.junit.Assert.assertFalse(MusicPolicy.shouldPlay(true, false, false))
        org.junit.Assert.assertTrue(MusicPolicy.shouldPlay(true, true, false))
    }
}
