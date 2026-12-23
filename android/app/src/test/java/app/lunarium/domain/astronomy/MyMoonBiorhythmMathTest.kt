package app.lunarium.domain.astronomy

import app.lunarium.ui.components.buildBiorhythmSynthesisText
import app.lunarium.ui.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class MyMoonBiorhythmMathTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val dayMs = 86_400_000L

    @Test
    fun zeroDayStartsAtNeutralZeroSineAndZeroSignedPercent() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(2000, 6, 15, utc)!!
        val snap = MyMoonBiorhythmMath.compute(birthNoon, birthNoon)

        assertEquals(0, snap.daysLived)
        assertEquals(0f, snap.physical, 1e-6f)
        assertEquals(0f, snap.emotional, 1e-6f)
        assertEquals(0f, snap.intellectual, 1e-6f)
        assertEquals(0, snap.physicalPercent)
        assertEquals(0, snap.emotionalPercent)
        assertEquals(0, snap.intellectualPercent)
        assertEquals(0, snap.averagePercent)
        assertNull(snap.geomagneticIndex)
    }

    @Test
    fun cyclePeriodsMatch23And28And33DaysAndFullGrandCycle() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(1990, 3, 10, utc)!!

        val at23 = MyMoonBiorhythmMath.compute(birthNoon, birthNoon + 23L * dayMs)
        assertEquals(0f, at23.physical, 1e-5f)
        assertEquals(0, at23.physicalPercent)

        val atEmotionalPeak = MyMoonBiorhythmMath.compute(birthNoon, birthNoon + 7L * dayMs)
        assertEquals(1f, atEmotionalPeak.emotional, 1e-5f)
        assertEquals(100, atEmotionalPeak.emotionalPercent)

        val atEmotionalTrough = MyMoonBiorhythmMath.compute(birthNoon, birthNoon + 21L * dayMs)
        assertEquals(-1f, atEmotionalTrough.emotional, 1e-5f)
        assertEquals(-100, atEmotionalTrough.emotionalPercent)

        val at33 = MyMoonBiorhythmMath.compute(birthNoon, birthNoon + 33L * dayMs)
        assertEquals(0f, at33.intellectual, 1e-5f)
        assertEquals(0, at33.intellectualPercent)

        // Grand period LCM(23, 28, 33) = 21252 days
        val base = MyMoonBiorhythmMath.compute(birthNoon, birthNoon + 1234L * dayMs)
        val shifted = MyMoonBiorhythmMath.compute(birthNoon, birthNoon + (1234L + 21_252L) * dayMs)
        assertEquals(base.physical, shifted.physical, 1e-4f)
        assertEquals(base.emotional, shifted.emotional, 1e-4f)
        assertEquals(base.intellectual, shifted.intellectual, 1e-4f)
    }

    @Test
    fun curveWindowIsCenteredOnTodayAndRespectsSizesAndBounds() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(1985, 11, 20, utc)!!
        val todayNoon = LunarCalendarMath.birthNoonMillis(2026, 4, 1, utc)!!

        val defaultSnap = MyMoonBiorhythmMath.compute(birthNoon, todayNoon)
        assertEquals(15, defaultSnap.physicalCurve.size)
        assertEquals(15, defaultSnap.emotionalCurve.size)
        assertEquals(15, defaultSnap.intellectualCurve.size)
        assertEquals(defaultSnap.physical, defaultSnap.physicalCurve[7], 1e-6f)
        assertEquals(defaultSnap.emotional, defaultSnap.emotionalCurve[7], 1e-6f)
        assertEquals(defaultSnap.intellectual, defaultSnap.intellectualCurve[7], 1e-6f)
        assertTrue(defaultSnap.physicalPercent in -100..100)
        assertTrue(defaultSnap.emotionalPercent in -100..100)
        assertTrue(defaultSnap.intellectualPercent in -100..100)
        assertTrue(defaultSnap.averagePercent in -100..100)

        val customSnap = MyMoonBiorhythmMath.compute(birthNoon, todayNoon, curveDays = 7)
        assertEquals(7, customSnap.physicalCurve.size)
        assertEquals(customSnap.physical, customSnap.physicalCurve[3], 1e-6f)

        val emptySnap = MyMoonBiorhythmMath.compute(birthNoon, todayNoon, curveDays = 0)
        assertTrue(emptySnap.physicalCurve.isEmpty())
        assertTrue(emptySnap.emotionalCurve.isEmpty())
        assertTrue(emptySnap.intellectualCurve.isEmpty())

        (defaultSnap.physicalCurve + defaultSnap.emotionalCurve + defaultSnap.intellectualCurve).forEach { v ->
            assertTrue("Value $v out of [-1, 1]", v in -1f..1f)
        }
    }

    @Test
    fun futureBirthDateClampsDaysLivedToZeroAndKeepsBounds() {
        val futureBirth = LunarCalendarMath.birthNoonMillis(2040, 1, 1, utc)!!
        val todayNoon = LunarCalendarMath.birthNoonMillis(2025, 1, 1, utc)!!
        val snap = MyMoonBiorhythmMath.compute(futureBirth, todayNoon)

        assertEquals(0, snap.daysLived)
        assertEquals(0, snap.physicalPercent)
        assertEquals(0, snap.emotionalPercent)
        assertEquals(0, snap.intellectualPercent)
        assertEquals(0, snap.averagePercent)
        assertEquals(15, snap.physicalCurve.size)
    }

    @Test
    fun syncPercentIsSymmetricBoundedPeriodicAnd100ForSameBirthdate() {
        val birthA = LunarCalendarMath.birthNoonMillis(1992, 8, 5, utc)!!
        val birthB = LunarCalendarMath.birthNoonMillis(1994, 2, 19, utc)!!
        val todayNoon = LunarCalendarMath.birthNoonMillis(2026, 6, 10, utc)!!

        assertEquals(100, MyMoonBiorhythmMath.syncPercent(birthA, birthA, todayNoon))

        val ab = MyMoonBiorhythmMath.syncPercent(birthA, birthB, todayNoon)
        val ba = MyMoonBiorhythmMath.syncPercent(birthB, birthA, todayNoon)
        assertEquals(ab, ba)
        assertTrue(ab in 0..100)

        val shifted = MyMoonBiorhythmMath.syncPercent(birthA, birthB + 21_252L * dayMs, todayNoon)
        assertEquals(ab, shifted)
    }

    @Test
    fun classicAnalyzerDetectsSlopesTodayCriticalsAndUpcomingDoubleAndTripleCrossings() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(1990, 1, 1, utc)!!

        // Day 0: triple 0% critical crossing, all rising
        val day0 = MyMoonBiorhythmMath.compute(birthNoon, birthNoon)
        val analysis0 = BiorhythmClassicAnalyzer.analyze(day0)
        assertEquals(
            listOf(BiorhythmChannel.PHYSICAL, BiorhythmChannel.EMOTIONAL, BiorhythmChannel.INTELLECTUAL),
            analysis0.todayCriticalChannels,
        )
        assertTrue(analysis0.physical.rising)
        assertTrue(analysis0.emotional.rising)
        assertTrue(analysis0.intellectual.rising)

        // Day 14: emotional exact 0% falling critical; day 15 is NOT critical
        val day14 = BiorhythmClassicAnalyzer.analyze(MyMoonBiorhythmMath.compute(birthNoon, birthNoon + 14L * dayMs))
        assertTrue(day14.emotional.isCritical)
        assertFalse(day14.emotional.rising)

        val day15 = BiorhythmClassicAnalyzer.analyze(MyMoonBiorhythmMath.compute(birthNoon, birthNoon + 15L * dayMs))
        assertFalse(day15.emotional.isCritical)

        // Half-period sign-change critical on 23-day physical cycle: day 11 flagged, day 12 not duplicated
        val day11 = BiorhythmClassicAnalyzer.analyze(MyMoonBiorhythmMath.compute(birthNoon, birthNoon + 11L * dayMs))
        val day12 = BiorhythmClassicAnalyzer.analyze(MyMoonBiorhythmMath.compute(birthNoon, birthNoon + 12L * dayMs))
        assertTrue(day11.physical.isCritical)
        assertFalse(day12.physical.isCritical)

        // Upcoming double crossing: 23 * 28 = 644 -> 2 days prior (642) yields offset +2 double critical
        val beforeDouble = BiorhythmClassicAnalyzer.analyze(MyMoonBiorhythmMath.compute(birthNoon, birthNoon + 642L * dayMs))
        val doubleDay = beforeDouble.upcomingCriticals.firstOrNull { it.dayOffset == 2 }
        assertTrue(doubleDay != null && doubleDay.channels.containsAll(listOf(BiorhythmChannel.PHYSICAL, BiorhythmChannel.EMOTIONAL)))

        // Upcoming triple crossing: 21252 - 3 = 21249 -> offset +3 has all three channels
        val beforeTriple = BiorhythmClassicAnalyzer.analyze(MyMoonBiorhythmMath.compute(birthNoon, birthNoon + 21_249L * dayMs))
        val tripleDay = beforeTriple.upcomingCriticals.firstOrNull { it.dayOffset == 3 }
        assertEquals(
            listOf(BiorhythmChannel.PHYSICAL, BiorhythmChannel.EMOTIONAL, BiorhythmChannel.INTELLECTUAL),
            tripleDay?.channels,
        )
    }

    @Test
    fun biorhythmSynthesisTextMatchesAllRegimesInRuAndEn() {
        val channels = listOf(BiorhythmChannel.PHYSICAL, BiorhythmChannel.EMOTIONAL, BiorhythmChannel.INTELLECTUAL)
        for (lang in listOf(AppLanguage.RU, AppLanguage.EN)) {
            val high = buildBiorhythmSynthesisText(BiorhythmChannel.PHYSICAL, BiorhythmChannel.INTELLECTUAL, 70, 55, 49, 58, lang)
            val low = buildBiorhythmSynthesisText(BiorhythmChannel.EMOTIONAL, BiorhythmChannel.PHYSICAL, -50, -32, -50, -44, lang)
            val highGender = buildBiorhythmSynthesisText(BiorhythmChannel.PHYSICAL, BiorhythmChannel.INTELLECTUAL, 70, 55, 49, 58, lang, ProfileGender.FEMALE)
            assertEquals(high.lead, highGender.lead)
            assertTrue("${lang.name} high lead too long: '${high.lead}'", high.lead.isNotBlank() && high.lead.length <= 55)
            assertTrue("${lang.name} high detail blank", high.detail.isNotBlank())
            assertTrue("${lang.name} high lead missing %", high.lead.contains("+58%"))
            assertTrue("${lang.name} low lead too long: '${low.lead}'", low.lead.isNotBlank() && low.lead.length <= 55)
            assertTrue("${lang.name} low detail blank", low.detail.isNotBlank())
            assertTrue("${lang.name} low lead missing %", low.lead.contains("-44%"))
            for (dom in channels) {
                val guard = channels.first { it != dom }
                val mixed = buildBiorhythmSynthesisText(dom, guard, 62, 62, 62, 10, lang)
                assertTrue("${lang.name} mixed($dom) lead too long: '${mixed.lead}'", mixed.lead.isNotBlank() && mixed.lead.length <= 55)
                assertTrue("${lang.name} mixed($dom) detail blank", mixed.detail.isNotBlank())
                assertTrue("${lang.name} mixed($dom) lead missing %", mixed.lead.contains("+62%"))
            }
        }
        val ruHigh = buildBiorhythmSynthesisText(BiorhythmChannel.PHYSICAL, BiorhythmChannel.INTELLECTUAL, 70, 55, 49, 58, AppLanguage.RU)
        val ruLow = buildBiorhythmSynthesisText(BiorhythmChannel.EMOTIONAL, BiorhythmChannel.PHYSICAL, -50, -32, -50, -44, AppLanguage.RU)
        val ruEmo = buildBiorhythmSynthesisText(BiorhythmChannel.EMOTIONAL, BiorhythmChannel.INTELLECTUAL, 10, 62, -20, 17, AppLanguage.RU)
        val enHigh = buildBiorhythmSynthesisText(BiorhythmChannel.PHYSICAL, BiorhythmChannel.INTELLECTUAL, 70, 55, 49, 58, AppLanguage.EN)
        val enLow = buildBiorhythmSynthesisText(BiorhythmChannel.EMOTIONAL, BiorhythmChannel.PHYSICAL, -50, -32, -50, -44, AppLanguage.EN)
        assertTrue(ruHigh.lead.contains("плюсе") && ruLow.lead.contains("восстановительной") && ruEmo.lead.contains("эмоциональная чуткость"))
        assertTrue(enHigh.lead.contains("positive") && enLow.lead.contains("Restorative"))
    }
}
