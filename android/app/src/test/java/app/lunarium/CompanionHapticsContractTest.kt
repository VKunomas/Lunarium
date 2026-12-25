package app.lunarium

import app.lunarium.domain.astronomy.BreathingVibrationLevel
import app.lunarium.ui.haptics.CompanionHaptics
import app.lunarium.ui.haptics.TactileMoment
import app.lunarium.ui.haptics.TactileStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanionHapticsContractTest {

    @Test
    fun silentMomentProducesEmptySilentPatternForAllStyles() {
        for (style in TactileStyle.entries) {
            val spec = CompanionHaptics.patternFor(style, TactileMoment.SILENT)
            assertTrue("Expected silent flag for $style", spec.isSilent)
            assertTrue("Expected empty durations for $style", spec.durationsMs.isEmpty())
            assertTrue("Expected empty amplitudes for $style", spec.amplitudes.isEmpty())
            assertFalse("Expected usesPrimitives=false for SILENT", spec.usesPrimitives)
        }
    }

    @Test
    fun allNonSilentPatternsAreWellFormedAndWithinCalmBounds() {
        for (style in TactileStyle.entries) {
            for (moment in TactileMoment.entries) {
                if (moment == TactileMoment.SILENT) continue
                val spec = CompanionHaptics.patternFor(style, moment)
                assertFalse("$style/$moment should not be silent", spec.isSilent)
                assertTrue("$style/$moment durations must be non-empty", spec.durationsMs.isNotEmpty())
                assertEquals("$style/$moment durations and amplitudes length mismatch", spec.durationsMs.size, spec.amplitudes.size)
                assertEquals("$style/$moment should lead with zero delay", 0L, spec.durationsMs[0])
                assertEquals("$style/$moment should lead with zero amplitude", 0, spec.amplitudes[0])
                assertTrue("$style/$moment max amplitude must stay calm (<=160)", spec.maxAmplitude in 1..160)
                assertTrue("$style/$moment active duration must stay calm (<=220ms)", spec.activeDurationMs in 4L..220L)
                for (i in spec.durationsMs.indices) {
                    if (i % 2 == 1) {
                        assertTrue("$style/$moment single pulse too long: ${spec.durationsMs[i]}ms", spec.durationsMs[i] in 4L..100L)
                        assertTrue("$style/$moment active pulse amplitude must be >0", spec.amplitudes[i] > 0)
                    } else if (i > 0) {
                        assertEquals("$style/$moment pause amplitude must be 0", 0, spec.amplitudes[i])
                    }
                }
            }
        }
    }

    @Test
    fun matchNeutralIsGentlerAndShorterThanMatchHit() {
        for (style in TactileStyle.entries) {
            val neutral = CompanionHaptics.patternFor(style, TactileMoment.MATCH_NEUTRAL)
            val hit = CompanionHaptics.patternFor(style, TactileMoment.MATCH_HIT)
            assertTrue("$style neutral must be shorter than hit", neutral.activeDurationMs < hit.activeDurationMs)
            assertTrue("$style neutral must be quieter than hit", neutral.maxAmplitude < hit.maxAmplitude)
            assertEquals("$style neutral should be a single quiet tick (no punitive buzz)", 2, neutral.durationsMs.size)
            assertTrue("$style neutral duration <= 20ms", neutral.activeDurationMs <= 20L)
            assertTrue("$style neutral amplitude <= 115", neutral.maxAmplitude <= 115)
        }
    }

    @Test
    fun flowerAndCrystalDifferMeaningfullyAcrossKeyMoments() {
        for (moment in listOf(
            TactileMoment.WAKE_FROM_SLEEP,
            TactileMoment.RITUAL_MILESTONE,
            TactileMoment.EXACT_MATCH,
            TactileMoment.MATCH_HIT,
        )) {
            val flower = CompanionHaptics.patternFor(TactileStyle.FLOWER_ORGANIC, moment)
            val crystal = CompanionHaptics.patternFor(TactileStyle.CRYSTAL_GLASS, moment)
            assertNotEquals("Expected distinct patterns for $moment", flower, crystal)
            assertTrue(
                "Expected organic flower active duration to exceed crisp crystal ticks for $moment",
                flower.activeDurationMs > crystal.activeDurationMs,
            )
        }
    }

    @Test
    fun intensityAndProgressScalingRespectOffSoftAndStrong() {
        val spec = CompanionHaptics.patternFor(TactileStyle.FLOWER_ORGANIC, TactileMoment.MATCH_HIT)
        assertEquals(0f, CompanionHaptics.scaleFactor(TactileMoment.MATCH_HIT, BreathingVibrationLevel.OFF, 0.5f), 0.001f)
        assertEquals(0f, CompanionHaptics.scaleFactor(TactileMoment.SILENT, BreathingVibrationLevel.STRONG, 1f), 0.001f)

        val softScale = CompanionHaptics.scaleFactor(TactileMoment.MATCH_HIT, BreathingVibrationLevel.SOFT, 0.5f)
        val strongScale = CompanionHaptics.scaleFactor(TactileMoment.MATCH_HIT, BreathingVibrationLevel.STRONG, 0.5f)
        assertEquals(0.80f, softScale, 0.001f)
        assertEquals(1.0f, strongScale, 0.001f)

        val offAmps = CompanionHaptics.scaledAmplitudes(spec, 0f)
        assertTrue(offAmps.all { it == 0 })

        val softAmps = CompanionHaptics.scaledAmplitudes(spec, softScale)
        val strongAmps = CompanionHaptics.scaledAmplitudes(spec, strongScale)
        assertTrue(softAmps.max() < strongAmps.max())
        assertTrue(softAmps.filterIndexed { i, _ -> i % 2 == 1 }.all { it in 78..215 })
        assertTrue(strongAmps.filterIndexed { i, _ -> i % 2 == 1 }.all { it in 78..215 })

        val inhaleStart = CompanionHaptics.scaleFactor(TactileMoment.BREATH_INHALE_STEP, BreathingVibrationLevel.SOFT, 0f)
        val inhaleEnd = CompanionHaptics.scaleFactor(TactileMoment.BREATH_INHALE_STEP, BreathingVibrationLevel.SOFT, 1f)
        assertTrue("Inhale should swell gently with progress", inhaleEnd > inhaleStart)

        val exhaleStart = CompanionHaptics.scaleFactor(TactileMoment.BREATH_EXHALE_STEP, BreathingVibrationLevel.SOFT, 0f)
        val exhaleEnd = CompanionHaptics.scaleFactor(TactileMoment.BREATH_EXHALE_STEP, BreathingVibrationLevel.SOFT, 1f)
        assertTrue("Exhale should soften gently with progress", exhaleEnd < exhaleStart)
    }

    @Test
    fun energyPulseAndAcceptedAreDistinctGentleAndNonSilent() {
        for (moment in listOf(TactileMoment.ENERGY_PULSE, TactileMoment.ENERGY_ACCEPTED)) {
            val flower = CompanionHaptics.patternFor(TactileStyle.FLOWER_ORGANIC, moment)
            val crystal = CompanionHaptics.patternFor(TactileStyle.CRYSTAL_GLASS, moment)
            assertFalse("Flower $moment must not be silent", flower.isSilent)
            assertFalse("Crystal $moment must not be silent", crystal.isSilent)
            assertNotEquals("Flower and Crystal must differ for $moment", flower, crystal)
            assertTrue("Flower $moment should be warmer/longer than Crystal", flower.activeDurationMs > crystal.activeDurationMs)
            assertTrue("Flower $moment amplitude must stay calm", flower.maxAmplitude in 1..160)
            assertTrue("Crystal $moment amplitude must stay calm", crystal.maxAmplitude in 1..160)
        }
        for (style in TactileStyle.entries) {
            val pulse = CompanionHaptics.patternFor(style, TactileMoment.ENERGY_PULSE)
            val accepted = CompanionHaptics.patternFor(style, TactileMoment.ENERGY_ACCEPTED)
            assertEquals("$style ENERGY_PULSE should be a single calm pulse", 2, pulse.durationsMs.size)
            assertEquals("$style ENERGY_ACCEPTED should be a two-pulse acceptance", 4, accepted.durationsMs.size)
            assertTrue("$style ENERGY_ACCEPTED gap must be >= 60ms for crisp double-tap", accepted.durationsMs[2] >= 60L)
            assertTrue("$style ENERGY_ACCEPTED tap 1 must be active", accepted.durationsMs[1] >= 4L && accepted.amplitudes[1] > 0)
            assertTrue("$style ENERGY_ACCEPTED tap 2 must be active", accepted.durationsMs[3] >= 4L && accepted.amplitudes[3] > 0)
            assertTrue("$style ENERGY_ACCEPTED should exceed pulse duration", accepted.activeDurationMs > pulse.activeDurationMs)
            assertTrue("$style ENERGY_ACCEPTED should exceed pulse amplitude", accepted.maxAmplitude > pulse.maxAmplitude)
        }
        // Stronger warmth feel while staying inside calm bounds (<=160, <=220ms).
        val flPulse = CompanionHaptics.patternFor(TactileStyle.FLOWER_ORGANIC, TactileMoment.ENERGY_PULSE)
        val crPulse = CompanionHaptics.patternFor(TactileStyle.CRYSTAL_GLASS, TactileMoment.ENERGY_PULSE)
        val flAcc = CompanionHaptics.patternFor(TactileStyle.FLOWER_ORGANIC, TactileMoment.ENERGY_ACCEPTED)
        val crAcc = CompanionHaptics.patternFor(TactileStyle.CRYSTAL_GLASS, TactileMoment.ENERGY_ACCEPTED)
        assertTrue("Flower ENERGY_PULSE should feel unmistakably warm", flPulse.maxAmplitude >= 100 && flPulse.activeDurationMs >= 40L)
        assertTrue("Crystal ENERGY_PULSE should feel crisp and present", crPulse.maxAmplitude >= 90 && crPulse.activeDurationMs >= 12L)
        assertTrue("Flower ENERGY_ACCEPTED should feel unmistakably warm", flAcc.maxAmplitude >= 150 && flAcc.activeDurationMs >= 90L)
        assertTrue("Crystal ENERGY_ACCEPTED should feel crisp and resonant", crAcc.maxAmplitude >= 150 && crAcc.activeDurationMs >= 38L)
    }

    @Test
    fun glideTickIsDistinctDoublePulseBetweenFlowerAndCrystal() {
        val flower = CompanionHaptics.patternFor(TactileStyle.FLOWER_ORGANIC, TactileMoment.GLIDE_TICK)
        val crystal = CompanionHaptics.patternFor(TactileStyle.CRYSTAL_GLASS, TactileMoment.GLIDE_TICK)
        assertNotEquals("Flower and Crystal GLIDE_TICK should differ", flower, crystal)
        assertEquals(4, flower.durationsMs.size)
        assertEquals(4, crystal.durationsMs.size)
        assertTrue("Flower GLIDE_TICK should be warmer/longer than Crystal", flower.activeDurationMs > crystal.activeDurationMs)
        assertTrue("Flower GLIDE_TICK matches velvety double-drop", flower.durationsMs[1] == 18L && flower.amplitudes[1] == 118 && flower.durationsMs[3] == 12L && flower.amplitudes[3] == 86)
        assertTrue("Crystal GLIDE_TICK matches crisp glass facet", crystal.durationsMs[1] == 10L && crystal.amplitudes[1] == 120 && crystal.durationsMs[3] == 9L && crystal.amplitudes[3] == 98)
    }

    @Test
    fun dialogueNodIsWarmDoublePulseQuieterThanMatchHit() {
        val flower = CompanionHaptics.patternFor(TactileStyle.FLOWER_ORGANIC, TactileMoment.DIALOGUE_NOD)
        val crystal = CompanionHaptics.patternFor(TactileStyle.CRYSTAL_GLASS, TactileMoment.DIALOGUE_NOD)
        assertNotEquals("Flower and Crystal DIALOGUE_NOD should differ", flower, crystal)
        assertTrue("Flower DIALOGUE_NOD should be warmer/longer than Crystal", flower.activeDurationMs > crystal.activeDurationMs)
        for (style in TactileStyle.entries) {
            val nod = CompanionHaptics.patternFor(style, TactileMoment.DIALOGUE_NOD)
            val hit = CompanionHaptics.patternFor(style, TactileMoment.MATCH_HIT)
            assertFalse("$style DIALOGUE_NOD must not be silent", nod.isSilent)
            assertEquals("$style DIALOGUE_NOD must be a double pulse", 4, nod.durationsMs.size)
            assertTrue("$style DIALOGUE_NOD must be quieter than MATCH_HIT", nod.maxAmplitude < hit.maxAmplitude)
            assertTrue("$style DIALOGUE_NOD must be shorter than MATCH_HIT", nod.activeDurationMs < hit.activeDurationMs)
            assertTrue("$style DIALOGUE_NOD must stay within calm bounds", nod.maxAmplitude in 1..160 && nod.activeDurationMs in 4L..100L)
        }
    }
}
