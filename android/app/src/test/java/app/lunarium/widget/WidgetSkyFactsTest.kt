package app.lunarium.widget

import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.WidgetForecastMath
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.astroCopyFor
import app.lunarium.ui.i18n.stringsFor
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSkyFactsTest {
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private val hour = 3_600_000L
    private val day = 24 * hour
    private val now = 1_768_046_400_000L // 2026-01-10T12:00:00Z

    private fun facts(lang: AppLanguage, syzygy: SkySyzygy, age: Double = 12.3, illum: Int = 87) =
        WidgetSkyFacts.compose(lang, "Раст. луна", "Растущая луна", age, illum, syzygy)

    @Test
    fun lunarDay_isClampedToOneThroughThirty() {
        assertEquals(1, WidgetSkyFacts.lunarDay(0.0))
        assertEquals(1, WidgetSkyFacts.lunarDay(0.99))
        assertEquals(13, WidgetSkyFacts.lunarDay(12.3))
        assertEquals(30, WidgetSkyFacts.lunarDay(29.53))
        assertEquals(30, WidgetSkyFacts.lunarDay(45.0))
        assertEquals(1, WidgetSkyFacts.lunarDay(-3.0))
        assertEquals(1, WidgetSkyFacts.lunarDay(Double.NaN))
    }

    @Test
    fun nearestSyzygy_picksCloserOfFullAndNew() {
        val fullFirst = WidgetSkyFacts.nearestSyzygy(now, listOf(now + 3 * day), listOf(now + 11 * day), utc)
        assertEquals(SkySyzygy(isFull = true, days = 3), fullFirst)
        val newFirst = WidgetSkyFacts.nearestSyzygy(now, listOf(now + 12 * day), listOf(now + 4 * day), utc)
        assertEquals(SkySyzygy(isFull = false, days = 4), newFirst)
    }

    @Test
    fun nearestSyzygy_todayEdgeCasesIncludingAlreadyPassedToday() {
        val passedToday = WidgetSkyFacts.nearestSyzygy(now, listOf(now + 14 * day), listOf(now + 20 * day, now - 5 * hour), utc)
        assertEquals(SkySyzygy(isFull = false, days = 0), passedToday)
        val laterToday = WidgetSkyFacts.nearestSyzygy(now, listOf(now + 10 * hour), listOf(now + 14 * day), utc)
        assertEquals(SkySyzygy(isFull = true, days = 0), laterToday)
        val yesterdayIgnored = WidgetSkyFacts.nearestSyzygy(now, listOf(now - 20 * hour, now + 14 * day), listOf(now + 15 * day), utc)
        assertEquals(SkySyzygy(isFull = true, days = 14), yesterdayIgnored)
        val tieGoesToFull = WidgetSkyFacts.nearestSyzygy(now, listOf(now + 2 * day), listOf(now + 2 * day), utc)
        assertTrue(tieGoesToFull.isFull)
    }

    @Test
    fun compose_russianWordingPluralsAndToday() {
        assertEquals("День 13 · 87%", facts(AppLanguage.RU, SkySyzygy(true, 3)).dayLine)
        assertEquals("Полнолуние через 3 дня", facts(AppLanguage.RU, SkySyzygy(true, 3)).syzygyFull)
        assertEquals("Полнолуние · 3 д", facts(AppLanguage.RU, SkySyzygy(true, 3)).syzygyCompact)
        assertEquals("Новолуние через 1 день", facts(AppLanguage.RU, SkySyzygy(false, 1)).syzygyFull)
        assertEquals("Новолуние через 5 дней", facts(AppLanguage.RU, SkySyzygy(false, 5)).syzygyFull)
        assertEquals("Полнолуние через 11 дней", facts(AppLanguage.RU, SkySyzygy(true, 11)).syzygyFull)
        assertEquals("Новолуние через 21 день", facts(AppLanguage.RU, SkySyzygy(false, 21)).syzygyFull)
        assertEquals("Полнолуние сегодня", facts(AppLanguage.RU, SkySyzygy(true, 0)).syzygyFull)
        assertEquals("Новолуние сегодня", facts(AppLanguage.RU, SkySyzygy(false, 0)).syzygyCompact)
    }

    @Test
    fun compose_englishWordingAndToday() {
        assertEquals("Day 13 · 87%", facts(AppLanguage.EN, SkySyzygy(true, 3)).dayLine)
        assertEquals("Full Moon in 3 d", facts(AppLanguage.EN, SkySyzygy(true, 3)).syzygyFull)
        assertEquals("Full Moon · 3d", facts(AppLanguage.EN, SkySyzygy(true, 3)).syzygyCompact)
        assertEquals("New Moon in 1 d", facts(AppLanguage.EN, SkySyzygy(false, 1)).syzygyFull)
        assertEquals("Full Moon today", facts(AppLanguage.EN, SkySyzygy(true, 0)).syzygyFull)
        assertEquals("New Moon today", facts(AppLanguage.EN, SkySyzygy(false, 0)).syzygyCompact)
    }

    @Test
    fun compose_widthBoundsAndNoDotAbbreviationsAcrossAllPhasesAndCountdowns() {
        for (lang in AppLanguage.entries) {
            for (age in listOf(0.2, 3.5, 7.4, 11.0, 14.8, 18.0, 22.1, 25.0, 29.4)) {
                for (isFull in listOf(true, false)) {
                    for (days in 0..15) {
                        val f = facts(lang, SkySyzygy(isFull, days), age, illum = (age * 3).toInt().coerceIn(0, 100))
                        assertTrue("dayLine too long: ${f.dayLine}", f.dayLine.length <= 16)
                        assertTrue("compact too long: ${f.syzygyCompact}", f.syzygyCompact.length <= 18)
                        assertTrue("full too long: ${f.syzygyFull}", f.syzygyFull.length <= 24)
                        for (t in listOf(f.dayLine, f.syzygyCompact, f.syzygyFull)) {
                            assertTrue("blank", t.isNotBlank())
                            assertFalse("Period abbreviation forbidden: $t", t.contains('.'))
                            assertFalse("Truncation ellipsis forbidden: $t", t.contains('…'))
                        }
                    }
                }
            }
        }
    }

    @Test
    fun forModel_headlinesComeFromCopyAndNearestSyzygyMatchesRealMoon() {
        val nextNew = MoonCalculator.info(now).nextNewMillis
        val almostNew = nextNew - 2 * hour
        for (lang in AppLanguage.entries) {
            val copy = WidgetCopy(
                lang = lang, appStrings = stringsFor(lang), astroCopy = astroCopyFor(lang),
                todayHeader = "", weekHeader = "", skyRadarHeader = "", illumShort = "", ageShort = "",
                nextQuarterLabel = "", todayLabel = "", dayUnit = "", hourUnit = "", minUnit = "",
                compactPhases = List(8) { "c$it" },
            )
            val model = WidgetForecastMath.buildTodayModel(almostNew)
            val f = WidgetSkyFacts.forModel(copy, model, utc)
            assertEquals("c${model.moonInfo.nameIndex}", f.headline)
            assertEquals(copy.phaseName(model.moonInfo.nameIndex), f.headlineFull)
            val newMoonWord = if (lang == AppLanguage.RU) "Новолуние" else "New Moon"
            assertTrue("Expected New Moon countdown, got ${f.syzygyFull}", f.syzygyFull.startsWith(newMoonWord))
            val noon = WidgetForecastMath.buildTodayModel(now)
            val g = WidgetSkyFacts.forModel(copy, noon, utc)
            assertTrue(g.dayLine.contains("${WidgetSkyFacts.lunarDay(noon.ageDays)}"))
            assertTrue(g.dayLine.endsWith("${noon.illumPercent}%"))
        }
    }
}
