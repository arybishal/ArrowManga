package com.arybishal.arrowmanga

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeChipsTest {
    @Test fun streakLabelSingleLine() {
        assertEquals("🔥 Streak x4 · Best x4", HomeChips.streakLabel(4, 4))
        assertEquals("🔥 Streak x999 · Best x999", HomeChips.streakLabel(999, 999))
        assertEquals("🔥 Streak x0", HomeChips.streakLabel(0, 0))
    }

    @Test fun longStreakFitsSmallScreen() {
        // 320dp screen: 40 padding + coin ~92 + 2 icon chips 88 + spacers 32
        // leaves ~168dp for the streak chip, ~144dp inside its padding.
        val label = HomeChips.streakLabel(999, 999)
        val sp = HomeChips.fontSpForWidth(label, 144f)
        assertTrue("font $sp must shrink for x999", sp in 10..13)
        // Normal values keep full size on a typical phone width.
        assertEquals(16, HomeChips.fontSpForWidth(HomeChips.streakLabel(4, 4), 220f))
        // Never below readable floor, never wraps (maxLines=1 in UI).
        assertEquals(10, HomeChips.fontSpForWidth(label, 60f))
    }

    @Test fun sharedChipGeometry() {
        assertEquals(44, HomeChips.HEIGHT_DP)
        assertEquals(2.5f, HomeChips.BORDER_DP)
    }
}
