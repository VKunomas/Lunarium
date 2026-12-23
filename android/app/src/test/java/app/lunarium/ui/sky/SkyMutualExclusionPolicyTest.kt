package app.lunarium.ui.sky

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyMutualExclusionPolicyTest {
    @Test
    fun zeroSimultaneousSputnikAndCometFramesAcross600sFor100Salts() {
        val salts = (1..100).map { it * 97 + 13 }
        for (firstLaunchToday in listOf(true, false)) {
            for (salt in salts) {
                for (tick in 0..2400) {
                    val sec = tick * 0.25f
                    val sputnik = sputnikPassAt(sec, sessionSalt = salt, firstLaunchToday = firstLaunchToday)
                    val comet = cometPassAt(sec, unlockedAurora = false, sessionSalt = salt, firstLaunchToday = firstLaunchToday)
                    assertTrue(
                        "Overlap at sec=$sec salt=$salt firstLaunchToday=$firstLaunchToday: s=$sputnik c=$comet",
                        sputnik == null || comet == null,
                    )
                }
            }
        }
    }

    @Test
    fun firstCometAndSecondSputnikWindowsAreStrictlySeparated() {
        for (salt in 1..100) {
            val firstCometStart = (120..160).firstOrNull {
                cometPassAt(it * 0.1f, sessionSalt = salt, firstLaunchToday = true) != null
            }?.let { it * 0.1f }
            assertNotNull("Missing first comet for salt=$salt", firstCometStart)
            firstCometStart!!
            assertTrue("salt=$salt firstCometStart=$firstCometStart out of 13..15s", firstCometStart in 13.0f..15.1f)
            val comet = cometPassAt(firstCometStart, sessionSalt = salt, firstLaunchToday = true)!!
            assertTrue("salt=$salt comet.dur=${comet.dur} out of 20..24s", comet.dur in 20.0f..24.0f)
            val cometEnd = firstCometStart + comet.dur
            assertTrue("salt=$salt cometEnd=$cometEnd > 39.0s", cometEnd <= 39.1f)

            val secondSputnikStart = sputnikPassStartSec(1, sessionSalt = salt, firstLaunchToday = true)
            assertTrue("salt=$salt secondSputnikStart=$secondSputnikStart out of 92..152s", secondSputnikStart in 92.0f..152.0f)
            assertTrue("salt=$salt gap=${secondSputnikStart - cometEnd} < 2.0s", secondSputnikStart - cometEnd >= 2.0f)
        }
    }

    @Test
    fun birthGlideAsymmetricEaseIsMonotonicSmoothAndSlowerAtStartThanLanding() {
        assertEquals(5300.0, BIRTH_GLIDE_DURATION_MS, 1e-6)
        assertEquals(29.530588, BIRTH_GLIDE_EXTRA_SYNODIC_DAYS, 1e-6)
        assertEquals(0.0, birthGlideAsymmetricEase(-0.2), 1e-9)
        assertEquals(0.0, birthGlideAsymmetricEase(0.0), 1e-9)
        assertEquals(1.0, birthGlideAsymmetricEase(1.0), 1e-9)
        assertEquals(1.0, birthGlideAsymmetricEase(1.2), 1e-9)
        assertEquals(0.469, birthGlideAsymmetricEase(0.5), 0.005)
        assertTrue("Expected smooth launch at t=0.20 in 0.005..0.04, got ${birthGlideAsymmetricEase(0.20)}", birthGlideAsymmetricEase(0.20) in 0.005..0.04)

        val steps = 1000
        var prev = 0.0
        var maxMidSlope = 0.0
        var tAt10 = -1.0
        var tAt90 = -1.0
        for (i in 1..steps) {
            val t = i.toDouble() / steps
            val v = birthGlideAsymmetricEase(t)
            assertTrue("Non-monotonic at t=$t: $prev -> $v", v >= prev)
            val slope = (v - prev) * steps
            if (t in 0.30..0.75 && slope > maxMidSlope) maxMidSlope = slope
            if (tAt10 < 0.0 && v >= 0.10) tAt10 = t
            if (tAt90 < 0.0 && v >= 0.90) tAt90 = t
            prev = v
        }
        val startRamp = tAt10
        val landingRamp = 1.0 - tAt90
        assertTrue("Expected slower start ramp ($startRamp) than landing ramp ($landingRamp)", startRamp > landingRamp)
        assertTrue("Expected brisk cosmic middle surge (maxMidSlope=$maxMidSlope in 2.8..3.3, k=3.0)", maxMidSlope in 2.8..3.3)
        assertTrue("Expected smooth start endpoint (startSlope < 0.05)", birthGlideAsymmetricEase(0.001) * 1000.0 < 0.05)
        assertTrue("Expected smooth landing endpoint (endSlope < 0.05)", (1.0 - birthGlideAsymmetricEase(0.999)) * 1000.0 < 0.05)
    }

    @Test
    fun currentSessionCometReturnsNullWhenSputnikIsActive() {
        val prevSalt = SkySessionClock.sessionSalt
        val prevSec = SkySessionClock.sessionSec
        val prevFirst = SkySessionClock.isFirstLaunchToday
        val prevSessionFirst = SkySessionClock.sessionFirstLaunchToday
        val prevWaveEpoch = SkySessionClock.premiereWaveFiredForEpoch
        try {
            SkySessionClock.sessionSalt = 42
            SkySessionClock.forceFirstLaunchPremiere()
            SkySessionClock.sessionSec = 3.0f
            assertNotNull(currentSessionSputnik())
            assertNull(currentSessionComet())
        } finally {
            SkySessionClock.sessionSalt = prevSalt
            SkySessionClock.sessionSec = prevSec
            SkySessionClock.isFirstLaunchToday = prevFirst
            SkySessionClock.sessionFirstLaunchToday = prevSessionFirst
            SkySessionClock.premiereWaveFiredForEpoch = prevWaveEpoch
        }
    }

    @Test
    fun consumingPremiereMidPassDoesNotTruncateSputnik1OrDuplicateBeforeComet1() {
        val prevSalt = SkySessionClock.sessionSalt
        val prevSec = SkySessionClock.sessionSec
        val prevFirst = SkySessionClock.isFirstLaunchToday
        val prevSessionFirst = SkySessionClock.sessionFirstLaunchToday
        val prevWaveEpoch = SkySessionClock.premiereWaveFiredForEpoch
        try {
            for (salt in listOf(1, 7, 42, 137)) {
                SkySessionClock.sessionSalt = salt
                SkySessionClock.forceFirstLaunchPremiere()
                val start1 = sputnikPassStartSec(0, salt, firstLaunchToday = true)
                val dur1 = sputnikPassDurationSec(0, salt)
                val sec08 = start1 + dur1 * 0.08f
                val sec50 = start1 + dur1 * 0.50f
                val sec98 = start1 + dur1 * 0.98f
                assertEquals(1, currentSessionSputnik(sec08)?.passId)
                SkySessionClock.consumeFirstLaunchPremiere()
                assertFalse("Next launch flag must be consumed at 8%", SkySessionClock.isFirstLaunchToday)
                assertTrue("Active session snapshot must stay true", SkySessionClock.sessionFirstLaunchToday)
                assertEquals("Sputnik #1 must continue through midpoint", 1, currentSessionSputnik(sec50)?.passId)
                assertEquals("Sputnik #1 must not truncate at 98%", 1, currentSessionSputnik(sec98)?.passId)
                for (tick in ((start1 + dur1) * 4).toInt() + 1..((15.5f) * 4).toInt()) {
                    assertNull("No duplicate Sputnik before Comet #1 at sec=${tick * 0.25f}", currentSessionSputnik(tick * 0.25f))
                }
                assertEquals(1, currentSessionComet(15.5f)?.passId)
                for (tick in (15.5f * 4).toInt()..(39.0f * 4).toInt()) {
                    assertNull("No Sputnik during Comet #1 at sec=${tick * 0.25f}", currentSessionSputnik(tick * 0.25f))
                }
                SkySessionClock.advanceCometSession()
                assertFalse("Subsequent session must snapshot consumed flag", SkySessionClock.sessionFirstLaunchToday)
                assertNull("Premiere must not replay in subsequent session at t=2.0s", currentSessionSputnik(STARTUP_SPUTNIK_MORATORIUM_SEC))
            }
        } finally {
            SkySessionClock.sessionSalt = prevSalt
            SkySessionClock.sessionSec = prevSec
            SkySessionClock.isFirstLaunchToday = prevFirst
            SkySessionClock.sessionFirstLaunchToday = prevSessionFirst
            SkySessionClock.premiereWaveFiredForEpoch = prevWaveEpoch
        }
    }

    @Test
    fun calmPhaseCometAndSputnikMaintainSafetyGapThrough900s() {
        for (firstLaunchToday in listOf(true, false)) {
            for (salt in 1..40) {
                val sWindows = collectSputnikWindowsInRange(0f, 950f, salt, firstLaunchToday)
                var prevPassId = -1
                for (tick in 600..3600) {
                    val sec = tick * 0.25f
                    val c = cometPassAt(sec, sessionSalt = salt, firstLaunchToday = firstLaunchToday) ?: continue
                    if (c.passId == prevPassId) continue
                    prevPassId = c.passId
                    val cEnd = sec + c.dur
                    for (s in sWindows) {
                        val separated = cEnd + COMET_SPUTNIK_SAFETY_GAP_SEC <= s.startSec + 0.26f ||
                            sec >= s.endSec + COMET_SPUTNIK_SAFETY_GAP_SEC - 0.26f
                        assertTrue("Safety gap violated salt=$salt comet=[$sec,$cEnd] sputnik=$s", separated)
                    }
                }
            }
        }
    }
}
