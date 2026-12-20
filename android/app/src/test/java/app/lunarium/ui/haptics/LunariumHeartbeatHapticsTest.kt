package app.lunarium.ui.haptics

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LunariumHeartbeatHapticsTest {

    @Test
    fun launchAndSubtleSpecs_useCrispWaveformAndErmFallback() {
        val launch = LunariumHeartbeatHaptics.specFor(HeartbeatStrength.LAUNCH)
        val subtle = LunariumHeartbeatHaptics.specFor(HeartbeatStrength.SUBTLE)

        assertEquals(115, LunariumHeartbeatHaptics.INTER_BEAT_GAP_MS)

        listOf("LAUNCH" to launch, "SUBTLE" to subtle).forEach { (name, spec) ->
            assertEquals("$name timings size", 4, spec.timingsMs.size)
            assertEquals("$name amplitudes size", 4, spec.amplitudes.size)
            assertEquals("$name fallback size", 4, spec.fallbackTimingsMs.size)
            assertEquals("$name starts at 0ms", 0L, spec.timingsMs[0])
            assertEquals("$name gap matches timings", spec.interBeatGapMs.toLong(), spec.timingsMs[2])
            assertEquals("$name gap matches fallback", spec.interBeatGapMs.toLong(), spec.fallbackTimingsMs[2])
            assertEquals("$name pause amplitude zero", 0, spec.amplitudes[0])
            assertEquals("$name gap amplitude zero", 0, spec.amplitudes[2])

            assertTrue("$name lub duration > dub duration", spec.timingsMs[1] > spec.timingsMs[3])
            assertTrue("$name lub amplitude > dub amplitude", spec.amplitudes[1] > spec.amplitudes[3])
            assertTrue("$name fallback lub > dub", spec.fallbackTimingsMs[1] > spec.fallbackTimingsMs[3])
            assertTrue("$name amplitudes in 1..255", spec.amplitudes[1] in 1..255 && spec.amplitudes[3] in 1..255)
        }

        assertArrayEquals(longArrayOf(0L, 32L, 115L, 22L), launch.timingsMs)
        assertArrayEquals(intArrayOf(0, 235, 0, 165), launch.amplitudes)
        assertArrayEquals(longArrayOf(0L, 24L, 115L, 18L), launch.fallbackTimingsMs)

        assertArrayEquals(longArrayOf(0L, 24L, 115L, 16L), subtle.timingsMs)
        assertArrayEquals(intArrayOf(0, 135, 0, 95), subtle.amplitudes)
        assertArrayEquals(longArrayOf(0L, 18L, 115L, 14L), subtle.fallbackTimingsMs)

        assertTrue(subtle.timingsMs[1] < launch.timingsMs[1])
        assertTrue(subtle.timingsMs[3] < launch.timingsMs[3])
        assertTrue(subtle.amplitudes[1] < launch.amplitudes[1])
        assertTrue(subtle.amplitudes[3] < launch.amplitudes[3])
        assertTrue(subtle.fallbackTimingsMs[1] < launch.fallbackTimingsMs[1])
        assertTrue(subtle.fallbackTimingsMs[3] < launch.fallbackTimingsMs[3])
    }

    @Test
    fun reducedMotionTap_staysSoftAndSingleBeat() {
        assertEquals(20L, LunariumHeartbeatHaptics.REDUCED_MOTION_DURATION_MS)
        assertEquals(95, LunariumHeartbeatHaptics.REDUCED_MOTION_AMPLITUDE)
        assertEquals(0.40f, LunariumHeartbeatHaptics.REDUCED_MOTION_SCALE, 1e-6f)
        assertTrue(LunariumHeartbeatHaptics.REDUCED_MOTION_AMPLITUDE < LunariumHeartbeatHaptics.SUBTLE_SPEC.amplitudes[1])
    }

    @Test
    fun launchBreathIntensity_isSinglePeakVelvetyEnvelope() {
        assertEquals(1_650f, LunariumHeartbeatHaptics.LAUNCH_BREATH_DURATION_MS, 1e-6f)
        assertEquals(520f, LunariumHeartbeatHaptics.LAUNCH_BREATH_RISE_MS, 1e-6f)
        assertEquals(1_700f, LunariumHeartbeatHaptics.LAUNCH_BREATH_WINDOW_MS, 1e-6f)

        assertEquals(0f, LunariumHeartbeatHaptics.launchBreathIntensity(-10f, reducedMotion = false), 1e-6f)
        assertEquals(0f, LunariumHeartbeatHaptics.launchBreathIntensity(0f, reducedMotion = false), 1e-6f)
        assertEquals(1.0f, LunariumHeartbeatHaptics.launchBreathIntensity(520f, reducedMotion = false), 1e-5f)
        assertEquals(0f, LunariumHeartbeatHaptics.launchBreathIntensity(1_650f, reducedMotion = false), 1e-6f)
        assertEquals(0f, LunariumHeartbeatHaptics.launchBreathIntensity(1_700f, reducedMotion = false), 1e-6f)
        assertEquals(0f, LunariumHeartbeatHaptics.launchBreathIntensity(Float.NaN, reducedMotion = false), 1e-6f)

        // Strictly monotonic inhale over 0..520ms.
        var prev = LunariumHeartbeatHaptics.launchBreathIntensity(0f, reducedMotion = false)
        for (ms in 10..520 step 10) {
            val v = LunariumHeartbeatHaptics.launchBreathIntensity(ms.toFloat(), reducedMotion = false)
            assertTrue("Inhale not strictly rising at ${ms}ms: $v <= $prev", v > prev)
            prev = v
        }

        // Strictly monotonic exhale over 520..1650ms (single peak, zero double-peak flicker).
        for (ms in 530..1_650 step 10) {
            val v = LunariumHeartbeatHaptics.launchBreathIntensity(ms.toFloat(), reducedMotion = false)
            assertTrue("Exhale not strictly falling at ${ms}ms: $v >= $prev", v < prev)
            prev = v
        }

        // Bounded in [0, 1] and strictly zero under reducedMotion across the full window.
        for (ms in 0..1_700 step 10) {
            val v = LunariumHeartbeatHaptics.launchBreathIntensity(ms.toFloat(), reducedMotion = false)
            assertTrue("Intensity out of [0, 1] at ${ms}ms: $v", v in 0f..1f)
            assertEquals(
                "Reduced motion must stay zero at ${ms}ms",
                0f,
                LunariumHeartbeatHaptics.launchBreathIntensity(ms.toFloat(), reducedMotion = true),
                1e-6f,
            )
        }
    }

    @Test
    fun welcomeHeartbeatBridge_incrementsSequenceMonotonically() {
        val before = WelcomeHeartbeatBridge.pulseSeq.value
        WelcomeHeartbeatBridge.notifyLaunchHeartbeat()
        val after = WelcomeHeartbeatBridge.pulseSeq.value
        assertEquals(before + 1, after)
    }
}
