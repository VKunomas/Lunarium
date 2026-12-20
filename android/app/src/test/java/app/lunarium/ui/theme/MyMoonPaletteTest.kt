package app.lunarium.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.lunarium.domain.astronomy.PerceptionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MyMoonPaletteTest {

    @Test
    fun allThreeModePalettesAreDistinctAndMapped() {
        val science = myMoonPaletteFor(PerceptionMode.SCIENCE)
        val rhythm = myMoonPaletteFor(PerceptionMode.RHYTHM)
        val mystic = myMoonPaletteFor(PerceptionMode.MYSTIC)

        assertEquals(ScienceMyMoonPalette, science)
        assertEquals(RhythmMyMoonPalette, rhythm)
        assertEquals(MysticMyMoonPalette, mystic)

        assertNotEquals(science, rhythm)
        assertNotEquals(rhythm, mystic)
        assertNotEquals(science, mystic)

        assertNotEquals(science.primary, rhythm.primary)
        assertNotEquals(rhythm.primary, mystic.primary)
        assertNotEquals(science.cardSurface, rhythm.cardSurface)
        assertNotEquals(rhythm.cardSurface, mystic.cardSurface)
        assertNotEquals(science.innerBorder, rhythm.innerBorder)
        assertNotEquals(rhythm.innerBorder, mystic.innerBorder)
    }

    @Test
    fun palettesHaveZeroYellowCastAndProgressiveThreeTierGlassDensity() {
        val science = myMoonPaletteFor(PerceptionMode.SCIENCE)
        val rhythm = myMoonPaletteFor(PerceptionMode.RHYTHM)
        val mystic = myMoonPaletteFor(PerceptionMode.MYSTIC)

        // Science keeps cool-neutral observatory surfaces and borders
        assertTrue(science.innerBorder.blue >= science.innerBorder.red)
        assertTrue(science.outerHeroBorder.blue >= science.outerHeroBorder.red)

        // Zero muddy yellow/brown in glass fills across all 3 modes; dense crisp 40-44% nocturnal glass
        PerceptionMode.entries.forEach { mode ->
            val palette = myMoonPaletteFor(mode)
            assertTrue("Expected non-brown cardSurface for $mode", palette.cardSurface.blue >= palette.cardSurface.red)
            assertTrue("Expected non-brown elevatedCardSurface for $mode", palette.elevatedCardSurface.blue >= palette.elevatedCardSurface.red)
            assertTrue("Expected non-brown insetSurface for $mode", palette.insetSurface.blue >= palette.insetSurface.red)
            assertTrue("Expected dense clean cardSurface alpha >= 0x60 for $mode", palette.cardSurface.alpha >= (0x60 / 255f))
            assertTrue("Expected translucent cardSurface alpha <= 0x73 for $mode", palette.cardSurface.alpha <= (0x73 / 255f))
            assertTrue("Expected clean insetSurface alpha <= 0x52 for $mode", palette.insetSurface.alpha <= (0x52 / 255f))
            assertTrue("Expected legible modal elevatedCardSurface alpha for $mode", palette.elevatedCardSurface.alpha >= 0.90f)
            assertTrue("Expected restrained top hairline alpha <= 0x30 for $mode", palette.topRimGlow.alpha <= (0x30 / 255f))
        }
        // Mystic amethyst-wine glass keeps blue > red > green (zero olive/yellow tint)
        assertTrue(mystic.cardSurface.blue > mystic.cardSurface.red)
        assertTrue(mystic.cardSurface.red > mystic.cardSurface.green)

        // Rhythm and Mystic bring warmth strictly via subtle copper/champagne borders, hairline & soft-white ink
        listOf(rhythm, mystic).forEach { palette ->
            assertTrue(palette.primary.red > palette.primary.blue)
            assertTrue(palette.outerHeroBorder.red > palette.outerHeroBorder.blue)
            assertTrue(palette.outerCardBorder.red > palette.outerCardBorder.blue)
            assertTrue(palette.innerBorder.red > palette.innerBorder.blue)
            assertTrue(palette.topRimGlow.red > palette.topRimGlow.blue)
        }

        // Clean soft-white typography with zero yellow cast across all tiers
        PerceptionMode.entries.forEach { mode ->
            val palette = myMoonPaletteFor(mode)
            assertTrue("Expected zero yellow cast on primary for $mode: r=${palette.primary.red}, b=${palette.primary.blue}", (palette.primary.red - palette.primary.blue) <= 0.05f)
            assertTrue("Expected zero yellow cast on secondary for $mode", (palette.secondary.red - palette.secondary.blue) <= 0.05f)
            assertTrue("Expected warm golden sectionHeaderGold for $mode", palette.sectionHeaderGold.red > palette.sectionHeaderGold.blue)
            assertTrue("Expected warm golden badgeText for $mode", palette.badgeText.red > palette.badgeText.blue)
        }

        // Strictly progressive 3-tier glass density & border presence: Science < Rhythm < Mystic
        assertTrue(science.cardSurface.alpha < rhythm.cardSurface.alpha)
        assertTrue(rhythm.cardSurface.alpha < mystic.cardSurface.alpha)
        assertTrue(science.elevatedCardSurface.alpha < rhythm.elevatedCardSurface.alpha)
        assertTrue(rhythm.elevatedCardSurface.alpha < mystic.elevatedCardSurface.alpha)
        assertTrue(science.insetSurface.alpha < rhythm.insetSurface.alpha)
        assertTrue(rhythm.insetSurface.alpha < mystic.insetSurface.alpha)
        assertTrue(science.outerHeroBorder.alpha < rhythm.outerHeroBorder.alpha)
        assertTrue(rhythm.outerHeroBorder.alpha < mystic.outerHeroBorder.alpha)
    }

    @Test
    fun typographyUsesLowGlareMutedOledLuminance() {
        PerceptionMode.entries.forEach { mode ->
            val palette = myMoonPaletteFor(mode)
            assertTrue("Expected low-glare primary for $mode", palette.primary.red < 0.92f)
            assertNotEquals(Color.White, palette.primary)
            assertTrue(palette.primary.red > palette.secondary.red)
            assertTrue(palette.secondary.red > palette.muted.red)
        }
    }

    @Test
    fun unifiedDarkLeatherStyle_meetsOledAndIpsContrastAndRemovesShowcase() {
        val style = MyMoonDarkLeather
        val palette = style.textPalette

        assertEquals(setOf(MyMoonCardTexture.NONE, MyMoonCardTexture.LEATHER), MyMoonCardTexture.entries.toSet())
        assertEquals(MyMoonCardTexture.LEATHER, style.texture)
        assertEquals(DarkLeatherTextPalette, palette)

        // Warm espresso leather (R > G > B) with IPS-safe opacity so sky never muddies the card
        assertTrue("Leather surface must have R > G > B", style.surface.red > style.surface.green && style.surface.green > style.surface.blue)
        assertTrue("Leather end must have R > G > B", style.surfaceEnd.red > style.surfaceEnd.green && style.surfaceEnd.green > style.surfaceEnd.blue)
        assertTrue("Leather surface alpha must stay dense for IPS", style.surface.alpha >= 0.84f)
        assertTrue("Leather end alpha must stay dense for IPS", style.surfaceEnd.alpha >= 0.80f)

        // Crisp 1.dp warm-gold border and subtle top rim sheen
        assertEquals(1.dp, style.borderWidth)
        assertTrue("Leather border must be clearly visible on IPS & OLED", style.border.alpha >= 0.50f)
        assertTrue("Leather border must be warm gold", style.border.red > style.border.blue)
        assertTrue("Top rim sheen must be warm champagne", style.topRimGlow.red > style.topRimGlow.blue)
        assertTrue("Top rim sheen must stay restrained", style.topRimGlow.alpha in 0.20f..0.45f)

        // Composited over deep night sky background for real IPS & OLED contrast verification
        val bg = LunariumColors.Bg
        val compSurface = compositeOver(style.surface, bg)
        val compEnd = compositeOver(style.surfaceEnd, bg)
        val compInset = compositeOver(palette.insetSurface, compSurface)

        val skyLum = relLuminance(bg)
        val surfLum = relLuminance(compSurface)
        assertTrue("Expected clear luminance lift over sky (diff=${surfLum - skyLum})", (surfLum - skyLum) >= 0.012)

        // WCAG AAA (>= 7:1) for light cream, secondary, gold header, badge, and muted text on leather
        val textChecks = listOf(
            "primary" to palette.primary,
            "secondary" to palette.secondary,
            "muted" to palette.muted,
            "sectionHeaderGold" to palette.sectionHeaderGold,
            "badgeText" to palette.badgeText,
        )
        for ((name, fg) in textChecks) {
            val rawCr = contrastRatio(fg, style.surface)
            val surfCr = contrastRatio(fg, compSurface)
            val endCr = contrastRatio(fg, compEnd)
            val insetCr = contrastRatio(fg, compInset)
            assertTrue("$name raw contrast too low: $rawCr", rawCr >= 7.0)
            assertTrue("$name surface contrast too low: $surfCr", surfCr >= 7.0)
            assertTrue("$name surfaceEnd contrast too low: $endCr", endCr >= 7.0)
            assertTrue("$name inset contrast too low: $insetCr", insetCr >= 7.0)
        }
        assertNotEquals(Color.White, palette.primary)
    }

    private fun compositeOver(fg: Color, bg: Color): Color {
        val a = fg.alpha
        val inv = 1f - a
        return Color(
            red = fg.red * a + bg.red * inv,
            green = fg.green * a + bg.green * inv,
            blue = fg.blue * a + bg.blue * inv,
            alpha = 1f,
        )
    }

    private fun relLuminance(c: Color): Double {
        fun lin(v: Float): Double = if (v <= 0.03928f) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
        return 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = maxOf(relLuminance(fg), relLuminance(bg))
        val l2 = minOf(relLuminance(fg), relLuminance(bg))
        return (l1 + 0.05) / (l2 + 0.05)
    }
}
