package com.termux.lite

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FontSizingTest {

    @Test
    fun `boundsForDensity matches upstream Termux density scaling`() {
        val mdpi = FontSizing.boundsForDensity(1.0f)
        assertEquals(FontBounds(minPx = 4, defaultPx = 12, maxPx = 256), mdpi)

        val xhdpi = FontSizing.boundsForDensity(2.0f)
        assertEquals(FontBounds(minPx = 8, defaultPx = 24, maxPx = 256), xhdpi)

        // 12 * 2.75 = 33 -> rounded down to even 32 (matches TermuxAppSharedPreferences)
        val dpi440 = FontSizing.boundsForDensity(2.75f)
        assertEquals(FontBounds(minPx = 11, defaultPx = 32, maxPx = 256), dpi440)

        val xxhdpi = FontSizing.boundsForDensity(3.0f)
        assertEquals(FontBounds(minPx = 12, defaultPx = 36, maxPx = 256), xxhdpi)

        val xxxhdpi = FontSizing.boundsForDensity(4.0f)
        assertEquals(FontBounds(minPx = 16, defaultPx = 48, maxPx = 256), xxxhdpi)
    }

    @Test
    fun `boundsForDensity handles invalid densities safely`() {
        val zero = FontSizing.boundsForDensity(0f)
        val neg = FontSizing.boundsForDensity(-2f)
        val nan = FontSizing.boundsForDensity(Float.NaN)
        val mdpi = FontSizing.boundsForDensity(1.0f)
        assertEquals(mdpi, zero)
        assertEquals(mdpi, neg)
        assertEquals(mdpi, nan)
        assertEquals(0, zero.defaultPx % 2)
    }

    @Test
    fun `step adjusts by 2px and clamps within bounds`() {
        val bounds = FontSizing.boundsForDensity(3.0f) // min=12, def=36, max=256
        assertEquals(38, FontSizing.step(36, increase = true, bounds = bounds))
        assertEquals(34, FontSizing.step(36, increase = false, bounds = bounds))
        assertEquals(bounds.maxPx, FontSizing.step(255, increase = true, bounds = bounds))
        assertEquals(bounds.maxPx, FontSizing.step(256, increase = true, bounds = bounds))
        assertEquals(bounds.minPx, FontSizing.step(13, increase = false, bounds = bounds))
        assertEquals(bounds.minPx, FontSizing.step(12, increase = false, bounds = bounds))
    }

    @Test
    fun `resolveInitialSize upgrades legacy default without clobbering custom sizes`() {
        val xxhdpi = FontSizing.boundsForDensity(3.0f) // min=12, def=36, max=256

        // Fresh install uses density-scaled default.
        assertEquals(36, FontSizing.resolveInitialSize(null, xxhdpi, alreadyMigrated = false))

        // Old unscaled 14px default upgrades automatically on first launch after update.
        assertEquals(36, FontSizing.resolveInitialSize(14, xxhdpi, alreadyMigrated = false))

        // Already zoomed custom size (>14px) is preserved.
        assertEquals(28, FontSizing.resolveInitialSize(28, xxhdpi, alreadyMigrated = false))
        assertEquals(40, FontSizing.resolveInitialSize(40, xxhdpi, alreadyMigrated = false))

        // Once migrated, user choosing 14px intentionally is honored.
        assertEquals(14, FontSizing.resolveInitialSize(14, xxhdpi, alreadyMigrated = true))

        // Out-of-bounds stored values are safely clamped.
        assertEquals(12, FontSizing.resolveInitialSize(6, xxhdpi, alreadyMigrated = false))
        assertEquals(256, FontSizing.resolveInitialSize(400, xxhdpi, alreadyMigrated = true))
        assertTrue(FontSizing.PINCH_MIN_SCALE == 0.9f && FontSizing.PINCH_MAX_SCALE == 1.1f)
    }
}
