package app.lunarium.ui.components

import androidx.compose.ui.graphics.Color
import app.lunarium.ui.sky.DailyHeroStarfield
import app.lunarium.ui.sky.SPUTNIK_MAX_INTERVAL_SEC
import app.lunarium.ui.sky.SPUTNIK_MIN_INTERVAL_SEC
import app.lunarium.ui.sky.SPUTNIK_REPEAT_MAX_DELAY_SEC
import app.lunarium.ui.sky.SPUTNIK_REPEAT_MIN_DELAY_SEC
import app.lunarium.ui.sky.STAR_LAYERS
import app.lunarium.ui.sky.SputnikCooldownStore
import app.lunarium.ui.sky.dailyHeroStarPts
import app.lunarium.ui.sky.sputnikPassStartSec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarResonanceAndSkyTest {
    @Test
    fun resonancePaletteIsSingleSourceWithOpaqueIntensityScaledStops() {
        for (mystic in listOf(false, true)) {
            val full = calendarResonanceStops(mystic)
            assertEquals(3, full.size)
            assertEquals(full, calendarResonanceStops(mystic, 1f))
            assertTrue(full.all { it.alpha == 1f })
            val dim = calendarResonanceStops(mystic, 0.1f)
            assertTrue(dim.all { it.alpha == 1f })
            assertTrue("dim bar must be darker than full", dim[2].red + dim[2].green + dim[2].blue < full[2].red + full[2].green + full[2].blue)
            val glow = calendarResonanceGlow(mystic)
            assertEquals(if (mystic) 0.24f else 0.17f, glow.alpha, 5e-3f)
            assertEquals(Color(0xFFF2CF70).red, glow.red, 1e-3f)
        }
        assertEquals(Color(0xFFC88B38), calendarResonanceStops(true)[0])
        assertEquals(Color(0xFFF4E2B0), calendarResonanceStops(false)[2])
    }

    @Test
    fun meteorShowerUsesCoolStarlightInsteadOfGold() {
        val meteor = CalendarDaySkyMarker(hasMeteorPeak = true, summaryLabel = "Метеорный поток · Урсиды")
        val label = calendarHeroEventColor(meteor)
        assertEquals(Color(0xFFB8D4F8).copy(alpha = 0.92f), label)
        assertTrue("meteor label must be cooler than gold: $label", label.blue > label.red)
        assertEquals(Color(0x289AC0F5), calendarDayTintColor(meteor))
        assertNotEquals(app.lunarium.ui.theme.LunariumColors.AccentGold, label)
        assertEquals(Color(0x28D8C89E), calendarDayTintColor(CalendarDaySkyMarker(hasConjunction = true)))
        assertEquals(Color(0xFFE05A47), calendarHeroEventColor(CalendarDaySkyMarker(hasBloodMoon = true, hasMeteorPeak = true)))
    }

    @Test
    fun dailyHeroStarfieldChangesAcrossConsecutiveDaysAndIsDeterministic() {
        val day = 2026_356L
        STAR_LAYERS.forEachIndexed { idx, layer ->
            val a = dailyHeroStarPts(idx, day, layer.pts, layer.tileDp)
            assertEquals(a, dailyHeroStarPts(idx, day, layer.pts, layer.tileDp))
            assertEquals(a, DailyHeroStarfield.pointsFor(idx, day))
            val next = dailyHeroStarPts(idx, day + 1, layer.pts, layer.tileDp)
            assertEquals(layer.pts.size, a.size)
            assertEquals(layer.pts.map { it.r }.sorted(), a.map { it.r }.sorted())
            assertNotEquals("layer $idx pattern must change next day", a.map { it.x to it.y }, next.map { it.x to it.y })
            assertTrue(a.all { it.x in 0f..layer.tileDp && it.y in 0f..layer.tileDp })
        }
        val daysDifferent = (0 until 10).count { d ->
            dailyHeroStarPts(2, day + d, STAR_LAYERS[2].pts, 340f) != dailyHeroStarPts(2, day + d + 1, STAR_LAYERS[2].pts, 340f)
        }
        assertEquals(10, daysDifferent)
    }

    @Test
    fun rareSputnikIntervalBoundsAndPersistedCooldown() {
        assertEquals(240f, SPUTNIK_REPEAT_MIN_DELAY_SEC, 1e-6f)
        assertEquals(420f, SPUTNIK_REPEAT_MAX_DELAY_SEC, 1e-6f)
        assertEquals(540f, SPUTNIK_MIN_INTERVAL_SEC, 1e-6f)
        assertEquals(780f, SPUTNIK_MAX_INTERVAL_SEC, 1e-6f)
        for (salt in intArrayOf(0, 3, 77, 4096)) {
            for (i in 1..6) {
                val gap = sputnikPassStartSec(i, salt, false) - sputnikPassStartSec(i - 1, salt, false)
                assertTrue("gap=$gap outside 9..13 min", gap in 540f..780f)
            }
        }
        assertEquals(540_000L, SputnikCooldownStore.MIN_GAP_MS)
        assertEquals(0f, SputnikCooldownStore.remainingSec(0L, 1_000_000L), 1e-6f)
        assertEquals(540f, SputnikCooldownStore.remainingSec(1_000_000L, 1_000_000L), 1e-3f)
        assertEquals(300f, SputnikCooldownStore.remainingSec(1_000_000L, 1_240_000L), 1e-3f)
        assertEquals(0f, SputnikCooldownStore.remainingSec(1_000_000L, 1_540_000L), 1e-6f)
        assertEquals(540f, SputnikCooldownStore.remainingSec(2_000_000L, 1_000_000L), 1e-3f)
        val prev = SputnikCooldownStore.floorSec
        try {
            SputnikCooldownStore.floorSec = 500f
            assertEquals(500f, sputnikPassStartSec(0, 5, false), 1e-3f)
            assertEquals(2.0f, sputnikPassStartSec(0, 5, true), 1e-6f)
        } finally {
            SputnikCooldownStore.floorSec = prev
        }
    }
}
