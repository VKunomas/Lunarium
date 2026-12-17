package app.lunarium.domain.astronomy

import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10cVerdictCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class MyMoonLensVerdictMathTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val dayMs = 86_400_000L

    @Test
    fun enumFromKeyFallsBackSafely() {
        assertEquals(VerdictFocusLens.GENERAL, VerdictFocusLens.fromKey(null))
        assertEquals(VerdictFocusLens.GENERAL, VerdictFocusLens.fromKey("unknown"))
        assertEquals(VerdictFocusLens.WORK, VerdictFocusLens.fromKey("work"))
        assertEquals(ProfileGender.UNSPECIFIED, ProfileGender.fromKey(null))
        assertEquals(ProfileGender.UNSPECIFIED, ProfileGender.fromKey("other"))
        assertEquals(ProfileGender.FEMALE, ProfileGender.fromKey("female"))
    }

    @Test
    fun computeLensVerdictIsDeterministicAndBoundedAcrossLensesAndDays() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(1991, 8, 12, utc)!!
        val startToday = LunarCalendarMath.birthNoonMillis(2026, 3, 1, utc)!!

        for (day in 0 until 30) {
            val syn = PersonalTarotMath.computeDailySynthesis(birthNoon, startToday + day * dayMs)
            for (lens in VerdictFocusLens.entries) {
                val first = MyMoonLensVerdictMath.computeLensVerdict(syn, lens)
                val second = MyMoonLensVerdictMath.computeLensVerdict(syn, lens)
                assertEquals(first, second)
                assertTrue(first.scorePercent in 0..100)
                assertTrue(first.waveIndex in 0 until MyMoonLensVerdictMath.VARIANT_COUNT)
                assertTrue(first.blindSpotIndex in 0 until MyMoonLensVerdictMath.VARIANT_COUNT)
                assertTrue(first.doIndex in 0 until MyMoonLensVerdictMath.VARIANT_COUNT)
                assertTrue(first.dontIndex in 0 until MyMoonLensVerdictMath.VARIANT_COUNT)

                val expectedTone = when {
                    first.scorePercent >= 74 -> DailyVerdictTone.RADIANT_FLOW
                    first.scorePercent >= 58 -> DailyVerdictTone.FOCUSED_MOMENTUM
                    first.scorePercent >= 42 -> DailyVerdictTone.BALANCED_HARMONY
                    else -> DailyVerdictTone.GENTLE_REFLECTION
                }
                assertEquals(expectedTone, first.tone)
            }
        }
    }

    @Test
    fun dialogueChoicesShiftIndicesDistinctlyWhileKeepingScoreAndTone() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(1988, 11, 3, utc)!!
        val todayNoon = LunarCalendarMath.birthNoonMillis(2026, 6, 15, utc)!!
        val syn = PersonalTarotMath.computeDailySynthesis(birthNoon, todayNoon)

        assertEquals(4, VerdictDialogueChoice.entries.size)
        for (lens in VerdictFocusLens.entries) {
            val base = MyMoonLensVerdictMath.computeLensVerdict(syn, lens, null)
            val variants = listOf(base) + VerdictDialogueChoice.entries.map { choice ->
                MyMoonLensVerdictMath.computeLensVerdict(syn, lens, choice)
            }
            val tuples = variants.map { listOf(it.waveIndex, it.blindSpotIndex, it.doIndex, it.dontIndex) }.toSet()
            assertEquals(5, tuples.size)
            variants.forEach { variant ->
                assertEquals(base.scorePercent, variant.scorePercent)
                assertEquals(base.tone, variant.tone)
                assertTrue(variant.waveIndex in 0 until MyMoonLensVerdictMath.VARIANT_COUNT)
                assertTrue(variant.blindSpotIndex in 0 until MyMoonLensVerdictMath.VARIANT_COUNT)
                assertTrue(variant.doIndex in 0 until MyMoonLensVerdictMath.VARIANT_COUNT)
                assertTrue(variant.dontIndex in 0 until MyMoonLensVerdictMath.VARIANT_COUNT)
            }
        }
    }

    @Test
    fun dialogueChipsAndPoliteVerdictCopyCoverAllLensesAndLanguages() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(1990, 5, 20, utc)!!
        val todayNoon = LunarCalendarMath.birthNoonMillis(2026, 8, 10, utc)!!
        val syn = PersonalTarotMath.computeDailySynthesis(birthNoon, todayNoon)

        for (lang in AppLanguage.entries) {
            for (lens in VerdictFocusLens.entries) {
                val chips = MyMoonK10cVerdictCopy.dialogueChipsFor(lang, lens)
                assertEquals(4, chips.size)
                assertEquals(4, chips.toSet().size)
                assertTrue(chips.all { it.isNotBlank() })

                for (pureAstro in listOf(false, true)) {
                    val comp = MyMoonLensVerdictMath.computeLensVerdict(syn, lens, VerdictDialogueChoice.OPPORTUNITY)
                    val copy = MyMoonK10cVerdictCopy.buildVerdictThreePart(lang, ProfileGender.UNSPECIFIED, comp, pureAstro)
                    if (lang == AppLanguage.RU) {
                        assertEquals("Настрой дня", copy.waveTitle)
                        assertEquals("✓ Лучше поддержать", copy.doTitle)
                        assertEquals("✕ Стоит отложить", copy.dontTitle)
                    } else {
                        assertEquals("Tone of the Day", copy.waveTitle)
                        assertEquals("✓ Worth supporting", copy.doTitle)
                        assertEquals("✕ Better to postpone", copy.dontTitle)
                    }
                    assertFalse(copy.waveTitle.contains("Главная волна"))
                    assertFalse(copy.doTitle.contains("Делай"))
                    assertFalse(copy.dontTitle.contains("Не делай"))
                }
            }
        }
    }

    @Test
    fun lensScoresRespondToTheirTargetBiorhythmChannel() {
        val baseBio = BiorhythmSnapshot(
            daysLived = 1000,
            physical = -0.6f,
            emotional = -0.4f,
            intellectual = 0.9f,
            physicalPercent = -60,
            emotionalPercent = -40,
            intellectualPercent = 90,
            averagePercent = -3,
            physicalCurve = emptyList(),
            emotionalCurve = emptyList(),
            intellectualCurve = emptyList(),
        )
        val syn = PersonalDailySynthesis(
            arcanaIndex = 4,
            horoscopeIndex = 2,
            lunarDay = 14,
            birthPhaseIndex = 2,
            todayPhaseIndex = 3,
            biorhythm = baseBio,
            verdictScorePercent = 50,
            resonanceScorePercent = 60,
        )
        val work = MyMoonLensVerdictMath.computeLensVerdict(syn, VerdictFocusLens.WORK)
        val rel = MyMoonLensVerdictMath.computeLensVerdict(syn, VerdictFocusLens.RELATIONSHIPS)
        val energy = MyMoonLensVerdictMath.computeLensVerdict(syn, VerdictFocusLens.ENERGY)
        assertTrue(work.scorePercent > rel.scorePercent)
        assertTrue(work.scorePercent > energy.scorePercent)
    }

    @Test
    fun pickDailyIntrigueIndexHandlesEdgeSizesAndVaries() {
        val birthNoon = LunarCalendarMath.birthNoonMillis(1995, 2, 19, utc)!!
        val startToday = LunarCalendarMath.birthNoonMillis(2026, 7, 1, utc)!!
        val syn0 = PersonalTarotMath.computeDailySynthesis(birthNoon, startToday)

        assertEquals(0, MyMoonLensVerdictMath.pickDailyIntrigueIndex(syn0, 0))
        assertEquals(0, MyMoonLensVerdictMath.pickDailyIntrigueIndex(syn0, -3))

        val seen = (0 until 14).map { day ->
            val s = PersonalTarotMath.computeDailySynthesis(birthNoon, startToday + day * dayMs)
            val idx = MyMoonLensVerdictMath.pickDailyIntrigueIndex(s, 6)
            assertTrue(idx in 0 until 6)
            idx
        }.toSet()
        assertTrue(seen.size >= 3)
    }

    @Test
    fun suggestBreathingModeFollowsTimePhaseAndBiorhythmPriority() {
        val calmBio = BiorhythmSnapshot(500, 0.4f, 0.4f, 0.4f, 40, 40, 40, 40, emptyList(), emptyList(), emptyList())
        val normalSyn = PersonalDailySynthesis(1, 1, 8, 1, 2, calmBio, verdictScorePercent = 65, resonanceScorePercent = 60)
        val fullMoonSyn = normalSyn.copy(todayPhaseIndex = 4)
        val lowEmoSyn = normalSyn.copy(biorhythm = calmBio.copy(emotionalPercent = -30))
        val lowPhysSyn = normalSyn.copy(biorhythm = calmBio.copy(physicalPercent = -24))

        assertEquals(BreathingModeId.LUNAR_SLEEP, MyMoonLensVerdictMath.suggestBreathingMode(22, VerdictFocusLens.WORK, fullMoonSyn))
        assertEquals(BreathingModeId.LUNAR_SLEEP, MyMoonLensVerdictMath.suggestBreathingMode(3, VerdictFocusLens.ENERGY, normalSyn))
        assertEquals(BreathingModeId.ANXIETY_RESET, MyMoonLensVerdictMath.suggestBreathingMode(14, VerdictFocusLens.WORK, fullMoonSyn))
        assertEquals(BreathingModeId.ANXIETY_RESET, MyMoonLensVerdictMath.suggestBreathingMode(14, VerdictFocusLens.GENERAL, lowEmoSyn))
        assertEquals(BreathingModeId.MORNING_IMPULSE, MyMoonLensVerdictMath.suggestBreathingMode(8, VerdictFocusLens.WORK, normalSyn))
        assertEquals(BreathingModeId.MORNING_IMPULSE, MyMoonLensVerdictMath.suggestBreathingMode(15, VerdictFocusLens.ENERGY, normalSyn))
        assertEquals(BreathingModeId.MORNING_IMPULSE, MyMoonLensVerdictMath.suggestBreathingMode(15, VerdictFocusLens.GENERAL, lowPhysSyn))
        assertEquals(BreathingModeId.CLEAR_FOCUS, MyMoonLensVerdictMath.suggestBreathingMode(14, VerdictFocusLens.WORK, normalSyn))
        assertNotEquals(BreathingModeId.LUNAR_SLEEP, MyMoonLensVerdictMath.suggestBreathingMode(12, VerdictFocusLens.GENERAL, null))
    }

    @Test
    fun extremeNegativeSignedBiorhythmsNeverProduceNegativeVerdictScores() {
        val troughBio = BiorhythmSnapshot(500, -1f, -1f, -1f, -100, -100, -100, -100, emptyList(), emptyList(), emptyList())
        val troughSyn = PersonalDailySynthesis(0, 0, 1, 0, 0, troughBio, verdictScorePercent = 0, resonanceScorePercent = 0)
        for (lens in VerdictFocusLens.entries) {
            val comp = MyMoonLensVerdictMath.computeLensVerdict(troughSyn, lens)
            assertTrue("Score out of bounds for $lens: ${comp.scorePercent}", comp.scorePercent in 0..100)
        }
    }
}
