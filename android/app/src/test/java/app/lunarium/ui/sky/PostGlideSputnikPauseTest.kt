package app.lunarium.ui.sky

import app.lunarium.data.UserProfileState
import app.lunarium.domain.astronomy.PerceptionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PostGlideSputnikPauseTest {
    /** Mirrors `passSec` computation in StarSkyCanvas. */
    private fun passSec(activeSec: Float, offset: Float): Float = (activeSec - offset).coerceAtLeast(0f)

    @Test
    fun postGlideOffsetKeepsPassClockAtZeroUntilSputnikStartsFivePointSevenFiveSecAfterLanding() {
        assertEquals(5.75f, POST_GLIDE_SPUTNIK_PAUSE_SEC, 0f)
        for (landing in listOf(0f, 3.3f, 17.9f, 120f)) {
            val offset = computePostGlidePassClockOffsetSec(landing)
            assertEquals(landing + 3.75f, offset, 1e-4f)
            assertEquals(0f, passSec(landing, offset), 0f)
            assertEquals(0f, passSec(landing + 3.75f, offset), 1e-4f)
            assertEquals(STARTUP_SPUTNIK_MORATORIUM_SEC, passSec(landing + POST_GLIDE_SPUTNIK_PAUSE_SEC, offset), 1e-4f)
            assertEquals(2.0f, passSec(landing + 5.75f, offset), 1e-4f)
        }
    }

    @Test
    fun sputnikPremiereStartsOnlyAfterPauseWhenFirstLaunch() {
        val prevSalt = SkySessionClock.sessionSalt
        val prevFirst = SkySessionClock.isFirstLaunchToday
        val prevSessionFirst = SkySessionClock.sessionFirstLaunchToday
        try {
            SkySessionClock.sessionSalt = 42
            SkySessionClock.forceFirstLaunchPremiere()
            val landing = 10f
            val offset = computePostGlidePassClockOffsetSec(landing)
            assertEquals(null, currentSessionSputnik(passSec(landing + 5.0f, offset)))
            assertEquals(1, currentSessionSputnik(passSec(landing + 5.75f + 0.5f, offset))?.passId)
        } finally {
            SkySessionClock.sessionSalt = prevSalt
            SkySessionClock.isFirstLaunchToday = prevFirst
            SkySessionClock.sessionFirstLaunchToday = prevSessionFirst
        }
    }

    @Test
    fun birthGlideEasePeaksNearThreeXWithSoftStartAndLanding() {
        var prev = 0.0
        var peak = 0.0
        val steps = 2000
        for (i in 1..steps) {
            val t = i.toDouble() / steps
            val v = birthGlideAsymmetricEase(t)
            peak = maxOf(peak, (v - prev) * steps)
            prev = v
        }
        assertTrue("peak slope=$peak expected ~3.0x", peak in 2.8..3.3)
        assertTrue(birthGlideAsymmetricEase(0.05) < 0.002)
        assertTrue(1.0 - birthGlideAsymmetricEase(0.95) < 0.02)
        assertTrue(birthGlideAsymmetricEase(0.001) * 1000.0 < 0.05)
        assertTrue((1.0 - birthGlideAsymmetricEase(0.999)) * 1000.0 < 0.05)
    }

    @Test
    fun perceptionDefaultIsRhythm() {
        assertEquals(PerceptionMode.RHYTHM, PerceptionMode.fromKey(null, false))
        assertEquals(PerceptionMode.RHYTHM, UserProfileState().perceptionMode)
    }
}
