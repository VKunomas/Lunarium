package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.domain.astronomy.MyMoonLensVerdictMath
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.PersonalTarotMath
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.astronomy.VerdictFocusLens
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CycleTrigger
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.EnergyPolarity
import app.lunarium.domain.copy.LifeAxis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class MyMoonVerdictAndThemesTest {
    private val utc = TimeZone.getTimeZone("UTC")

    private val newMoonForbidden = listOf(
        "full visibility", "clear peak", "bright peak", "full moon",
        "full illumination", "brightest", "whole disk",
        "полная видимость", "ясный пик", "полнолуние", "полный диск", "яркий пик",
    )

    private val britishSpellings = Regex(
        "\\b(judgement|favour|favourite|neighbour|centre|colour|analyse|organise|realise|prioritise|recognise|behaviour|honour|humour|labour|grey|cancelled|fulfil|programme|whilst|amongst|towards)\\b",
        RegexOption.IGNORE_CASE,
    )

    private fun makeCtx(
        personSeed: Long,
        epochDay: Int,
        mode: PerceptionMode,
        phaseIndex: Int = ((epochDay % 8) + 8) % 8,
        arcanaIndex: Int? = if (mode == PerceptionMode.SCIENCE) null else ((epochDay % 22) + 22) % 22,
        voiceKey: String = "warm",
    ) = DailyPersonalContext(
        personSeed = personSeed,
        birthEpochDay = 10_000 + (personSeed.toInt() and 0x7FF),
        localEpochDay = epochDay,
        phaseIndex = phaseIndex,
        lunarDay = ((epochDay % 29) + 29) % 29 + 1,
        illumination = if (phaseIndex == 0) 0.0 else if (phaseIndex == 4) 1.0 else 0.5,
        daysToReturn = 14,
        physicalPct = 20,
        emotionalPct = 10,
        intellectualPct = 30,
        physicalRising = true,
        emotionalRising = false,
        intellectualRising = true,
        criticalChannels = emptySet(),
        dominantTrigger = CycleTrigger.SKY_PHASE,
        polarity = EnergyPolarity.STEADY,
        windowKey = "morning",
        perceptionModeKey = if (mode == PerceptionMode.SCIENCE) DailyPersonalContext.SCIENCE_MODE_KEY else mode.key,
        voiceKey = voiceKey,
        calibrationStateKey = null,
        dailyArcanaIndex = arcanaIndex,
        dailyArcanaIsCrisis = arcanaIndex in setOf(13, 15, 16),
    )

    @Test
    fun poolsHaveRequiredSizeBalanceAndMatchingIds() {
        for (lang in AppLanguage.entries) {
            val allThemes = MyMoonThemesPools.allLines(lang)
            assertEquals(96, allThemes.size)
            for (phase in 0..7) {
                val p = MyMoonThemesPools.linesFor(lang, phase)
                assertEquals(12, p.size)
                assertEquals(CopySpeechForm.entries.toSet(), p.map { it.form }.toSet())
                assertEquals(LifeAxis.entries.toSet(), p.map { it.axis }.toSet())
            }
        }
        assertEquals(MyMoonThemesPools.allLines(AppLanguage.RU).map { it.id }, MyMoonThemesPools.allLines(AppLanguage.EN).map { it.id })

        assertTrue(MyMoonVerdictPoolsRu.WAVES_PERSONAL.size >= 54)
        assertTrue(MyMoonVerdictPoolsRu.WAVES_SCIENCE.size >= 54)
        assertTrue(MyMoonVerdictPoolsMysticRu.WAVES_MYSTIC.size >= 54)
        assertTrue(MyMoonVerdictPoolsRu.INSIGHTS.size >= 54)
        assertTrue(MyMoonVerdictPoolsRu.ACTIONS.size >= 54)
        assertTrue(MyMoonVerdictPoolsRu.JOURNAL_PROMPTS.size >= 36)
        assertEquals(MyMoonVerdictPoolsRu.WAVES_PERSONAL.map { it.id }, MyMoonVerdictPoolsEn.WAVES_PERSONAL.map { it.id })
        assertEquals(MyMoonVerdictPoolsRu.WAVES_SCIENCE.map { it.id }, MyMoonVerdictPoolsEn.WAVES_SCIENCE.map { it.id })
        assertEquals(MyMoonVerdictPoolsMysticRu.WAVES_MYSTIC.map { it.id }, MyMoonVerdictPoolsMysticEn.WAVES_MYSTIC.map { it.id })
        assertEquals(MyMoonVerdictPoolsRu.INSIGHTS.map { it.id }, MyMoonVerdictPoolsEn.INSIGHTS.map { it.id })
        assertEquals(MyMoonVerdictPoolsRu.ACTIONS.map { it.id }, MyMoonVerdictPoolsEn.ACTIONS.map { it.id })
        assertEquals(MyMoonVerdictPoolsRu.JOURNAL_PROMPTS.map { it.id }, MyMoonVerdictPoolsEn.JOURNAL_PROMPTS.map { it.id })

        val mysticJargon = Regex("(?<!\\p{L})(чат\\p{L}*|вкладк\\p{L}*|письм\\p{L}*|созвон\\p{L}*|почт\\p{L}*|мессенджер\\p{L}*|офис\\p{L}*|email|inbox|slack|tab|tabs|meeting|call|calendar|work chat)(?!\\p{L})", RegexOption.IGNORE_CASE)
        for (line in MyMoonVerdictPoolsMysticRu.WAVES_MYSTIC + MyMoonVerdictPoolsMysticEn.WAVES_MYSTIC) {
            assertFalse("Office jargon in WAVES_MYSTIC (${line.id}): ${line.text}", mysticJargon.containsMatchIn(line.text))
        }
        val ctxBase = makeCtx(123L, 20_500, PerceptionMode.RHYTHM)
        assertTrue(MyMoonK10cVerdictCopy.selectVerdictDirected(ctxBase, AppLanguage.RU, PerceptionMode.RHYTHM).variantIds.first().startsWith("vp_w_"))
        assertTrue(MyMoonK10cVerdictCopy.selectVerdictDirected(ctxBase, AppLanguage.RU, PerceptionMode.SCIENCE).variantIds.first().startsWith("vs_w_"))
        assertTrue(MyMoonK10cVerdictCopy.selectVerdictDirected(ctxBase, AppLanguage.RU, PerceptionMode.MYSTIC).variantIds.first().startsWith("vm_w_"))
    }

    @Test
    fun simulation100PairsBy365DaysHasZeroNewMoonBugsAndLowCollision() {
        val baseDay = 20_450
        val pairs = List(100) { i ->
            CopySeed.personSeed(7_000 + i * 17, 100L + i * 31L) to
                CopySeed.personSeed(9_500 + i * 23, 5_000L + i * 47L)
        }

        var newMoonDays = 0
        for (lang in AppLanguage.entries) {
            var waveCollisions = 0
            var insightCollisions = 0
            var actionCollisions = 0
            var anySlotCollisions = 0
            val total = pairs.size * 365

            for ((pIdx, pair) in pairs.withIndex()) {
                for (d in 0 until 365) {
                    val day = baseDay + d
                    val phase = d % 8
                    val ctxA = makeCtx(pair.first, day, PerceptionMode.RHYTHM, phaseIndex = phase)
                    val ctxB = makeCtx(pair.second, day, PerceptionMode.RHYTHM, phaseIndex = phase)

                    if (phase == 0 && lang == AppLanguage.RU && pIdx == 0) newMoonDays++
                    if (phase == 0) {
                        val theme = selectTheme(0, ctxA, lang).text.lowercase()
                        for (bad in newMoonForbidden) {
                            assertFalse("New Moon bug ($lang, '$bad'): $theme", theme.contains(bad))
                        }
                    }

                    val vA = MyMoonK10cVerdictCopy.selectVerdictDirected(ctxA, lang, PerceptionMode.RHYTHM)
                    val vB = MyMoonK10cVerdictCopy.selectVerdictDirected(ctxB, lang, PerceptionMode.RHYTHM)
                    val cw = vA.wave == vB.wave
                    val ci = vA.insight == vB.insight
                    val ca = vA.action == vB.action
                    if (cw) waveCollisions++
                    if (ci) insightCollisions++
                    if (ca) actionCollisions++
                    if (cw || ci || ca) anySlotCollisions++
                }
            }

            // Same-voice (WARM vs WARM) on an 18-line Verdict tone bucket has Cauchy-Schwarz floor 1/18 = 5.56% without recentIds.
            assertTrue("$lang wave collision too high: ${waveCollisions * 100.0 / total}%", waveCollisions * 100.0 / total <= 6.2)
            assertTrue("$lang insight collision too high: ${insightCollisions * 100.0 / total}%", insightCollisions * 100.0 / total <= 6.2)
            assertTrue("$lang action collision too high: ${actionCollisions * 100.0 / total}%", actionCollisions * 100.0 / total <= 6.2)
            assertTrue("$lang any-slot collision too high: ${anySlotCollisions * 100.0 / total}%", anySlotCollisions * 100.0 / total <= 17.0)

            // Different-voice couples (WARM vs PRECISE) must stay strictly <= 2.0% per slot / <= 7.5% any-slot.
            var diffW = 0; var diffI = 0; var diffA = 0; var diffAny = 0
            for (pair in pairs) {
                for (d in 0 until 365) {
                    val day = baseDay + d; val phase = d % 8
                    val vA = MyMoonK10cVerdictCopy.selectVerdictDirected(makeCtx(pair.first, day, PerceptionMode.RHYTHM, phaseIndex = phase).copy(voiceKey = "warm"), lang, PerceptionMode.RHYTHM)
                    val vB = MyMoonK10cVerdictCopy.selectVerdictDirected(makeCtx(pair.second, day, PerceptionMode.RHYTHM, phaseIndex = phase).copy(voiceKey = "precise"), lang, PerceptionMode.RHYTHM)
                    val cw = vA.wave == vB.wave; val ci = vA.insight == vB.insight; val ca = vA.action == vB.action
                    if (cw) diffW++; if (ci) diffI++; if (ca) diffA++; if (cw || ci || ca) diffAny++
                }
            }
            assertTrue("$lang diff-voice wave collision: ${diffW * 100.0 / total}%", diffW * 100.0 / total <= 2.0)
            assertTrue("$lang diff-voice insight collision: ${diffI * 100.0 / total}%", diffI * 100.0 / total <= 2.0)
            assertTrue("$lang diff-voice action collision: ${diffA * 100.0 / total}%", diffA * 100.0 / total <= 2.0)
            assertTrue("$lang diff-voice any-slot collision: ${diffAny * 100.0 / total}%", diffAny * 100.0 / total <= 7.5)
        }
        assertTrue(newMoonDays > 0)

        // Check all 96 theme lines for phase 0 in RU and EN explicitly as well.
        for (lang in AppLanguage.entries) {
            for (line in MyMoonThemesPools.linesFor(lang, 0)) {
                val lower = line.text.lowercase()
                for (bad in newMoonForbidden) {
                    assertFalse("Phase-0 pool bug ($lang, ${line.id}, '$bad'): ${line.text}", lower.contains(bad))
                }
            }
        }
    }

    @Test
    fun alternateAngleProducesFreshPerspectiveAndScienceWaveVaries() {
        for (lang in AppLanguage.entries) {
            for (mode in PerceptionMode.entries) {
                for (day in 20_400 until 20_420) {
                    val ctx = makeCtx(42L + day, day, mode)
                    val first = MyMoonK10cVerdictCopy.selectVerdictDirected(ctx, lang, mode, alternateAngle = false)
                    val alt = MyMoonK10cVerdictCopy.selectVerdictDirected(ctx, lang, mode, alternateAngle = true)
                    assertNotEquals(first.wave, alt.wave)
                    assertNotEquals(first.insight, alt.insight)
                    assertNotEquals(first.action, alt.action)
                    assertTrue(first.variantIds.intersect(alt.variantIds.toSet()).isEmpty())
                }
            }
        }

        // EN Science wave variation across both new API and legacy buildVerdictThreePart.
        val scienceWaves = (20_400 until 20_520).map { d ->
            MyMoonK10cVerdictCopy.selectVerdictDirected(
                makeCtx(1234L + d * 7, d, PerceptionMode.SCIENCE),
                AppLanguage.EN,
                PerceptionMode.SCIENCE,
            ).wave
        }.toSet()
        assertTrue("Expected rich EN Science waves, got ${scienceWaves.size}", scienceWaves.size >= 30)

        val birth = LunarCalendarMath.birthNoonMillis(1992, 4, 15, utc)!!
        val today = LunarCalendarMath.birthNoonMillis(2026, 9, 10, utc)!!
        val syn = PersonalTarotMath.computeDailySynthesis(birth, today)
        val legacyScienceWaves = VerdictFocusLens.entries.map { lens ->
            MyMoonK10cVerdictCopy.buildVerdictThreePart(
                AppLanguage.EN,
                ProfileGender.UNSPECIFIED,
                MyMoonLensVerdictMath.computeLensVerdict(syn, lens, null),
                pureAstronomy = true,
            ).waveBody
        }.toSet()
        assertEquals(4, legacyScienceWaves.size)
    }

    @Test
    fun mysticBridgeRespectsModeAndNeverDuplicatesTarotSanctuaryText() {
        for (lang in AppLanguage.entries) {
            for (arcana in 0..21) {
                val ctxSci = makeCtx(99L + arcana, 20_500 + arcana, PerceptionMode.SCIENCE, arcanaIndex = null)
                val ctxRhy = makeCtx(99L + arcana, 20_500 + arcana, PerceptionMode.RHYTHM, arcanaIndex = arcana)
                val ctxMys = makeCtx(99L + arcana, 20_500 + arcana, PerceptionMode.MYSTIC, arcanaIndex = arcana)

                assertNull(MyMoonK10cVerdictCopy.selectVerdictDirected(ctxSci, lang, PerceptionMode.SCIENCE).arcanaBridge)
                assertNull(MyMoonK10cVerdictCopy.selectVerdictDirected(ctxRhy, lang, PerceptionMode.RHYTHM).arcanaBridge)

                val bridge = MyMoonK10cVerdictCopy.selectVerdictDirected(ctxMys, lang, PerceptionMode.MYSTIC).arcanaBridge
                assertNotNull(bridge)
                val tarot = LunarTarotCopy.arcana(arcana, lang)
                assertNotEquals(tarot.directResource.trim(), bridge!!.trim())
                assertNotEquals(tarot.classicalSymbolism.trim(), bridge.trim())

                val legacy = MyMoonK10cVerdictCopy.tarotMysticDetail(lang, ProfileGender.UNSPECIFIED, arcana)
                assertTrue(legacy.isNotBlank())
                assertNotEquals(tarot.directResource.trim(), legacy.trim())
                assertNotEquals(tarot.classicalSymbolism.trim(), legacy.trim())
            }
        }
    }

    @Test
    fun zeroBritishSpellingsZeroGenderDifferencesAndJournalRotation() {
        val enTexts = buildList {
            MyMoonThemesPools.allLines(AppLanguage.EN).forEach { add(it.text) }
            MyMoonVerdictPoolsEn.WAVES_PERSONAL.forEach { add(it.text) }
            MyMoonVerdictPoolsEn.WAVES_SCIENCE.forEach { add(it.text) }
            MyMoonVerdictPoolsEn.INSIGHTS.forEach { add(it.text) }
            MyMoonVerdictPoolsEn.ACTIONS.forEach { add(it.text) }
            MyMoonVerdictPoolsEn.JOURNAL_PROMPTS.forEach { add(it.text) }
            (0..5).forEach { add(MyMoonK10cVerdictCopy.dailyIntrigueLine(AppLanguage.EN, ProfileGender.UNSPECIFIED, it)) }
        }
        for (text in enTexts) {
            assertFalse("British spelling in: $text", britishSpellings.containsMatchIn(text))
        }

        val birth = LunarCalendarMath.birthNoonMillis(1989, 11, 3, utc)!!
        val today = LunarCalendarMath.birthNoonMillis(2026, 7, 21, utc)!!
        val syn = PersonalTarotMath.computeDailySynthesis(birth, today)
        for (lang in AppLanguage.entries) {
            val comp = MyMoonLensVerdictMath.computeLensVerdict(syn, VerdictFocusLens.GENERAL, null)
            val m = MyMoonK10cVerdictCopy.buildVerdictThreePart(lang, ProfileGender.MALE, comp, false)
            val f = MyMoonK10cVerdictCopy.buildVerdictThreePart(lang, ProfileGender.FEMALE, comp, false)
            val u = MyMoonK10cVerdictCopy.buildVerdictThreePart(lang, ProfileGender.UNSPECIFIED, comp, false)
            assertEquals(m, f)
            assertEquals(f, u)
            assertEquals(
                MyMoonK10cVerdictCopy.journalReflectionPrompt(lang, ProfileGender.MALE, 0, VerdictFocusLens.WORK),
                MyMoonK10cVerdictCopy.journalReflectionPrompt(lang, ProfileGender.FEMALE, 0, VerdictFocusLens.WORK),
            )
        }

        val ctx = makeCtx(777L, 20_600, PerceptionMode.RHYTHM)
        val j1 = MyMoonK10cVerdictCopy.selectJournalPrompt(ctx, AppLanguage.RU)
        val j2 = MyMoonK10cVerdictCopy.selectJournalPrompt(ctx, AppLanguage.RU, recentIds = setOf(j1.id))
        assertNotEquals(j1.id, j2.id)
        assertEquals(CopySpeechForm.QUESTION, j1.form)
    }
}
