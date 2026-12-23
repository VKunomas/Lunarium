package app.lunarium.ui.components

import app.lunarium.domain.astronomy.CalendarDayCell
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.MoonEphemerisTables.MS_PER_DAY
import app.lunarium.domain.astronomy.MoonQuarter
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.PersonalResonanceMath
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.formatCompactDateTime
import app.lunarium.ui.i18n.formatDateTime
import app.lunarium.ui.i18n.formatTimeOnly
import app.lunarium.ui.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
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

    @Test
    fun cityTimeZoneFormattingAndQuarterLabelsRespectRequestedZone() {
        val utc = TimeZone.getTimeZone("UTC")
        val tokyo = TimeZone.getTimeZone("Asia/Tokyo")
        val cal = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.MAY, 31, 18, 45, 0)
        }
        val ms = cal.timeInMillis

        assertEquals("18:45", formatTimeOnly(ms, utc))
        assertEquals("03:45", formatTimeOnly(ms, tokyo))
        assertEquals("31 май · 18:45", formatCompactDateTime(ms, AppLanguage.RU, utc))
        assertEquals("1 июн · 03:45", formatCompactDateTime(ms, AppLanguage.RU, tokyo))
        assertEquals("May 31 · 18:45", formatCompactDateTime(ms, AppLanguage.EN, utc))
        assertEquals("Jun 1 · 03:45", formatCompactDateTime(ms, AppLanguage.EN, tokyo))
        assertEquals("31.05.2026, 18:45", formatDateTime(ms, AppLanguage.RU, utc))
        assertEquals("01.06.2026, 03:45", formatDateTime(ms, AppLanguage.RU, tokyo))

        val ru = stringsFor(AppLanguage.RU)
        val en = stringsFor(AppLanguage.EN)
        assertEquals("Полнолуние 03:45", formatCalendarQuarterLabel(MoonQuarter.FULL, ms, ru, tokyo))
        assertEquals("Full Moon 18:45", formatCalendarQuarterLabel(MoonQuarter.FULL, ms, en, utc))
        assertEquals("Новолуние", formatCalendarQuarterLabel(MoonQuarter.NEW, null, ru, utc))

        assertEquals("Asia/Tokyo", resolveCalendarTimeZone("Asia/Tokyo").id)
        assertEquals("UTC", resolveCalendarTimeZone("UTC").id)
        assertEquals(TimeZone.getDefault().id, resolveCalendarTimeZone(null).id)
        assertEquals(TimeZone.getDefault().id, resolveCalendarTimeZone("   ").id)
        assertEquals(TimeZone.getDefault().id, resolveCalendarTimeZone("Invalid/No_Such_Zone").id)
    }

    @Test
    fun calendarHeroTitleAndTime_separatesQuarterTitleFromExactTime() {
        val utc = TimeZone.getTimeZone("UTC")
        val tokyo = TimeZone.getTimeZone("Asia/Tokyo")
        val ms = Calendar.getInstance(utc).apply { clear(); set(2026, Calendar.MAY, 31, 18, 45, 0) }.timeInMillis
        val info = MoonCalculator.info(ms)
        val ru = stringsFor(AppLanguage.RU)
        val en = stringsFor(AppLanguage.EN)

        val fullCell = CalendarDayCell(31, ms, info, MoonQuarter.FULL, isToday = false, quarterEpochMillis = ms)
        assertEquals("Полнолуние" to "03:45", calendarHeroTitleAndTime(fullCell, ru, tokyo))
        assertEquals("Full Moon" to "18:45", calendarHeroTitleAndTime(fullCell, en, utc))

        val quarterNoEpoch = fullCell.copy(quarterEpochMillis = null)
        assertEquals("Полнолуние" to null, calendarHeroTitleAndTime(quarterNoEpoch, ru, utc))

        val regularCell = CalendarDayCell(15, ms, info, quarter = null, isToday = false, quarterEpochMillis = null)
        assertEquals(ru.phases[calendarNonQuarterPhaseIndex(info.phase, info.nameIndex)] to null, calendarHeroTitleAndTime(regularCell, ru, utc))
    }

    @Test
    fun calendarNonQuarterPhaseIndex_remapsAllMajorBucketsToWaxingOrWaning() {
        assertEquals(1, calendarNonQuarterPhaseIndex(0.02, 0))
        assertEquals(7, calendarNonQuarterPhaseIndex(0.98, 0))
        assertEquals(1, calendarNonQuarterPhaseIndex(0.23, 2))
        assertEquals(3, calendarNonQuarterPhaseIndex(0.26, 2))
        assertEquals(3, calendarNonQuarterPhaseIndex(0.48, 4))
        assertEquals(5, calendarNonQuarterPhaseIndex(0.52, 4))
        assertEquals(5, calendarNonQuarterPhaseIndex(0.73, 6))
        assertEquals(7, calendarNonQuarterPhaseIndex(0.77, 6))
        for (idx in listOf(1, 3, 5, 7)) {
            assertEquals(idx, calendarNonQuarterPhaseIndex(0.42, idx))
        }
    }

    @Test
    fun calendarHeroTitleAndTime_dec23VsDec24FullMoon_2026Utc() {
        val utc = TimeZone.getTimeZone("UTC")
        val ru = stringsFor(AppLanguage.RU)
        val en = stringsFor(AppLanguage.EN)
        val quarters = MoonCalculator.quarterMarksForMonth(2026, 12, utc).associateBy { it.day }
        val dec24Mark = quarters[24]
        assertNotNull("Expected Full Moon quarter mark on Dec 24, 2026 UTC", dec24Mark)
        assertEquals(MoonQuarter.FULL, dec24Mark!!.quarter)
        assertNull("Expected no quarter mark on Dec 23, 2026 UTC", quarters[23])

        val dec23Noon = Calendar.getInstance(utc).apply { clear(); set(2026, Calendar.DECEMBER, 23, 12, 0, 0) }.timeInMillis
        val dec24Noon = Calendar.getInstance(utc).apply { clear(); set(2026, Calendar.DECEMBER, 24, 12, 0, 0) }.timeInMillis
        val dec23Info = MoonCalculator.info(dec23Noon)
        val dec24Info = MoonCalculator.info(dec24Noon)

        val dec23Cell = CalendarDayCell(23, dec23Noon, dec23Info, quarter = null, isToday = false, quarterEpochMillis = null)
        val (dec23RuTitle, dec23RuTime) = calendarHeroTitleAndTime(dec23Cell, ru, utc)
        assertEquals("Растущая Луна", dec23RuTitle)
        assertNull(dec23RuTime)
        assertEquals("Waxing Gibbous" to null, calendarHeroTitleAndTime(dec23Cell, en, utc))

        val dec24Cell = CalendarDayCell(24, dec24Noon, dec24Info, quarter = dec24Mark.quarter, isToday = false, quarterEpochMillis = dec24Mark.epochMillis)
        val (dec24RuTitle, dec24RuTime) = calendarHeroTitleAndTime(dec24Cell, ru, utc)
        assertEquals("Полнолуние", dec24RuTitle)
        assertEquals(formatTimeOnly(dec24Mark.epochMillis, utc), dec24RuTime)
        assertTrue("Expected HH:mm time on Dec 24, got $dec24RuTime", Regex("""^\d{2}:\d{2}$""").matches(dec24RuTime!!))
        assertEquals("Full Moon" to dec24RuTime, calendarHeroTitleAndTime(dec24Cell, en, utc))

        // Global invariant across all of 2026 UTC: major phase titles appear ONLY on exact QuarterMark days with HH:mm
        val majorRu = ru.quarters.toSet()
        for (month in 1..12) {
            val monthQuarters = MoonCalculator.quarterMarksForMonth(2026, month, utc).associateBy { it.day }
            val days = Calendar.getInstance(utc).apply { clear(); set(2026, month - 1, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH)
            for (day in 1..days) {
                val noon = Calendar.getInstance(utc).apply { clear(); set(2026, month - 1, day, 12, 0, 0) }.timeInMillis
                val q = monthQuarters[day]
                val cell = CalendarDayCell(day, noon, MoonCalculator.info(noon), q?.quarter, isToday = false, quarterEpochMillis = q?.epochMillis)
                val (title, time) = calendarHeroTitleAndTime(cell, ru, utc)
                if (q == null) {
                    assertFalse("Major phase '$title' leaked onto non-quarter day 2026-$month-$day", title in majorRu)
                    assertNull(time)
                } else {
                    assertTrue("Expected major phase title on 2026-$month-$day, got '$title'", title in majorRu)
                    assertNotNull("Expected HH:mm time on 2026-$month-$day", time)
                }
            }
        }
    }
}
