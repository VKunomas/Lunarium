package app.lunarium.ui.components

import androidx.compose.ui.graphics.Color
import app.lunarium.domain.astronomy.EclipseCalculator
import app.lunarium.domain.astronomy.LunarDistanceAndEvents
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.MoonDistanceClass
import app.lunarium.domain.astronomy.MoonQuarter
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.formatTimeOnly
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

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
        assertEquals(60f, SPUTNIK_REPEAT_MIN_DELAY_SEC, 1e-6f)
        assertEquals(120f, SPUTNIK_REPEAT_MAX_DELAY_SEC, 1e-6f)
        assertEquals(90f, SPUTNIK_MIN_INTERVAL_SEC, 1e-6f)
        assertEquals(150f, SPUTNIK_MAX_INTERVAL_SEC, 1e-6f)
        for (salt in intArrayOf(0, 3, 77, 4096)) {
            for (i in 1..6) {
                val gap = sputnikPassStartSec(i, salt, false) - sputnikPassStartSec(i - 1, salt, false)
                assertTrue("gap=$gap outside 1.5..2.5 min", gap in 90f..150f)
            }
        }
        assertEquals(90_000L, SputnikCooldownStore.MIN_GAP_MS)
        assertEquals(0f, SputnikCooldownStore.remainingSec(0L, 1_000_000L), 1e-6f)
        assertEquals(90f, SputnikCooldownStore.remainingSec(1_000_000L, 1_000_000L), 1e-3f)
        assertEquals(50f, SputnikCooldownStore.remainingSec(1_000_000L, 1_040_000L), 1e-3f)
        assertEquals(0f, SputnikCooldownStore.remainingSec(1_000_000L, 1_090_000L), 1e-6f)
        assertEquals(90f, SputnikCooldownStore.remainingSec(2_000_000L, 1_000_000L), 1e-3f)
        val prev = SputnikCooldownStore.floorSec
        try {
            SputnikCooldownStore.floorSec = 500f
            assertEquals(500f, sputnikPassStartSec(0, 5, false), 1e-3f)
            assertEquals(2.0f, sputnikPassStartSec(0, 5, true), 1e-6f)
        } finally {
            SputnikCooldownStore.floorSec = prev
        }
    }

    @Test
    fun skyMarkersIncludeExactTimesOnlyForMajorLunarEventsWithoutPerigeeApogee() {
        val timeRegex = Regex("""\b\d{2}:\d{2}\b""")
        val utc = TimeZone.getTimeZone("UTC")
        val moscow = TimeZone.getTimeZone("Europe/Moscow")

        // May 2026 has a Blue Moon on May 31
        val blue = LunarDistanceAndEvents.blueMoonInMonth(2026, 5, utc)
        assertNotNull("Expected Blue Moon in May 2026", blue)
        val mayUtc = buildMonthSkyMarkers(2026, 5, AppLanguage.RU, utc)
        val mayMsk = buildMonthSkyMarkers(2026, 5, AppLanguage.RU, moscow)
        val blueUtcLabel = mayUtc[blue!!.day]?.summaryLabel.orEmpty()
        assertTrue("Blue Moon label missing HH:mm: $blueUtcLabel", blueUtcLabel.contains(formatTimeOnly(blue.epochMillis, utc)))
        val blueMsk = LunarDistanceAndEvents.blueMoonInMonth(2026, 5, moscow)!!
        val blueMskLabel = mayMsk[blueMsk.day]?.summaryLabel.orEmpty()
        assertTrue("Blue Moon MSK label missing MSK HH:mm: $blueMskLabel", blueMskLabel.contains(formatTimeOnly(blueMsk.epochMillis, moscow)))

        // Scan 2026 for eclipses, supermoons, meteor peaks, conjunctions, and absence of perigee/apogee
        var sawEclipse = false
        var sawSupermoon = false
        var sawMeteorOnly = false
        var sawConjunctionOnly = false
        for (month in 1..12) {
            val markers = buildMonthSkyMarkers(2026, month, AppLanguage.EN, utc)
            val eclipses = EclipseCalculator.eclipsesInMonth(2026, month, utc)
            val supermoons = MoonCalculator.quarterMarksForMonth(2026, month, utc).filter {
                it.quarter == MoonQuarter.FULL && LunarDistanceAndEvents.snapshot(it.epochMillis).distanceClass == MoonDistanceClass.SUPERMOON
            }
            for ((_, m) in markers) {
                val label = m.summaryLabel.orEmpty()
                val lower = label.lowercase()
                assertFalse("Unexpected perigee in $label", lower.contains("perigee") || lower.contains("перигей"))
                assertFalse("Unexpected apogee in $label", lower.contains("apogee") || lower.contains("апогей"))
                val hasMajor = m.hasEclipse || m.hasBlueMoon || m.hasSupermoon
                if (!hasMajor && m.hasMeteorPeak) {
                    sawMeteorOnly = true
                    assertFalse("Meteor-only label should not include HH:mm: $label", timeRegex.containsMatchIn(label))
                }
                if (!hasMajor && !m.hasMeteorPeak && m.hasConjunction) {
                    sawConjunctionOnly = true
                    assertFalse("Conjunction-only label should not include HH:mm: $label", timeRegex.containsMatchIn(label))
                }
            }
            for (e in eclipses) {
                sawEclipse = true
                val day = java.util.Calendar.getInstance(utc).apply { timeInMillis = e.epochMillis }.get(java.util.Calendar.DAY_OF_MONTH)
                val label = markers[day]?.summaryLabel.orEmpty()
                assertTrue("Eclipse missing HH:mm: $label", label.contains(formatTimeOnly(e.epochMillis, utc)))
            }
            for (s in supermoons) {
                sawSupermoon = true
                val label = markers[s.day]?.summaryLabel.orEmpty()
                assertTrue("Supermoon missing HH:mm: $label", label.contains(formatTimeOnly(s.epochMillis, utc)))
            }
        }
        assertTrue("Expected at least one eclipse in 2026", sawEclipse)
        assertTrue("Expected at least one supermoon in 2026", sawSupermoon)
        assertTrue("Expected at least one meteor-only day in 2026", sawMeteorOnly)
        assertTrue("Expected at least one conjunction-only day in 2026", sawConjunctionOnly)
    }
}
