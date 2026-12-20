package app.lunarium.ui.components

import app.lunarium.domain.astronomy.SkyDomeMath
import app.lunarium.ui.sky.SkyCompassHeading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyDomeCompassZoomResetTest {

    @Test
    fun `never auto resets near or below horizon without first looking up`() {
        val zoomedFov = 32.0
        for (pitch in listOf(11.9, 5.0, 2.0, 0.0, -5.0, -6.0, -12.0, -25.0, -45.0)) {
            val (s1, t1) = shouldAutoResetCompassZoom(CompassZoomResetState(), true, zoomedFov, pitch, 1000L)
            assertFalse("Unexpected trigger at pitch=$pitch on first sample", t1)
            assertTrue("Expected armed=true at pitch=$pitch", s1.armed)
            assertFalse("Must not latch hadLookedUp below +12 deg (pitch=$pitch)", s1.hadLookedUp)
            assertNull("Expected no dwell timer at pitch=$pitch", s1.loweredSinceMs)

            val (s2, t2) = shouldAutoResetCompassZoom(s1, true, zoomedFov, pitch, 2500L)
            assertFalse("Unexpected trigger at pitch=$pitch after 1.5s", t2)
            assertTrue(s2.armed)
            assertFalse(s2.hadLookedUp)
            assertNull(s2.loweredSinceMs)

            val (s3, t3) = shouldAutoResetCompassZoom(s2, true, zoomedFov, pitch, 5000L)
            assertFalse("Unexpected trigger at pitch=$pitch after 4s", t3)
            assertTrue(s3.armed)
            assertFalse(s3.hadLookedUp)
            assertNull(s3.loweredSinceMs)
        }

        // Moving across horizon and further down without looking up never triggers
        var state = CompassZoomResetState()
        for ((pitch, t) in listOf(0.0 to 1000L, -6.0 to 1500L, -12.0 to 2500L, -25.0 to 4000L)) {
            val (next, triggered) = shouldAutoResetCompassZoom(state, true, zoomedFov, pitch, t)
            assertFalse("Unexpected trigger sweeping pitch=$pitch at t=$t", triggered)
            assertTrue(next.armed)
            assertFalse(next.hadLookedUp)
            assertNull(next.loweredSinceMs)
            state = next
        }
    }

    @Test
    fun `looked up above 12 deg latches hysteresis and triggers at plus 2 deg after 180ms`() {
        val zoomedFov = 30.0
        val (up, upTrig) = shouldAutoResetCompassZoom(CompassZoomResetState(), true, zoomedFov, 12.0, 500L)
        assertFalse(upTrig)
        assertTrue(up.hadLookedUp)
        assertNull(up.loweredSinceMs)

        // Above +2° stays latched without starting timer
        val (mid, midTrig) = shouldAutoResetCompassZoom(up, true, zoomedFov, 2.5, 900L)
        assertFalse(midTrig)
        assertTrue(mid.hadLookedUp)
        assertNull(mid.loweredSinceMs)

        // At +2.0° timer starts
        val (s0, t0) = shouldAutoResetCompassZoom(mid, true, zoomedFov, 2.0, 1000L)
        assertFalse(t0)
        assertTrue(s0.hadLookedUp)
        assertEquals(1000L, s0.loweredSinceMs)

        // 179 ms is too short
        val (s1, t1) = shouldAutoResetCompassZoom(s0, true, zoomedFov, 0.5, 1179L)
        assertFalse(t1)
        assertTrue(s1.hadLookedUp)
        assertEquals(1000L, s1.loweredSinceMs)

        // Exactly 180 ms triggers and disarms
        val (s2, t2) = shouldAutoResetCompassZoom(s1, true, zoomedFov, 2.0, 1180L)
        assertTrue(t2)
        assertFalse(s2.armed)
        assertFalse(s2.hadLookedUp)
        assertNull(s2.loweredSinceMs)
    }

    @Test
    fun `brief dip resets dwell timer while preserving hadLookedUp latch`() {
        val latched = CompassZoomResetState(loweredSinceMs = null, armed = true, hadLookedUp = true)
        val (s0, _) = shouldAutoResetCompassZoom(latched, true, 30.0, 1.0, 1000L)
        assertEquals(1000L, s0.loweredSinceMs)

        val (s1, t1) = shouldAutoResetCompassZoom(s0, true, 30.0, 3.0, 1120L)
        assertFalse(t1)
        assertNull(s1.loweredSinceMs)
        assertTrue(s1.hadLookedUp)

        val (s2, t2) = shouldAutoResetCompassZoom(s1, true, 30.0, 1.0, 1300L)
        assertFalse(t2)
        assertEquals(1300L, s2.loweredSinceMs)
        assertTrue(s2.hadLookedUp)
    }

    @Test
    fun `disarmed after reset stays disarmed until raised above plus 6 deg`() {
        val disarmed = CompassZoomResetState(loweredSinceMs = null, armed = false, hadLookedUp = false)
        val (s1, t1) = shouldAutoResetCompassZoom(disarmed, true, 30.0, -10.0, 2000L)
        assertFalse(t1)
        assertFalse(s1.armed)

        val (s2, t2) = shouldAutoResetCompassZoom(s1, true, 30.0, 6.0, 3000L)
        assertFalse(t2)
        assertFalse(s2.armed)

        // Rearms just above +6° without latching hadLookedUp (< +12°)
        val (s3, t3) = shouldAutoResetCompassZoom(s2, true, 30.0, 6.5, 3500L)
        assertFalse(t3)
        assertTrue(s3.armed)
        assertFalse(s3.hadLookedUp)

        // Without looking up to >= +12°, even deep below horizon never triggers auto-reset
        val (s4, t4) = shouldAutoResetCompassZoom(s3, true, 30.0, -6.5, 4000L)
        assertFalse(t4)
        assertNull(s4.loweredSinceMs)
        val (s5, t5) = shouldAutoResetCompassZoom(s4, true, 30.0, -25.0, 5500L)
        assertFalse(t5)
        assertNull(s5.loweredSinceMs)
        assertTrue(s5.armed)
        assertFalse(s5.hadLookedUp)

        // Rearming at >= +12° also latches hadLookedUp
        val (s6, _) = shouldAutoResetCompassZoom(disarmed, true, 30.0, 14.0, 6000L)
        assertTrue(s6.armed)
        assertTrue(s6.hadLookedUp)
        val (s7, t7) = shouldAutoResetCompassZoom(s6, true, 30.0, 1.0, 6200L)
        assertFalse(t7)
        val (_, t8) = shouldAutoResetCompassZoom(s7, true, 30.0, 1.0, 6380L)
        assertTrue(t8)
    }

    @Test
    fun `compass heading preserves unclamped rawAltDeg for zoom reset`() {
        val legacy = SkyCompassHeading(120.0, 12.5)
        assertEquals(12.5, legacy.rawAltDeg, 1e-9)

        val unclampedPitch = -12.0
        val clampedAlt = SkyDomeMath.clampCompassSensorAlt(unclampedPitch)
        assertEquals(SkyDomeMath.MIN_COMPASS_SENSOR_ALT_DEG, clampedAlt, 1e-9)
        assertTrue("Expected rawAltDeg strictly below clamped sensor floor", unclampedPitch < clampedAlt)

        val heading = SkyCompassHeading(azDeg = 180.0, altDeg = clampedAlt, rawAltDeg = unclampedPitch)
        assertEquals(clampedAlt, heading.altDeg, 1e-9)
        assertEquals(unclampedPitch, heading.rawAltDeg, 1e-9)

        // Zooming while pointed below horizon never triggers auto-reset without looking up first
        val (sNoUp, tNoUp) = shouldAutoResetCompassZoom(CompassZoomResetState(), true, 30.0, heading.rawAltDeg, 1000L)
        assertFalse(tNoUp)
        assertNull(sNoUp.loweredSinceMs)
        val (_, tNoUpLater) = shouldAutoResetCompassZoom(sNoUp, true, 30.0, heading.rawAltDeg, 2500L)
        assertFalse(tNoUpLater)

        // After looking up >= +12°, lowering to unclamped rawAltDeg triggers after 180ms
        val (latched, _) = shouldAutoResetCompassZoom(sNoUp, true, 30.0, 12.5, 3000L)
        assertTrue(latched.hadLookedUp)
        val (s0, t0) = shouldAutoResetCompassZoom(latched, true, 30.0, heading.rawAltDeg, 3500L)
        assertFalse(t0)
        val (_, t1) = shouldAutoResetCompassZoom(s0, true, 30.0, heading.rawAltDeg, 3680L)
        assertTrue(t1)
    }

    @Test
    fun `wide fov resets state cleanly and compass off never triggers reset`() {
        val wideFov = SkyDomeMath.DEFAULT_ATLAS_FOV_DEG
        val active = CompassZoomResetState(loweredSinceMs = 900L, armed = false, hadLookedUp = true)
        val (sWide, tWide) = shouldAutoResetCompassZoom(active, true, wideFov, -40.0, 1000L)
        assertFalse(tWide)
        assertTrue(sWide.armed)
        assertFalse(sWide.hadLookedUp)
        assertNull(sWide.loweredSinceMs)
        val (_, tWideAfter) = shouldAutoResetCompassZoom(sWide, true, wideFov - 1.5, -40.0, 3000L)
        assertFalse(tWideAfter)

        val (sOff, tOff) = shouldAutoResetCompassZoom(active, false, 28.0, -40.0, 1000L)
        assertFalse(tOff)
        assertTrue(sOff.armed)
        assertFalse(sOff.hadLookedUp)
        assertNull(sOff.loweredSinceMs)
        val (_, tOffAfter) = shouldAutoResetCompassZoom(sOff, false, 28.0, -40.0, 3000L)
        assertFalse(tOffAfter)
    }
}
