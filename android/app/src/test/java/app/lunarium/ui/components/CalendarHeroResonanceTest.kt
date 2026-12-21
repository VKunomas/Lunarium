package app.lunarium.ui.components

import app.lunarium.domain.astronomy.MoonEphemerisTables.MS_PER_DAY
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.PersonalResonanceMath
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class CalendarHeroResonanceTest {

    @Test
    fun calendarPhaseMatchLabel_matchesExactCopyForAllModesAndLanguages() {
        assertEquals(
            "Совпадение фаз · 73%",
            calendarPhaseMatchLabel(PerceptionMode.SCIENCE, 73, AppLanguage.RU),
        )
        assertEquals(
            "Phase match · 73%",
            calendarPhaseMatchLabel(PerceptionMode.SCIENCE, 73, AppLanguage.EN),
        )
        assertEquals(
            "Лунный резонанс · 73%",
            calendarPhaseMatchLabel(PerceptionMode.RHYTHM, 73, AppLanguage.RU),
        )
        assertEquals(
            "Lunar resonance · 73%",
            calendarPhaseMatchLabel(PerceptionMode.RHYTHM, 73, AppLanguage.EN),
        )
        assertEquals(
            "Созвучие с вашей Луной · 73%",
            calendarPhaseMatchLabel(PerceptionMode.MYSTIC, 73, AppLanguage.RU),
        )
        assertEquals(
            "Lunar alignment · 73%",
            calendarPhaseMatchLabel(PerceptionMode.MYSTIC, 73, AppLanguage.EN),
        )
    }

    @Test
    fun calendarPhaseMatchLabel_clampsOutOfRangePercent() {
        assertEquals("Phase match · 0%", calendarPhaseMatchLabel(PerceptionMode.SCIENCE, -12, AppLanguage.EN))
        assertEquals("Phase match · 100%", calendarPhaseMatchLabel(PerceptionMode.SCIENCE, 145, AppLanguage.EN))
        assertEquals("Совпадение фаз · 0%", calendarPhaseMatchLabel(PerceptionMode.SCIENCE, -1, AppLanguage.RU))
        assertEquals("Совпадение фаз · 100%", calendarPhaseMatchLabel(PerceptionMode.SCIENCE, 101, AppLanguage.RU))
    }

    @Test
    fun calendarPhaseMatchLabel_scienceCopyIsPureAstronomy() {
        val ruScience = calendarPhaseMatchLabel(PerceptionMode.SCIENCE, 64, AppLanguage.RU).lowercase()
        val enScience = calendarPhaseMatchLabel(PerceptionMode.SCIENCE, 64, AppLanguage.EN).lowercase()
        for (forbidden in listOf("ваш", "резонанс", "созвуч", "луна", "луной")) {
            assertFalse("Unexpected non-science token '$forbidden' in: $ruScience", ruScience.contains(forbidden))
        }
        for (forbidden in listOf("your", "resonance", "alignment", "moon", "tarot")) {
            assertFalse("Unexpected non-science token '$forbidden' in: $enScience", enScience.contains(forbidden))
        }
    }

    @Test
    fun calendarHeroAlignment_usesPersonalResonanceMathConsistently() {
        assertNull(PersonalResonanceMath.computeSnapshot(null, 1_700_000_000_000L))
        assertNull(PersonalResonanceMath.computeSnapshot("", 1_700_000_000_000L))
        assertNull(PersonalResonanceMath.computeSnapshot("   ", 1_700_000_000_000L))
        assertNull(PersonalResonanceMath.computeSnapshot("invalid-date", 1_700_000_000_000L))

        val birthYmd = "1992-06-15"
        val birthNoon = PersonalResonanceMath.birthNoonMillis(birthYmd)
        assertNotNull(birthNoon)
        val exactMatch = PersonalResonanceMath.computeSnapshot(birthYmd, birthNoon!!)!!
        assertEquals(100, exactMatch.alignmentPercent)
        assertEquals(1.0f, exactMatch.alignmentFraction, 1e-4f)

        val oppositionMillis = birthNoon + (14.765 * MS_PER_DAY).toLong()
        val opposition = PersonalResonanceMath.computeSnapshot(birthYmd, oppositionMillis)!!
        assertTrue("Expected low alignment at half-cycle: ${opposition.alignmentPercent}", opposition.alignmentPercent <= 5)
        assertTrue("Expected low fraction at half-cycle: ${opposition.alignmentFraction}", opposition.alignmentFraction < 0.05f)

        val quarterMillis = birthNoon + (7.38 * MS_PER_DAY).toLong()
        val quarter = PersonalResonanceMath.computeSnapshot(birthYmd, quarterMillis)!!
        assertTrue(quarter.alignmentPercent in 40..60)
        assertEquals((quarter.alignmentFraction * 100f).roundToInt(), quarter.alignmentPercent)
    }

    @Test
    fun computeCalendarHeroBarFillFraction_enforcesMinVisibleWidthAndClamping() {
        val trackPx = 400f
        val minFillPx = 26f
        val expectedMinFrac = minFillPx / trackPx

        // Low positive percent (3%) stays clearly legible at minFillPx
        assertEquals(expectedMinFrac, computeCalendarHeroBarFillFraction(0.03f, trackPx, minFillPx), 1e-4f)
        assertEquals(minFillPx, trackPx * computeCalendarHeroBarFillFraction(0.03f, trackPx, minFillPx), 1e-2f)
        // Normal and upper values pass through / clamp cleanly
        assertEquals(0.55f, computeCalendarHeroBarFillFraction(0.55f, trackPx, minFillPx), 1e-4f)
        assertEquals(1.0f, computeCalendarHeroBarFillFraction(1.0f, trackPx, minFillPx), 1e-4f)
        assertEquals(1.0f, computeCalendarHeroBarFillFraction(1.4f, trackPx, minFillPx), 1e-4f)
        // Non-positive, non-finite, or degenerate track returns 0f
        assertEquals(0f, computeCalendarHeroBarFillFraction(0f, trackPx, minFillPx), 1e-4f)
        assertEquals(0f, computeCalendarHeroBarFillFraction(-0.2f, trackPx, minFillPx), 1e-4f)
        assertEquals(0f, computeCalendarHeroBarFillFraction(Float.NaN, trackPx, minFillPx), 1e-4f)
        assertEquals(0f, computeCalendarHeroBarFillFraction(Float.POSITIVE_INFINITY, trackPx, minFillPx), 1e-4f)
        assertEquals(0f, computeCalendarHeroBarFillFraction(0.5f, 0f, minFillPx), 1e-4f)
        // Tiny track clamps min-fill fraction safely to 1f
        assertEquals(1.0f, computeCalendarHeroBarFillFraction(0.03f, 16f, minFillPx), 1e-4f)
    }

    @Test
    fun calendarHeroMoonAgeLabel_formatsCleanlyWithoutPercent() {
        val ru = calendarHeroMoonAgeLabel(12.4, stringsFor(AppLanguage.RU))
        val en = calendarHeroMoonAgeLabel(12.4, stringsFor(AppLanguage.EN))
        assertEquals("Возраст Луны · 12,4 дн.", ru)
        assertEquals("Moon age · 12.4 days", en)
        assertFalse("Unexpected '%' in RU label: $ru", ru.contains('%'))
        assertFalse("Unexpected '%' in EN label: $en", en.contains('%'))
    }

    @Test
    fun resolveCalendarSnapshotMillis_usesNowForTodayAndNoonForOtherDays() {
        val noonMillis = 1_766_318_400_000L
        val nowMillis = noonMillis + (9.5 * 3_600_000L).toLong()
        assertEquals(nowMillis, resolveCalendarSnapshotMillis(isToday = true, noonMillis = noonMillis, nowMillis = nowMillis))
        assertEquals(noonMillis, resolveCalendarSnapshotMillis(isToday = false, noonMillis = noonMillis, nowMillis = nowMillis))

        val birthYmd = "1992-06-15"
        val todaySnapshot = PersonalResonanceMath.computeSnapshot(
            birthYmd,
            resolveCalendarSnapshotMillis(isToday = true, noonMillis = noonMillis, nowMillis = nowMillis),
        )!!
        val skySnapshot = PersonalResonanceMath.computeSnapshot(birthYmd, nowMillis)!!
        assertEquals(skySnapshot.alignmentPercent, todaySnapshot.alignmentPercent)
        assertEquals(skySnapshot.alignmentFraction, todaySnapshot.alignmentFraction, 1e-6f)

        val otherDaySnapshot = PersonalResonanceMath.computeSnapshot(
            birthYmd,
            resolveCalendarSnapshotMillis(isToday = false, noonMillis = noonMillis, nowMillis = nowMillis),
        )!!
        val noonSnapshot = PersonalResonanceMath.computeSnapshot(birthYmd, noonMillis)!!
        assertEquals(noonSnapshot.alignmentPercent, otherDaySnapshot.alignmentPercent)
        assertEquals(noonSnapshot.alignmentFraction, otherDaySnapshot.alignmentFraction, 1e-6f)
    }
}
