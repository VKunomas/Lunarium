package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarBreathingCatalogTest {
    @Test
    fun protocolsMatchSpecificationTimingsAndFlags() {
        val sleep = LunarBreathingEngine.protocolFor(BreathingModeId.LUNAR_SLEEP)
        assertEquals(listOf(4_000L, 7_000L, 8_000L), sleep.segments.map { it.durationMs })
        assertEquals(4, sleep.defaultCycles)
        assertTrue(sleep.ultraDimOled)
        assertFalse(sleep.quarterBeam)

        val sos = LunarBreathingEngine.protocolFor(BreathingModeId.ANXIETY_RESET)
        assertEquals(listOf(2_600L, 1_100L, 6_300L), sos.segments.map { it.durationMs })
        assertEquals(6, sos.defaultCycles)
        assertEquals(60_000L, sos.totalDurationMs)
        assertFalse(sos.ultraDimOled)
        assertFalse(sos.quarterBeam)

        val focus = LunarBreathingEngine.protocolFor(BreathingModeId.CLEAR_FOCUS)
        assertEquals(listOf(4_000L, 4_000L, 4_000L, 4_000L), focus.segments.map { it.durationMs })
        assertEquals(4, focus.defaultCycles)
        assertFalse(focus.ultraDimOled)
        assertTrue(focus.quarterBeam)

        val impulse = LunarBreathingEngine.protocolFor(BreathingModeId.MORNING_IMPULSE)
        assertEquals(listOf(3_000L, 1_000L, 2_000L), impulse.segments.map { it.durationMs })
        assertEquals(8, impulse.defaultCycles)
        assertFalse(impulse.ultraDimOled)
        assertFalse(impulse.quarterBeam)
    }

    @Test
    fun smoothSigmoidIsClampedAndMonotonic() {
        assertEquals(0f, LunarBreathingEngine.smoothSigmoid(-0.5f), 1e-5f)
        assertEquals(0f, LunarBreathingEngine.smoothSigmoid(0f), 1e-5f)
        assertEquals(0.5f, LunarBreathingEngine.smoothSigmoid(0.5f), 1e-5f)
        assertEquals(1f, LunarBreathingEngine.smoothSigmoid(1f), 1e-5f)
        assertEquals(1f, LunarBreathingEngine.smoothSigmoid(2f), 1e-5f)

        var prev = 0f
        for (step in 0..20) {
            val cur = LunarBreathingEngine.smoothSigmoid(step / 20f)
            assertTrue(cur >= prev)
            prev = cur
        }
    }

    @Test
    fun evaluateFrameTracksDoubleInhaleAndCompletionContinuously() {
        val sos = LunarBreathingEngine.protocolFor(BreathingModeId.ANXIETY_RESET)

        val start = LunarBreathingEngine.evaluateFrame(sos, 0L)
        assertEquals(BreathPhaseKind.INHALE, start.kind)
        assertEquals(0f, start.breathLevel, 1e-4f)
        assertEquals(0, start.cycleIndex)
        assertEquals(3, start.remainingSecInSegment)
        assertFalse(start.isCompleted)

        val beforeTopUp = LunarBreathingEngine.evaluateFrame(sos, 2_599L)
        assertEquals(BreathPhaseKind.INHALE, beforeTopUp.kind)
        assertTrue(beforeTopUp.breathLevel in 0.78f..0.80f)

        val topUpStart = LunarBreathingEngine.evaluateFrame(sos, 2_600L)
        assertEquals(BreathPhaseKind.INHALE_TOP_UP, topUpStart.kind)
        assertEquals(0.80f, topUpStart.breathLevel, 1e-4f)

        val exhaleStart = LunarBreathingEngine.evaluateFrame(sos, 3_700L)
        assertEquals(BreathPhaseKind.EXHALE, exhaleStart.kind)
        assertEquals(1.0f, exhaleStart.breathLevel, 1e-4f)

        val nextCycle = LunarBreathingEngine.evaluateFrame(sos, 10_000L)
        assertEquals(1, nextCycle.cycleIndex)
        assertEquals(BreathPhaseKind.INHALE, nextCycle.kind)

        val done = LunarBreathingEngine.evaluateFrame(sos, 60_000L)
        assertTrue(done.isCompleted)
        assertEquals(0f, done.breathLevel, 1e-4f)
        assertEquals(0, done.remainingSecInSegment)
        assertEquals(5, done.cycleIndex)
    }

    @Test
    fun evaluateFrameHandlesHoldFullAndHoldEmptyInBoxBreathing() {
        val box = LunarBreathingEngine.protocolFor(BreathingModeId.CLEAR_FOCUS)
        val holdFull = LunarBreathingEngine.evaluateFrame(box, 5_500L)
        assertEquals(BreathPhaseKind.HOLD_FULL, holdFull.kind)
        assertEquals(1f, holdFull.breathLevel, 1e-5f)

        val holdEmpty = LunarBreathingEngine.evaluateFrame(box, 14_000L)
        assertEquals(BreathPhaseKind.HOLD_EMPTY, holdEmpty.kind)
        assertEquals(0f, holdEmpty.breathLevel, 1e-5f)
    }

    @Test
    fun breathingVisualThemesHaveDistinctKeysAndRuEnTitles() {
        val themes = BreathingVisualTheme.entries
        assertEquals(3, themes.size)
        assertEquals(setOf("lunar_lotus", "star_pollen", "tidal_orbits"), themes.map { it.key }.toSet())

        for (theme in themes) {
            assertTrue(theme.titleRu.isNotBlank())
            assertTrue(theme.titleEn.isNotBlank())
            assertEquals(theme.titleRu, theme.title(isRu = true))
            assertEquals(theme.titleEn, theme.title(isRu = false))
            assertEquals(theme, BreathingVisualTheme.fromKey(theme.key))
        }

        assertEquals(BreathingVisualTheme.LUNAR_LOTUS, BreathingVisualTheme.fromKey(null))
        assertEquals(BreathingVisualTheme.LUNAR_LOTUS, BreathingVisualTheme.fromKey("unknown"))
    }
}
