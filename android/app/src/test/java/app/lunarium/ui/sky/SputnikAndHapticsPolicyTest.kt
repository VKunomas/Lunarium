package app.lunarium.ui.sky

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SputnikAndHapticsPolicyTest {
    @Test
    fun moratoriumSuppressesMeteorsBefore2_5sAndSputnikBefore2_0s() {
        assertEquals(2.5f, STARTUP_METEOR_MORATORIUM_SEC, 1e-6f)
        assertEquals(2.0f, STARTUP_SPUTNIK_MORATORIUM_SEC, 1e-6f)

        val policy = SkySessionPolicy()
        assertFalse(policy.isMeteorBurstAllowed)
        assertFalse(policy.isSputnikAllowed)

        policy.step(1.9f, isResumed = true, isWindowFocused = true)
        assertFalse(policy.isMeteorBurstAllowed)
        assertFalse(policy.isSputnikAllowed)
        assertNull(sputnikPassAt(policy.sessionSec))

        policy.step(0.7f, isResumed = true, isWindowFocused = true)
        assertTrue(policy.isMeteorBurstAllowed)
        assertTrue(policy.isSputnikAllowed)
        assertNotNull(sputnikPassAt(policy.sessionSec))
        assertNull(sputnikPassAt(1.99f))
    }

    @Test
    fun sputnikStartsCleanlyAt2_0sWithSlowerAxialSpin() {
        val firstPass = sputnikPassAt(2.0f)
        assertNotNull(firstPass)
        firstPass!!
        assertEquals(1, firstPass.passId)
        assertEquals(0f, firstPass.elapsed, 1e-6f)
        assertEquals(0f, firstPass.progress, 1e-6f); assertTrue(SPUTNIK_REPEAT_MIN_DELAY_SEC == 60f && SPUTNIK_REPEAT_MAX_DELAY_SEC == 120f && SPUTNIK_MIN_INTERVAL_SEC == 90f && SPUTNIK_MAX_INTERVAL_SEC == 150f)
        assertTrue("rollSec=${firstPass.rollSec} should be >= 14f", firstPass.rollSec >= 14f)

        for (idx in 0..5) {
            val p = sputnikPassAt(sputnikPassStartSec(idx))
            assertNotNull(p)
            assertTrue("pass $idx rollSec=${p!!.rollSec} should be >= 14f", p.rollSec >= 14f)
        }
    }

    @Test
    fun backgroundAndResumeResetMoratoriumAndRequireWindowFocus() {
        val policy = SkySessionPolicy()
        policy.step(8.0f, isResumed = true, isWindowFocused = true)
        assertTrue(policy.isSputnikAllowed)
        assertNotNull(sputnikPassAt(policy.sessionSec))

        policy.markBackgrounded()
        policy.step(10.0f, isResumed = false, isWindowFocused = false)
        assertEquals(8.0f, policy.sessionSec, 1e-5f)
        assertFalse(policy.isMeteorBurstAllowed)
        assertFalse(policy.isSputnikAllowed)

        val resetOnKeyguard = policy.onLifecycleOrFocusChanged(isResumed = true, isWindowFocused = false)
        assertFalse(resetOnKeyguard)
        policy.step(5.0f, isResumed = true, isWindowFocused = false)
        assertEquals(8.0f, policy.sessionSec, 1e-5f)

        val resetOnUnlock = policy.onLifecycleOrFocusChanged(isResumed = true, isWindowFocused = true)
        assertTrue(resetOnUnlock)
        assertEquals(0f, policy.sessionSec, 1e-6f)
        assertEquals(1, policy.epoch)
        assertFalse(policy.isMeteorBurstAllowed)
        assertFalse(policy.isSputnikAllowed)
        assertNull(sputnikPassAt(policy.sessionSec))
    }

    @Test
    fun ambientHapticGateRespectsWindowFocusCooldownAndSessionReset() {
        assertEquals(10_000L, METEOR_HAPTIC_COOLDOWN_MS)
        val gate = AmbientHapticGate(meteorCooldownMs = METEOR_HAPTIC_COOLDOWN_MS)

        assertFalse(gate.tryTriggerBrightMeteor(true, 1000L, true, false, true, false, false, false))
        assertFalse(gate.tryStartSputnikPassBeep(true, 0.8f, 1, true, false, true, false, false))
        assertTrue(gate.tryTriggerBrightMeteor(true, 1000L, true, false, true, false, false, true))
        assertFalse(gate.tryTriggerBrightMeteor(true, 2000L, true, false, true, false, false, true))
        assertFalse(gate.tryTriggerBrightMeteor(true, 10_999L, true, false, true, false, false, true))
        assertTrue(gate.tryTriggerBrightMeteor(true, 11_000L, true, false, true, false, false, true))
        assertTrue(gate.tryStartSputnikPassBeep(true, 0.8f, 1, true, false, true, false, true))
        gate.resetForNewSession()
        assertTrue(gate.tryTriggerBrightMeteor(true, 1500L, true, false, true, false, false, true))
        assertTrue(gate.tryStartSputnikPassBeep(true, 0.8f, 1, true, false, true, false, true))
    }

    @Test
    fun oppositeEarthPhaseAndIllumMirrorLunarPhase() {
        // New Moon -> Full Earth
        assertEquals(0.5, oppositeEarthPhase(0.0), 1e-6)
        assertEquals(1.0, oppositeEarthIllum(0.0), 1e-6)

        // Full Moon -> New Earth
        assertEquals(0.0, oppositeEarthPhase(0.5), 1e-6)
        assertEquals(0.0, oppositeEarthIllum(1.0), 1e-6)

        // First Quarter -> Last Quarter
        assertEquals(0.75, oppositeEarthPhase(0.25), 1e-6)
        assertEquals(0.5, oppositeEarthIllum(0.5), 1e-6)

        // Last Quarter -> First Quarter
        assertEquals(0.25, oppositeEarthPhase(0.75), 1e-6)
        assertEquals(0.5, oppositeEarthIllum(0.5), 1e-6)

        // Waxing Crescent Moon -> Waning Gibbous Earth
        assertEquals(0.62, oppositeEarthPhase(0.12), 1e-6)
        assertEquals(0.85, oppositeEarthIllum(0.15), 1e-6)
    }

    @Test
    fun sputnikAndCometAlternateMutuallyExclusivelyWithOppositeDirections() {
        for (idx in 0 until 20) {
            val s = sputnikPassAt(sputnikPassStartSec(idx))
            assertNotNull("Expected Sputnik at pass index $idx", s)
            assertEquals(1f, s!!.dir, 1e-6f)
        }

        val firstCometStart = (130..150).firstOrNull { cometPassAt(it * 0.1f) != null }?.let { it * 0.1f }
        assertNotNull("Expected first comet within 13-15s", firstCometStart)
        assertTrue("First comet started at $firstCometStart", firstCometStart!! in 13f..15f)

        val cometStarts = mutableListOf<Float>()
        val dirs = mutableSetOf<Float>()
        val shapes = mutableSetOf<CometShape>()
        val palettes = mutableSetOf<CometPalette>()
        val unlockedPalettes = mutableSetOf<CometPalette>()
        var sawSputnik = false
        var sawComet = false
        val yFracs = mutableListOf<Float>()
        val angles = mutableListOf<Float>()
        var prevCometPassId = -1
        var prevCometDir: Float? = null
        var prevCometYFrac: Float? = null

        for (tick in 0..4000) {
            val sec = tick * 0.25f
            val s = sputnikPassAt(sec)
            val c = cometPassAt(sec)
            val cUnlocked = cometPassAt(sec, unlockedAurora = true)
            if (s != null) sawSputnik = true
            if (c != null) {
                sawComet = true
                assertFalse(c.gossamerBoost)
                val angleDeg = kotlin.math.abs(kotlin.math.atan(c.slope)) * (180f / kotlin.math.PI.toFloat())
                if (c.passId != prevCometPassId) {
                    prevCometDir?.let { assertTrue("Comet dir repeated at pass ${c.passId}", c.dir != it) }
                    prevCometYFrac?.let {
                        assertTrue(
                            "Comet yFrac repeated (${c.yFrac} vs $it)",
                            kotlin.math.abs(c.yFrac - it) >= 0.01f,
                        )
                    }
                    prevCometPassId = c.passId
                    prevCometDir = c.dir
                    prevCometYFrac = c.yFrac
                    yFracs.add(c.yFrac)
                    angles.add(angleDeg)
                    cometStarts.add(sec)
                }
                dirs.add(c.dir)
                shapes.add(c.shape)
                palettes.add(c.palette)
                assertTrue("dur=${c.dur} out of 20..24s", c.dur in 20f..24f)
                assertTrue("yFrac=${c.yFrac} out of 0.08..0.78", c.yFrac in 0.08f..0.78f)
                assertTrue("angleDeg=$angleDeg out of 3..7.5", angleDeg in 2.99f..7.51f)
                assertTrue("scale=${c.scale} out of 0.58..1.05", c.scale in 0.58f..1.05f)
                assertTrue("ionLenDp=${c.ionLenDp} out of 100..410", c.ionLenDp in 100f..410f)
                assertTrue("dustLenDp=${c.dustLenDp} out of 90..355", c.dustLenDp in 90f..355f)
                assertTrue("fanWidth=${c.dustFanWidthDp} out of 15..70", c.dustFanWidthDp in 15f..70f)
                assertTrue("particles=${c.particleCount} out of premiere/base bounds", c.particleCount in if (c.passId == 1) 28..37 else 22..31)
            }
            if (cUnlocked != null) {
                assertTrue(cUnlocked.gossamerBoost)
                unlockedPalettes.add(cUnlocked.palette)
            }
        }
        assertTrue(sawSputnik && sawComet)
        assertTrue("Expected varied comet yFracs across 6 bands, got $yFracs", (yFracs.maxOrNull()!! - yFracs.minOrNull()!!) >= 0.20f)
        assertTrue("Expected varied gentle comet angles in 3..7.5°, got $angles", (angles.maxOrNull()!! - angles.minOrNull()!!) >= 1.0f)
        assertTrue("Expected both directions (-1f and 1f), got $dirs", dirs.contains(-1f) && dirs.contains(1f))
        assertTrue("Expected distinct comet shapes across passes, got $shapes", shapes.size == minOf(cometStarts.size, COMET_PROFILE_CATALOG.size) && shapes.size >= 5)
        assertTrue("Expected >= 4 varied comet palettes, got $palettes", palettes.size >= 4)
        assertFalse("Locked pass must not expose AURORA_OPAL", palettes.contains(CometPalette.AURORA_OPAL))
        assertTrue("Unlocked pass should include AURORA_OPAL", unlockedPalettes.contains(CometPalette.AURORA_OPAL))
        assertTrue("Expected >= 7 comet passes in 1000s, got ${cometStarts.size}", cometStarts.size >= 7)
        for (i in 1 until cometStarts.size) {
            val gap = cometStarts[i] - cometStarts[i - 1]
            assertTrue("Comet recurrence gap=$gap outside 45..235s", gap in 45f..235f)
        }
        val sampleComet = cometPassAt(firstCometStart)!!
        val x25 = cometHeadPosition(sampleComet.copy(elapsed = sampleComet.dur * 0.25f), 1080f, 2400f, 3f).x
        val x50 = cometHeadPosition(sampleComet.copy(elapsed = sampleComet.dur * 0.50f), 1080f, 2400f, 3f).x
        val x75 = cometHeadPosition(sampleComet.copy(elapsed = sampleComet.dur * 0.75f), 1080f, 2400f, 3f).x
        assertEquals(540f, x50, 1f)
        assertEquals(x50 - x25, x75 - x50, 1f)
    }

    @Test
    fun sputnikPositionTracksProgressSmoothlyAcrossCanvas() {
        val pass = sputnikPassAt(2.0f)!!
        val start = sputnikPosition(pass.copy(elapsed = 0f), 1080f, 2400f, 3f)
        val mid = sputnikPosition(pass.copy(elapsed = pass.dur * 0.5f), 1080f, 2400f, 3f)
        val end = sputnikPosition(pass.copy(elapsed = pass.dur), 1080f, 2400f, 3f)
        assertTrue("start.x=${start.x} should be off left edge", start.x < 0f)
        assertEquals(540f, mid.x, 1f)
        assertTrue("end.x=${end.x} should be off right edge", end.x > 1080f)
    }

    @Test
    fun earthOrbitPoseStaysBehindMoonAndSweepsWideOffEdge() {
        val rest = computeEarthOrbitPose(scrubOffsetDays = 0.0, moonPhase = 0.25, idleSec = 0f)
        assertTrue(rest.visible)
        assertFalse(rest.inFront)
        assertTrue("Expected Earth right of Moon at rest, got ${rest.offsetXFrac}", rest.offsetXFrac > 0.25f)
        assertTrue("Expected Earth above Moon center at rest, got ${rest.offsetYFrac}", rest.offsetYFrac < -0.15f)
        assertTrue("Expected opposite Moon barycenter offset < 0, got ${rest.moonBaryX}", rest.moonBaryX < 0f)

        val idleMoved = computeEarthOrbitPose(scrubOffsetDays = 0.0, moonPhase = 0.25, idleSec = 10f)
        assertEquals(16.0, ((idleMoved.spinLonDeg - rest.spinLonDeg + 360.0) % 360.0), 0.2)

        val nextSynodic = computeEarthOrbitPose(
            scrubOffsetDays = EARTH_SYNODIC_MONTH_DAYS,
            moonPhase = 0.25,
            idleSec = 0f,
        )
        assertEquals(rest.visible, nextSynodic.visible)
        assertEquals(rest.offsetXFrac, nextSynodic.offsetXFrac, 1e-5f)
        assertEquals(rest.offsetYFrac, nextSynodic.offsetYFrac, 1e-5f)
        assertEquals(rest.moonBaryX, nextSynodic.moonBaryX, 1e-5f)

        var minVisibleX = Float.POSITIVE_INFINITY
        var maxVisibleX = Float.NEGATIVE_INFINITY
        var prevVisible = false
        var prevX = Float.NEGATIVE_INFINITY
        var sawRearArc = false
        for (step in -60..120) {
            val days = step * 0.25
            val p = computeEarthOrbitPose(scrubOffsetDays = days, moonPhase = 0.25, idleSec = 0f)
            assertFalse("Earth must never render in front of Moon", p.inFront)
            assertTrue("scale ${p.scale} out of [0.88, 1.04]", p.scale in 0.88f..1.04f)
            if (p.visible) {
                if (p.offsetXFrac < minVisibleX) minVisibleX = p.offsetXFrac
                if (p.offsetXFrac > maxVisibleX) maxVisibleX = p.offsetXFrac
                if (prevVisible) {
                    assertTrue("Earth bounced backward at days=$days: $prevX -> ${p.offsetXFrac}", p.offsetXFrac > prevX)
                }
                if (p.offsetXFrac < -0.05f) assertTrue("Expected moonBaryX > 0 at x=${p.offsetXFrac}", p.moonBaryX > 0f)
                if (p.offsetXFrac > 0.05f) assertTrue("Expected moonBaryX < 0 at x=${p.offsetXFrac}", p.moonBaryX < 0f)
                prevX = p.offsetXFrac
            } else {
                sawRearArc = true
                assertEquals(0f, p.alpha, 1e-6f)
                assertEquals(0f, p.moonBaryX, 1e-6f)
                assertEquals(0f, p.moonBaryY, 1e-6f)
            }
            prevVisible = p.visible
        }
        assertTrue("Expected rear occulted arc in synodic sweep", sawRearArc)
        assertTrue("Expected negative off-edge X < -0.58f, got $minVisibleX", minVisibleX < -0.58f)
        assertTrue("Expected positive off-edge X > 0.58f, got $maxVisibleX", maxVisibleX > 0.58f)
    }

    @Test
    fun deterministicSuppressionDoesNotLockOutMeteorsOrSubsequentSputnikPasses() {
        assertTrue(canFireAmbientHaptic(isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = false))
        assertFalse(canFireAmbientHaptic(isResumed = true, reducedMotion = false, hapticsEnabled = true, suppressAmbientHaptics = true))

        val gate = AmbientHapticGate(meteorCooldownMs = METEOR_HAPTIC_COOLDOWN_MS)

        // Suppressed modal/scrub state must block triggers without consuming cooldown or pass IDs.
        assertFalse(
            gate.tryTriggerBrightMeteor(
                isGlow = true, nowMs = 5000L, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = true, sputnikActive = false,
            ),
        )
        assertFalse(
            gate.tryStartSputnikPassBeep(
                satActive = true, fade = 0.9f, passId = 1, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = true,
            ),
        )
        assertFalse(
            gate.tryTriggerCometPeakWhisper(
                cometActive = true, progress = 0.50f, passId = 1, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = true, sputnikActive = false,
            ),
        )

        // Immediately once modal/scrub suppression clears, meteor, Sputnik pass 1, and comet fire cleanly.
        assertTrue(
            gate.tryTriggerBrightMeteor(
                isGlow = true, nowMs = 5500L, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = false, sputnikActive = false,
            ),
        )
        assertTrue(
            gate.tryStartSputnikPassBeep(
                satActive = true, fade = 0.9f, passId = 1, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = false,
            ),
        )
        assertFalse(
            gate.tryStartSputnikPassBeep(
                satActive = true, fade = 0.9f, passId = 1, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = false,
            ),
        )
        assertTrue(
            gate.tryTriggerCometPeakWhisper(
                cometActive = true, progress = 0.50f, passId = 1, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = false, sputnikActive = false,
            ),
        )

        // Subsequent Sputnik passes (passId = 3, 5) and post-cooldown meteors remain unlocked mid-session.
        assertTrue(
            gate.tryStartSputnikPassBeep(
                satActive = true, fade = 0.9f, passId = 3, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = false,
            ),
        )
        assertTrue(
            gate.tryTriggerBrightMeteor(
                isGlow = true, nowMs = 15_500L, isResumed = true, reducedMotion = false,
                hapticsEnabled = true, suppressAmbientHaptics = false, sputnikActive = false,
            ),
        )
        assertTrue(gate.tryStartSputnikPassBeep(true, 0.9f, 5, true, false, true, false))
    }

    @Test
    fun tabSwitchMoratoriumResetAndRepeatAttenuationWorkCleanly() {
        // Tab switch gates flyby haptics strictly to Sky tab (index 0) with active pass & haptics enabled.
        assertTrue(shouldPlaySputnikFlybyHaptics(0, true, false, true, false, false, activeSputnikPassId = 1))
        assertFalse(shouldPlaySputnikFlybyHaptics(1, true, false, true, false, false, activeSputnikPassId = 1))
        assertFalse(shouldPlaySputnikFlybyHaptics(0, true, false, false, false, false, activeSputnikPassId = 1))
        assertFalse(shouldPlaySputnikFlybyHaptics(0, true, false, true, true, false, activeSputnikPassId = 1))
        assertFalse(shouldPlaySputnikFlybyHaptics(0, true, false, true, false, false, activeSputnikPassId = -1))

        // Moratorium clearing after lifecycle reset increments epoch and unlocks pass 1 cleanly at 2.0s.
        val policy = SkySessionPolicy()
        policy.step(6.0f, isResumed = true, isWindowFocused = true)
        assertTrue(policy.isSputnikAllowed)
        policy.markBackgrounded()
        assertTrue(policy.onLifecycleOrFocusChanged(isResumed = true, isWindowFocused = true))
        assertEquals(1, policy.epoch)
        assertFalse(policy.isSputnikAllowed)
        policy.step(2.0f, isResumed = true, isWindowFocused = true)
        assertTrue(policy.isSputnikAllowed)
        assertNotNull(sputnikPassAt(policy.sessionSec))

        // Repeat pass attenuation steps down on pass 3+ and resets cleanly for a new session.
        val gate = AmbientHapticGate()
        assertTrue(gate.tryStartSputnikPassBeep(true, 0.8f, 1, true, false, true, false, true))
        assertEquals(1f, gate.currentSputnikIntensityScale(), 1e-6f)
        assertTrue(gate.tryStartSputnikPassBeep(true, 0.8f, 3, true, false, true, false, true))
        assertEquals(1f, gate.currentSputnikIntensityScale(), 1e-6f)
        assertTrue(gate.tryStartSputnikPassBeep(true, 0.8f, 5, true, false, true, false, true))
        assertEquals(0.60f, gate.currentSputnikIntensityScale(), 1e-6f)
        gate.resetForNewSession()
        assertEquals(1f, gate.currentSputnikIntensityScale(), 1e-6f)
    }

    @Test
    fun sputnikTrajectoriesClearTopBarAndHitTestMatchesRenderedOrigin() {
        val w = 1080f; val h = 2400f; val density = 3f; val mismatchPx = 196f
        for (idx in 0..49) {
            val base = sputnikPassAt(sputnikPassStartSec(idx))!!
            for (step in 0..20) {
                val sample = base.copy(elapsed = base.dur * (step / 20f))
                val pos = sputnikPosition(sample, w, h, density)
                if (pos.x in 0f..w) {
                    assertTrue("pass=$idx y=${pos.y / h} intrudes on top bar", pos.y >= h * SPUTNIK_TOP_BAR_CLEAR_FRAC)
                    assertTrue("exact root tap must hit", isSputnikTapHit(pos.x, pos.y, sample, w, h, density))
                    assertFalse("old ~196px shifted tap must miss", isSputnikTapHit(pos.x, pos.y + mismatchPx, sample, w, h, density))
                }
            }
        }
    }

    @Test fun mirrorChromeBandGlintRaysAndNonOccludingTapFlashStaySharp() {
        val matte = computeSputnikGlossState(0f, 0.5f, 1f); val chrome = computeSputnikGlossState(1f, 0.6f, 1.2f)
        assertEquals(0f, matte.metallicMix, 1e-6f); assertEquals(0f, matte.solarGlintAlpha, 1e-6f)
        assertTrue(chrome.horizonBandAlpha in 0.92f..0.96f && SPUTNIK_CHROME_BAND_TILT_DEG == -22f && chrome.solarGlintOffsetX > 0f && chrome.solarGlintOffsetY < 0f && matte.solarGlintOffsetX > 0f)
        val bandLum = (0.2126f * SPUTNIK_CHROME_BAND_COLOR.red + 0.7152f * SPUTNIK_CHROME_BAND_COLOR.green + 0.0722f * SPUTNIK_CHROME_BAND_COLOR.blue) * chrome.horizonBandAlpha + (1f - chrome.horizonBandAlpha)
        assertTrue("bandLum=$bandLum must stay < 0.12", bandLum < 0.12f); assertTrue(SPUTNIK_GLINT_CADENCE_SEC in 1.8f..2.4f && SPUTNIK_SEAM_DARK_DP <= 0.9f && SPUTNIK_SEAM_LIGHT_DP <= 0.9f)
        assertEquals(14.5f, computeSputnikGlintRayLength(10f, 0f), 1e-4f); assertEquals(23.5f, computeSputnikGlintRayLength(10f, 1f), 1e-4f)
        val fTap = computeSputnikFlashRing(0f, 0.14f, 1f); val fDis = computeSputnikFlashRing(0f, 0.45f, 1f)
        assertTrue(fTap.centerAlpha <= 0.14f && fDis.centerAlpha <= 0.14f && fTap.rimAlpha >= 0.75f && fTap.radiusFactor >= 1.04f)
        val vars = (0..3).map(::sputnikChromeVariantFor)
        assertTrue(vars.map { it.tiltDeg }.toSet().size == 4 && vars.map { it.goldWarmth }.toSet().size == 4 && vars.map { it.glintBiasY }.toSet().size == 4 && sputnikChromeVariantFor(4) == vars[0] && sputnikChromeVariantFor(-1) == vars[3] && vars.indices.all { computeSputnikGlossState(1f, 0.6f, 1.2f, it).solarGlintOffsetX > 0f && computeSputnikGlossState(0f, 0.5f, 1f, it).solarGlintOffsetY == vars[it].glintBiasY })
    }
}
