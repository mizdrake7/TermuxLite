package com.termux.lite

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TermThemeTest {
    @Test
    fun byIdReturnsExpectedThemes() {
        val expectedIds = listOf(
            "paper", "dark",
            "neon-grass", "termius-dark",
            "tokyo-night", "catppuccin-mocha",
            "nord", "nord-light",
            "dracula", "monokai",
            "gruvbox-dark", "one-dark",
            "solarized-dark", "solarized-light"
        )
        for (id in expectedIds) {
            assertEquals(id, TermThemes.byId(id).id)
        }
    }

    @Test
    fun byIdDefaultsToPaper() {
        assertEquals("paper", TermThemes.byId(null).id)
        assertEquals("paper", TermThemes.byId("").id)
        assertEquals("paper", TermThemes.byId("non-existent-theme").id)
    }

    @Test
    fun allThemesHaveSixteenAnsiColors() {
        assertEquals(14, TermThemes.all.size)
        assertEquals(TermThemes.all.size, TermThemes.all.map { it.id }.toSet().size)
        assertEquals(TermThemes.all.size, TermThemes.all.map { it.label }.toSet().size)
        for (theme in TermThemes.all) {
            assertTrue(theme.id.isNotBlank())
            assertTrue(theme.label.isNotBlank())
            assertEquals(16, theme.ansi.size)
            assertTrue(theme.fg != theme.bg)
            assertNotNull(theme.bgColor)
            assertNotNull(theme.fgColor)
            assertNotNull(theme.chromeColor)
            assertNotNull(theme.accentColor)
        }
    }

    @Test
    fun neonGrassUsesPitchBlackAndGreenForeground() {
        val neonGrass = TermThemes.byId("neon-grass")
        assertEquals(0xFF000000.toInt(), neonGrass.bg)
        assertFalse(neonGrass.isLight)
        val r = (neonGrass.fg ushr 16) and 0xFF
        val g = (neonGrass.fg ushr 8) and 0xFF
        val b = neonGrass.fg and 0xFF
        assertTrue(g > r && g > b)
    }
}
