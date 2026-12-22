package app.lunarium.ui.components

import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.ui.SettingsInitialSection
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.welcomeAndModeCopyFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSubtitleAndThemeTest {

    @Test
    fun `ru perception subtitle keeps triad intact on line two with nbsp`() {
        val subtitle = welcomeAndModeCopyFor(AppLanguage.RU).perceptionSectionSubtitle
        val lines = subtitle.split('\n')
        assertEquals(2, lines.size)
        assertEquals("Тон и глубина общения —", lines[0])
        assertEquals("фактами,\u00A0ритмом\u00A0или\u00A0образом", lines[1])
        assertFalse(lines[1].contains(' '))
        assertEquals(3, lines[1].count { it == '\u00A0' })
    }

    @Test
    fun `en perception subtitle keeps triad intact on line two with nbsp`() {
        val subtitle = welcomeAndModeCopyFor(AppLanguage.EN).perceptionSectionSubtitle
        val lines = subtitle.split('\n')
        assertEquals(2, lines.size)
        assertEquals("Tone and depth —", lines[0])
        assertEquals("facts,\u00A0rhythm,\u00A0or\u00A0imagery", lines[1])
        assertFalse(lines[1].contains(' '))
        assertEquals(3, lines[1].count { it == '\u00A0' })
    }

    @Test
    fun `settings themes are distinct across science rhythm and mystic`() {
        val themes = listOf(
            settingsThemeFor(PerceptionMode.SCIENCE),
            settingsThemeFor(PerceptionMode.RHYTHM),
            settingsThemeFor(PerceptionMode.MYSTIC),
        )
        assertEquals(3, themes.map { it.glass }.toSet().size)
        assertEquals(3, themes.map { it.glow }.toSet().size)
        assertEquals(3, themes.map { it.cardGlass }.toSet().size)
        assertEquals(3, themes.map { it.trackBg }.toSet().size)
        assertEquals(3, themes.map { it.previewTop }.toSet().size)
        assertEquals(3, themes.map { it.previewBottom }.toSet().size)
        assertEquals(3, themes.map { it.border }.toSet().size)
        assertEquals(3, themes.map { it.accent }.toSet().size)
        assertEquals(3, themes.map { it.uncheckedTrack }.toSet().size)
        themes.forEach { theme ->
            assertTrue(theme.glass.alpha > 0.8f)
            assertTrue(theme.accent.alpha == 1f)
            assertTrue(theme.border.alpha > 0.1f)
        }
    }

    @Test
    fun `settings initial section includes personal target for discovery cards`() {
        val entries = SettingsInitialSection.entries.toSet()
        assertTrue(SettingsInitialSection.NONE in entries)
        assertTrue(SettingsInitialSection.PERSONAL in entries)
        assertTrue(SettingsInitialSection.WIDGETS in entries)
        assertTrue(SettingsInitialSection.NOTIFICATIONS in entries)
    }
}
