package app.lunarium.domain.copy

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CopyLearningProfileTest {
    private data class Candidate(
        val id: String,
        val form: CopySpeechForm,
        val allowed: Boolean = true,
        val axis: LifeAxis? = null,
        val tone: ToneRegister? = null,
    )

    private fun pick(
        c: List<Candidate>,
        recent: Set<String> = emptySet(),
        avoid: Set<CopySpeechForm> = emptySet(),
        seed: Long = 7L,
        pos: Long = 0L,
    ): Int = CopySelector.select(c, { it.id }, { it.form }, { it.allowed }, seed, pos, recent, avoid)

    private fun weighted(
        c: List<Candidate>,
        seed: Long = 7L,
        pos: Long = 0L,
        recent: Set<String> = emptySet(),
        avoid: Set<CopySpeechForm> = emptySet(),
        learning: CopyLearningProfile? = null,
        forms14: Map<CopySpeechForm, Int> = emptyMap(),
        axes14: Map<LifeAxis, Int> = emptyMap(),
        total14: Int = 0,
        crisis: Boolean = false,
    ): Int = CopySelector.selectWeighted(
        c, { it.id }, { it.form }, { it.allowed }, seed, pos, recent, avoid,
        axisOf = { it.axis }, toneOf = { it.tone }, learning = learning,
        recentForms14d = forms14, recentAxes14d = axes14, total14d = total14, isCrisisContext = crisis,
    )

    private fun pool(n: Int = 24) = (0 until n).map { i ->
        Candidate(
            "c$i", CopySpeechForm.entries[(i + i / 6) % 6],
            axis = LifeAxis.entries[i % 6], tone = ToneRegister.entries[i % 3],
        )
    }

    private fun echo(p: CopyLearningProfile, day: Int, acc: FeedbackAccuracy, axis: LifeAxis, detail: FeedbackDetail? = null,
        form: CopySpeechForm = CopySpeechForm.QUESTION, tone: ToneRegister = ToneRegister.WARM,
    ) = p.recordEveningEcho(day, acc, detail, axis, form, tone, setOf(CycleTrigger.PHYSICAL))

    private fun tarotEvent(key: String) =
        TarotResonanceEvent("e1", 100, "cross", listOf(1), "mystic", null, null, key, emptyList())

    @Test
    fun learningEchoWeightsPreserveZeroDecayAcrossLongPauseAndAmplifyDetails() {
        val spot = echo(CopyLearningProfile.EMPTY, 100, FeedbackAccuracy.SPOT_ON, LifeAxis.WORK_FOCUS)
        assertEquals(BetaCount(2.0, 1.0), spot.axes.get("WORK_FOCUS"))
        assertEquals(BetaCount(2.0, 1.0), spot.triggers.get("PHYSICAL"))
        val partial = echo(CopyLearningProfile.EMPTY, 100, FeedbackAccuracy.PARTIAL, LifeAxis.WORK_FOCUS)
        assertEquals(BetaCount(1.4, 1.2), partial.forms.get("QUESTION"))
        val diff = echo(CopyLearningProfile.EMPTY, 100, FeedbackAccuracy.DIFFERENT, LifeAxis.WORK_FOCUS)
        assertEquals(BetaCount(1.0, 2.0), diff.tones.get("WARM"))
        val topic = echo(CopyLearningProfile.EMPTY, 100, FeedbackAccuracy.DIFFERENT, LifeAxis.WORK_FOCUS, FeedbackDetail.TOPIC)
        assertEquals(2.6, topic.axes.get("WORK_FOCUS").beta, 1e-9)
        assertEquals(2.0, topic.forms.get("QUESTION").beta, 1e-9)
        val energy = echo(CopyLearningProfile.EMPTY, 100, FeedbackAccuracy.DIFFERENT, LifeAxis.WORK_FOCUS, FeedbackDetail.ENERGY)
        assertEquals(2.6, energy.triggers.get("PHYSICAL").beta, 1e-9)
        // 30 days and 180 days later old anchor weight is preserved with 0% calendar decay.
        val after30 = echo(spot, 130, FeedbackAccuracy.SPOT_ON, LifeAxis.BODY_RHYTHM)
        assertEquals(2.0, after30.axes.get("WORK_FOCUS").alpha, 1e-9)
        assertEquals(2.0, after30.axes.get("BODY_RHYTHM").alpha, 1e-9)
        val after180 = echo(spot, 280, FeedbackAccuracy.SPOT_ON, LifeAxis.BODY_RHYTHM)
        assertEquals(2.0, after180.axes.get("WORK_FOCUS").alpha, 1e-9)
        assertEquals(180, after180.daysSinceLastActive(460))
        assertEquals(280, after180.lastUpdateDay)
    }

    @Test
    fun tarotMirrorIsHalfWeightAndIsolatedFromCycleContour() {
        val base = echo(CopyLearningProfile.EMPTY, 100, FeedbackAccuracy.SPOT_ON, LifeAxis.WORK_FOCUS)
        val tarot = base.recordTarotResonance(150, tarotEvent("resonated"), LifeAxis.BONDS_WARMTH, CopySpeechForm.CONTRAST, ToneRegister.PRECISE)
        assertEquals(1.5, tarot.axes.get("BONDS_WARMTH").alpha, 1e-9)
        assertEquals(1.5, tarot.forms.get("CONTRAST").alpha, 1e-9)
        assertEquals(base.triggers, tarot.triggers)
        assertEquals(setOf("r_mystic", "s_cross"), tarot.tarot.cells.keys)
        assertEquals(BetaCount(1.5, 1.0), tarot.tarot.get("r_mystic"))
        assertEquals(tarot, tarot.recordTarotResonance(150, tarotEvent("none"), null, null, null))
        val calib = tarot.recordCalibrationCorrelation(151, 5, 1, 5, 80, 80, -80, 70)
        assertEquals(tarot.axes, calib.axes)
        assertEquals(tarot.forms, calib.forms)
        assertEquals(tarot.tones, calib.tones)
        assertEquals(tarot.tarot, calib.tarot)
        assertEquals(CopyLearningProfile.EMPTY.tarot, base.tarot)
        assertTrue(calib.triggers.get("PHYSICAL").alpha > 1.5) // decayed echo + new 0.5
        assertTrue(calib.triggers.get("EMOTIONAL").beta > 1.0) // body-high vs emotion-low mismatch
        assertTrue(calib.triggers.get("SKY_PHASE").alpha > 1.0)
        val verdict = base.recordVerdictFeedback(101, VerdictFeedback.NOT_ME, null, CopySpeechForm.QUESTION, null, emptySet())
        assertEquals(base.tarot, verdict.tarot)
        assertEquals(1.8, verdict.forms.get("QUESTION").beta, 1e-9)
    }

    @Test
    fun weakPositiveCappedOncePerDayAndSummaryNeedsFiveSignals() {
        val once = CopyLearningProfile.EMPTY.recordWeakPositive(10, LifeAxis.WORK_FOCUS, null, null)
        assertEquals(1.35, once.axes.get("WORK_FOCUS").alpha, 1e-9)
        assertEquals(once, once.recordWeakPositive(10, LifeAxis.WORK_FOCUS, null, null))
        assertEquals(0, once.totalSignals)
        var p = CopyLearningProfile.EMPTY
        for (d in 0 until 4) p = echo(p, d, FeedbackAccuracy.SPOT_ON, LifeAxis.BODY_RHYTHM)
        assertNull(p.summarize().topAxis)
        p = echo(p, 4, FeedbackAccuracy.SPOT_ON, LifeAxis.BODY_RHYTHM)
        val s = p.summarize()
        assertEquals(LifeAxis.BODY_RHYTHM, s.topAxis)
        assertEquals(CopySpeechForm.QUESTION, s.topForm)
        assertEquals(CycleTrigger.PHYSICAL, s.topTrigger)
        assertEquals(CycleTrigger.PHYSICAL, p.dominantCycleTrigger(setOf(CycleTrigger.PHYSICAL, CycleTrigger.SKY_PHASE)))
        assertNull(p.dominantCycleTrigger(emptySet()))
    }

    @Test
    fun codecRoundTripsExactlyStaysUnder4KbAfter1000DaysAndToleratesGarbage() {
        var p = CopyLearningProfile.EMPTY
        val styles = listOf("archetypal", "classical", "mystic")
        for (d in 0 until 1000) {
            val axis = LifeAxis.entries[d % 6]
            val form = CopySpeechForm.entries[(d / 2) % 6]
            val acc = FeedbackAccuracy.entries[d % 3]
            p = p.recordEveningEcho(d, acc, FeedbackDetail.entries.getOrNull(d % 4), axis, form, ToneRegister.entries[d % 3], CycleTrigger.entries.toSet())
            p = p.recordTarotResonance(d, tarotEvent(if (d % 2 == 0) "resonated" else "different").copy(readingStyleKey = styles[d % 3], spreadKindKey = "kind_${d % 40}"), axis, form, null)
            p = p.recordCalibrationCorrelation(d, 1 + d % 5, 5 - d % 5, 3 + d % 3, 50, -50, 40, 55)
            p = p.recordWeakPositive(d, axis, form, ToneRegister.WARM)
            val encoded = CopyLearningCodec.encode(p)
            assertTrue("day $d size", encoded.toByteArray(Charsets.UTF_8).size < 4096)
            if (d % 100 == 0) assertEquals(p, CopyLearningCodec.decode(encoded))
        }
        assertEquals(p, CopyLearningCodec.decode(CopyLearningCodec.encode(p)))
        assertEquals(CopyLearningCodec.encode(p), CopyLearningCodec.encode(CopyLearningCodec.decode(CopyLearningCodec.encode(p))))
        assertTrue(p.tarot.cells.size <= CopyLearningProfile.TAROT_CAPACITY)
        for (garbage in listOf(null, "", "  ", "L1|x", "L2|x", "zzz", "L1|a|b|c|d|e|f|g", "L2|a|b|c|d|e|f|g|h", "L9|1|1|~|~|~|~|~")) {
            assertEquals(CopyLearningProfile.EMPTY, CopyLearningCodec.decode(garbage))
        }
        assertEquals(CopyLearningProfile.EMPTY, CopyLearningCodec.decode(CopyLearningCodec.encode(CopyLearningProfile.EMPTY)))
    }

    @Test
    fun coldStartIsNeutralAndMatchesPurePermutationSelect() {
        val c = pool()
        for (axis in LifeAxis.entries) {
            assertEquals(0.0, CopyLearningProfile.EMPTY.scoreCandidate(axis, CopySpeechForm.QUESTION, ToneRegister.WARM, CycleTrigger.PHYSICAL, false), 0.0)
        }
        for (seed in listOf(1L, -7L, 123_456L)) {
            for (pos in 0L..60L) {
                val recent = (0 until (pos % 5).toInt()).map { "c$it" }.toSet()
                val avoid = setOf(CopySpeechForm.entries[(pos % 6).toInt()])
                val expected = pick(c, recent, avoid, seed, pos)
                assertEquals(expected, weighted(c, seed, pos, recent, avoid, learning = CopyLearningProfile.EMPTY))
                assertEquals(expected, weighted(c, seed, pos, recent, avoid, learning = null))
            }
        }
    }

    @Test
    fun weightedSelectionNeverBreaksHardFiltersOrCrisisSafety() {
        val c = pool().mapIndexed { i, it -> it.copy(allowed = i % 3 != 0) }
        var p = CopyLearningProfile.EMPTY
        repeat(8) { p = echo(p, it, FeedbackAccuracy.SPOT_ON, LifeAxis.WORK_FOCUS) }
        val picks = HashSet<Int>()
        for (seed in 0L..40L) {
            for (pos in 0L..30L) {
                val recent = setOf("c1", "c2", "c4", "c5")
                val avoid = setOf(CopySpeechForm.OBSERVATION)
                val idx = weighted(c, seed, pos, recent, avoid, learning = p)
                picks += idx
                assertTrue(c[idx].allowed)
                assertTrue(c[idx].id !in recent)
                assertTrue(c[idx].form !in avoid)
                // Crisis context flattens learned scoring to the pure permutation pick.
                assertEquals(0.0, p.scoreCandidate(LifeAxis.WORK_FOCUS, CopySpeechForm.QUESTION, null, null, true), 0.0)
                assertEquals(pick(c, recent, avoid, seed, pos), weighted(c, seed, pos, recent, avoid, learning = p, crisis = true))
            }
        }
        assertTrue(picks.size > 4)
        val allBlocked = c.map { it.copy(allowed = false) }
        assertTrue(weighted(allBlocked, learning = p) in allBlocked.indices)
    }

    @Test
    fun antiBubbleCapExcludesOverSharedFormsAndAxesWithSafeFallback() {
        val c = pool()
        val hotForm = mapOf(CopySpeechForm.OBSERVATION to 5)
        val hotAxis = mapOf(LifeAxis.WORK_FOCUS to 4)
        for (seed in 0L..30L) {
            for (pos in 0L..24L) {
                val i = weighted(c, seed, pos, forms14 = hotForm, axes14 = hotAxis, total14 = 10)
                assertNotEquals(CopySpeechForm.OBSERVATION, c[i].form)
                assertNotEquals(LifeAxis.WORK_FOCUS, c[i].axis)
                // Below the 6-event floor or at exactly 35% the cap does not engage.
                val below = weighted(c, seed, pos, forms14 = hotForm, axes14 = hotAxis, total14 = 5)
                assertEquals(pick(c, seed = seed, pos = pos), below)
            }
        }
        // (2 + 1) / (7 + 1) = 0.375 > 0.35 caps; (1 + 1) / (7 + 1) = 0.25 does not.
        val capped = weighted(c, forms14 = mapOf(CopySpeechForm.QUESTION to 2), total14 = 7)
        assertNotEquals(CopySpeechForm.QUESTION, c[capped].form)
        // Every form over-shared -> cap is relaxed instead of failing.
        val all = CopySpeechForm.entries.associateWith { 9 }
        assertTrue(weighted(c, forms14 = all, total14 = 54) in c.indices)
    }

    @Test
    fun twinsWithDifferentFeedbackDivergeSharplyWhileKeepingOwnNoRepeat() {
        val c = pool()
        var a = CopyLearningProfile.EMPTY
        var b = CopyLearningProfile.EMPTY
        repeat(6) {
            a = echo(a, it, FeedbackAccuracy.SPOT_ON, LifeAxis.WORK_FOCUS, null, CopySpeechForm.QUESTION, ToneRegister.WARM)
            b = echo(b, it, FeedbackAccuracy.SPOT_ON, LifeAxis.BONDS_WARMTH, null, CopySpeechForm.CONTRAST, ToneRegister.PRECISE)
        }
        fun simulate(profile: CopyLearningProfile, seed: Long): List<Int> {
            val used = ArrayList<Int>()
            var lastForm: CopySpeechForm? = null
            for (day in 0 until 10) {
                val recent = used.map { "c$it" }.toSet()
                val idx = weighted(c, seed, day.toLong(), recent, setOfNotNull(lastForm), learning = profile)
                assertTrue(idx !in used)
                assertNotEquals(lastForm, c[idx].form)
                used += idx
                lastForm = c[idx].form
            }
            return used
        }
        var differing = 0
        var total = 0
        for (seed in 0L until 60L) {
            val ra = simulate(a, seed)
            val rb = simulate(b, seed)
            differing += ra.indices.count { ra[it] != rb[it] }
            total += ra.size
        }
        val ratio = differing.toDouble() / total
        assertTrue("twin divergence $ratio", ratio >= 0.85)
    }

    @Test
    fun dailyPersonalContextEnforcesScienceArcanaInvariantAndConverts() {
        fun ctx(mode: String, arcana: Int?, crisis: Boolean = false) = DailyPersonalContext(
            personSeed = 1L, birthEpochDay = 8_000, localEpochDay = 20_000, phaseIndex = 2, lunarDay = 9,
            illumination = 0.5, daysToReturn = null, physicalPct = 10, emotionalPct = -20, intellectualPct = 30,
            physicalRising = true, emotionalRising = false, intellectualRising = true,
            criticalChannels = emptySet(), dominantTrigger = CycleTrigger.PHYSICAL, polarity = EnergyPolarity.RISE,
            windowKey = "day", perceptionModeKey = mode, voiceKey = "calm", calibrationStateKey = null,
            dailyArcanaIndex = arcana, dailyArcanaIsCrisis = crisis,
        )
        val mystic = ctx("MYSTIC", 13, crisis = true)
        assertEquals(DailyCopyContext(1L, 8_000, 20_000, 13, true), mystic.toDailyCopyContext())
        assertTrue(mystic.toCopyMood().hasCrisis)
        assertFalse(ctx("SCIENCE", null).toCopyMood().hasCrisis)
        var threw = false
        try {
            ctx("SCIENCE", 5)
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
        val line = TaggedCopyLine("id", "text", CopySpeechForm.QUESTION, LifeAxis.WORK_FOCUS, ToneRegister.WARM)
        assertEquals(CycleTrigger.SKY_PHASE, line.trigger)
        assertTrue(line.compact)
    }
}
