package app.lunarium.ui.sky

import app.lunarium.domain.astronomy.SkyDomeMath
import app.lunarium.ui.components.COMPASS_PAN_DISENGAGE_DP
import app.lunarium.ui.components.COMPASS_PINCH_GRACE_MS
import app.lunarium.ui.components.shouldDisengageCompassOnPan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class SkyTwinkleAndAuraPolicyTest {
    @Test
    fun sputnikGoldenAuraBloomsHoldsFadesAndResetsAcrossPasses() {
        assertEquals(0f, computeSputnikGoldenAuraStrength(nowSec = 10f, tapTimeSec = -1f, currentPassId = 1, tappedPassId = 1), 1e-6f)
        assertEquals(0f, computeSputnikGoldenAuraStrength(nowSec = 5f, tapTimeSec = 10f, currentPassId = 1, tappedPassId = 1), 1e-6f)
        assertEquals(0f, computeSputnikGoldenAuraStrength(nowSec = 12f, tapTimeSec = 10f, currentPassId = 3, tappedPassId = 1), 1e-6f)
        assertEquals(0f, computeSputnikGoldenAuraStrength(nowSec = 10f, tapTimeSec = 10f, currentPassId = 1, tappedPassId = 1), 1e-6f)

        val midBloom = computeSputnikGoldenAuraStrength(nowSec = 10.14f, tapTimeSec = 10f, currentPassId = 1, tappedPassId = 1)
        assertEquals(0.5f, midBloom, 1e-5f)

        assertEquals(1f, computeSputnikGoldenAuraStrength(nowSec = 10.28f, tapTimeSec = 10f, currentPassId = 1, tappedPassId = 1), 1e-6f)
        assertEquals(1f, computeSputnikGoldenAuraStrength(nowSec = 10.75f, tapTimeSec = 10f, currentPassId = 1, tappedPassId = 1), 1e-6f)
        assertEquals(1f, computeSputnikGoldenAuraStrength(nowSec = 11.00f, tapTimeSec = 10f, currentPassId = 1, tappedPassId = 1), 1e-6f)

        val midFade = computeSputnikGoldenAuraStrength(nowSec = 12.20f, tapTimeSec = 10f, currentPassId = 1, tappedPassId = 1)
        assertEquals(0.5f, midFade, 1e-5f)
        assertTrue(computeSputnikGoldenAuraStrength(nowSec = 13.00f, tapTimeSec = 10f, currentPassId = 1, tappedPassId = 1) in 0.01f..0.15f)

        assertEquals(0f, computeSputnikGoldenAuraStrength(nowSec = 13.40f, tapTimeSec = 10f, currentPassId = 1, tappedPassId = 1), 1e-6f)
        assertEquals(0f, computeSputnikGoldenAuraStrength(nowSec = 18.00f, tapTimeSec = 10f, currentPassId = 1, tappedPassId = 1), 1e-6f)
    }

    @Test
    fun calmTwinkleBreathIsZeroAtEdgesSymmetricAndSmooth() {
        assertEquals(0f, computeCalmTwinkleBreath(-0.1f), 1e-6f)
        assertEquals(0f, computeCalmTwinkleBreath(0f), 1e-6f)
        assertEquals(0f, computeCalmTwinkleBreath(1f), 1e-6f)
        assertEquals(0f, computeCalmTwinkleBreath(1.2f), 1e-6f)

        assertEquals(1f, computeCalmTwinkleBreath(0.5f), 1e-6f)
        assertEquals(0.5f, computeCalmTwinkleBreath(0.25f), 1e-5f)
        assertEquals(computeCalmTwinkleBreath(0.25f), computeCalmTwinkleBreath(0.75f), 1e-5f)

        var prev = 0f
        for (i in 1..100) {
            val b = computeCalmTwinkleBreath(i / 100f)
            assertTrue("Breath out of [0,1]: $b", b in 0f..1f)
            assertTrue("Step delta too sharp: ${abs(b - prev)}", abs(b - prev) < 0.035f)
            prev = b
        }
    }

    @Test
    fun cometTapPaletteSparkAndFlareHelpersFollowSessionAndPassRules() {
        val firstNonTapPalette = nextCometTapPaletteIndex(1, -1, 0, CometPalette.ICE_SILVER)
        assertEquals(0, firstNonTapPalette)
        val champagneIdx = TAP_SHIFT_PALETTES.indexOf(CometPalette.CHAMPAGNE_WHISPER)
        assertEquals((champagneIdx + 1) % TAP_SHIFT_PALETTES.size, nextCometTapPaletteIndex(1, -1, 0, CometPalette.CHAMPAGNE_WHISPER))
        assertEquals(1, nextCometTapPaletteIndex(1, 1, 0, CometPalette.ICE_SILVER))
        assertEquals(0, nextCometTapPaletteIndex(1, 1, TAP_SHIFT_PALETTES.lastIndex, CometPalette.ICE_SILVER))
        val skippedBaseIdx = nextCometTapPaletteIndex(1, 1, (champagneIdx - 1 + TAP_SHIFT_PALETTES.size) % TAP_SHIFT_PALETTES.size, CometPalette.CHAMPAGNE_WHISPER)
        assertNotEquals(CometPalette.CHAMPAGNE_WHISPER, TAP_SHIFT_PALETTES[skippedBaseIdx])
        val auroraIdx = TAP_SHIFT_PALETTES.indexOf(CometPalette.AURORA_OPAL)
        val skippedAuroraIdx = nextCometTapPaletteIndex(1, 1, (auroraIdx - 1 + TAP_SHIFT_PALETTES.size) % TAP_SHIFT_PALETTES.size, CometPalette.AURORA_OPAL)
        assertNotEquals(CometPalette.AURORA_OPAL, TAP_SHIFT_PALETTES[skippedAuroraIdx])

        assertEquals(-1f, computeCometSparkProgress(5f, 10f, 1, 1), 1e-6f)
        assertEquals(-1f, computeCometSparkProgress(10.4f, 10f, 2, 1), 1e-6f)
        assertEquals(0f, computeCometSparkProgress(10f, 10f, 1, 1), 1e-6f)
        assertEquals(0.5f, computeCometSparkProgress(10.425f, 10f, 1, 1), 1e-5f)
        assertEquals(1f, computeCometSparkProgress(0.85f, 0f, 1, 1), 1e-5f)
        assertEquals(-1f, computeCometSparkProgress(10.86f, 10f, 1, 1), 1e-6f)

        assertEquals(0f, computeCometFlareBoost(5f, 10f, 1, 1), 1e-6f)
        assertEquals(0f, computeCometFlareBoost(10.2f, 10f, 2, 1), 1e-6f)
        assertEquals(1f, computeCometFlareBoost(10f, 10f, 1, 1), 1e-6f)
        assertEquals(0.5f, computeCometFlareBoost(10.30f, 10f, 1, 1), 1e-5f)
        assertEquals(0f, computeCometFlareBoost(10.60f, 10f, 1, 1), 1e-6f)
    }

    @Test
    fun cometTapAnchorOffsetsCoverHeadAndTrail() {
        val sample = cometPassAt(30f) ?: cometPassAt(35f) ?: error("Expected active comet pass")
        val anchors = cometTapAnchorOffsets(sample.copy(elapsed = sample.dur * 0.5f), 1080f, 2400f, 3f)
        assertEquals(4, anchors.size)
        val head = cometHeadPosition(sample.copy(elapsed = sample.dur * 0.5f), 1080f, 2400f, 3f)
        assertEquals(head.x, anchors[0].x, 1e-3f)
        assertEquals(head.y, anchors[0].y, 1e-3f)
        for (i in 1 until anchors.size) {
            val distFromHead = (anchors[i] - anchors[0]).getDistance()
            assertTrue("Anchor $i too close to head: $distFromHead", distFromHead > 80f)
        }
    }

    @Test
    fun sputnikPatternsNeverRepeatAndThreeRingsDischargeThenIdleFade() {
        val rng = Random(42)
        val seen = mutableSetOf<SputnikSignalPattern>()
        var prev: SputnikSignalPattern? = null
        repeat(60) {
            val next = nextRandomSputnikPattern(prev, rng)
            if (prev != null) assertNotEquals("Pattern repeated consecutively: $next", prev, next)
            seen.add(next)
            prev = next
        }
        assertEquals(8, seen.size)
        assertTrue(seen.containsAll(listOf(SputnikSignalPattern.MORSE_RING, SputnikSignalPattern.TWIN_LOBES, SputnikSignalPattern.HARMONIC_WEB)))

        val s1 = advanceSputnikRingCount(0)
        assertEquals(1, s1.newRingCount); assertFalse(s1.triggeredDischarge)
        val s2 = advanceSputnikRingCount(s1.newRingCount)
        assertEquals(2, s2.newRingCount); assertFalse(s2.triggeredDischarge)
        val s3 = advanceSputnikRingCount(s2.newRingCount)
        assertEquals(3, s3.newRingCount); assertFalse(s3.triggeredDischarge)
        val s4 = advanceSputnikRingCount(s3.newRingCount)
        assertEquals(0, s4.newRingCount); assertTrue(s4.triggeredDischarge)

        assertEquals(3, selectSputnikRingShades(3, passId = 1).toSet().size)
        assertEquals(1f, computeSputnikRingFade(10f, 10f, 1, 1), 1e-6f)
        assertEquals(1f, computeSputnikRingFade(11f, 10f, 1, 1), 1e-6f)
        assertTrue(computeSputnikRingFade(12.2f, 10f, 1, 1) in 0.45f..0.55f)
        assertEquals(0f, computeSputnikRingFade(13.4f, 10f, 1, 1), 1e-6f)
        assertEquals(0f, computeSputnikRingFade(12f, 10f, 2, 1), 1e-6f)

        assertEquals(SPUTNIK_AURA_FADE_END_SEC, SPUTNIK_TAP_PATTERN_DURATION_SEC, 1e-6f)
        assertEquals(1f, computeSputnikTapPatternFade(0f), 1e-6f)
        assertEquals(1f, computeSputnikTapPatternFade(1.00f / SPUTNIK_TAP_PATTERN_DURATION_SEC), 1e-5f)
        assertTrue(computeSputnikTapPatternFade(2.20f / SPUTNIK_TAP_PATTERN_DURATION_SEC) in 0.45f..0.55f)
        assertEquals(0f, computeSputnikTapPatternFade(1f), 1e-6f)

        assertEquals(486f, computeSputnikWideWaveRadius(37.8f, 1080f, 1f), 1e-3f)
        assertEquals(1.30f, computeSputnikWideWaveStrokeDp(0f), 1e-5f)
        assertEquals(0.45f, computeSputnikWideWaveStrokeDp(1f), 1e-5f)
        assertEquals(0.25f, computeSputnikWideWaveAlpha(0.5f, 1f), 1e-5f)
        assertEquals(0f, computeSputnikWideWaveAlpha(1f, 1f), 1e-6f)

        assertEquals(0f, computeSputnikDischargeProgress(10f, 10f, 1, 1), 1e-6f)
        assertEquals(0.5f, computeSputnikDischargeProgress(10.36f, 10f, 1, 1), 1e-5f)
        assertEquals(-1f, computeSputnikDischargeProgress(10.75f, 10f, 1, 1), 1e-6f)
    }

    @Test
    fun cometThreeStageWarmupCooldownsAndSmoothBlendReturnToNative() {
        val spec1 = cometWarmupSpecForStage(1)
        val spec2 = cometWarmupSpecForStage(2)
        val spec3 = cometWarmupSpecForStage(3)
        assertEquals(1.60f, spec1.totalSec, 1e-6f); assertEquals(0.45f, spec1.holdSec, 1e-6f); assertEquals(1.15f, spec1.fadeSec, 1e-6f); assertEquals(1.00f, spec1.sparkIntensity, 1e-6f)
        assertEquals(2.50f, spec2.totalSec, 1e-6f); assertEquals(0.60f, spec2.holdSec, 1e-6f); assertEquals(1.90f, spec2.fadeSec, 1e-6f); assertEquals(1.25f, spec2.sparkIntensity, 1e-6f)
        assertEquals(3.60f, spec3.totalSec, 1e-6f); assertEquals(0.80f, spec3.holdSec, 1e-6f); assertEquals(2.80f, spec3.fadeSec, 1e-6f); assertEquals(1.50f, spec3.sparkIntensity, 1e-6f)

        assertEquals(1, advanceCometWarmupStage(0))
        assertEquals(2, advanceCometWarmupStage(1))
        assertEquals(3, advanceCometWarmupStage(2))
        assertEquals(3, advanceCometWarmupStage(3))

        // Stage 1: smooth ease-in over 0.10s, holds 1.0 until 0.45s, smoothstep midpoint ~0.50 at 1.025s, returns to 0.0 at 1.60s
        assertEquals(0f, computeCometColorBlend(10.00f, 10f, 1, 1, 1), 1e-6f)
        assertEquals(1, effectiveCometWarmupStage(10.00f, 10f, 1, 1, 1))
        assertEquals(0.5f, computeCometColorBlend(10.05f, 10f, 1, 1, 1), 1e-5f)
        assertEquals(1f, computeCometColorBlend(10.10f, 10f, 1, 1, 1), 1e-6f)
        assertEquals(1f, computeCometColorBlend(10.45f, 10f, 1, 1, 1), 1e-6f)
        val mid1 = computeCometColorBlend(11.025f, 10f, 1, 1, 1)
        assertEquals(0.50f, mid1, 1e-5f)
        assertEquals(0f, computeCometColorBlend(11.60f, 10f, 1, 1, 1), 1e-6f)
        assertEquals(0, effectiveCometWarmupStage(11.60f, 10f, 1, 1, 1))

        // Stage 2: holds at 1.0 until 0.60s, smoothstep midpoint ~0.50 at 1.55s, active at 2.10s, cooled at 2.50s
        assertEquals(1f, computeCometColorBlend(10.60f, 10f, 2, 1, 1), 1e-6f)
        assertEquals(0.50f, computeCometColorBlend(11.55f, 10f, 2, 1, 1), 1e-5f)
        assertEquals(2, effectiveCometWarmupStage(12.10f, 10f, 2, 1, 1))
        assertEquals(0f, computeCometColorBlend(12.50f, 10f, 2, 1, 1), 1e-6f)
        assertEquals(0, effectiveCometWarmupStage(12.50f, 10f, 2, 1, 1))

        // Stage 3: holds at 1.0 until 0.80s, smoothstep midpoint ~0.50 at 2.20s, active at 3.20s, cooled & reset at 3.60s
        assertEquals(1f, computeCometColorBlend(10.80f, 10f, 3, 1, 1), 1e-6f)
        assertEquals(0.50f, computeCometColorBlend(12.20f, 10f, 3, 1, 1), 1e-5f)
        assertEquals(3, effectiveCometWarmupStage(13.20f, 10f, 3, 1, 1))
        assertEquals(0f, computeCometColorBlend(13.60f, 10f, 3, 1, 1), 1e-6f)
        assertEquals(0, effectiveCometWarmupStage(13.60f, 10f, 3, 1, 1))

        // First pass base palette never flips mid-flight when unlockedAurora turns true
        val tFirst = (10..40).map { it.toFloat() }.firstOrNull { cometPassAt(it, unlockedAurora = false, sessionSalt = 1)?.passId == 1 }
            ?: error("Expected cycle 0 comet pass")
        val firstBefore = cometPassAt(tFirst, unlockedAurora = false, sessionSalt = 1)!!
        val firstAfter = cometPassAt(tFirst, unlockedAurora = true, sessionSalt = 1)!!
        assertEquals(firstBefore.palette, firstAfter.palette)

        val native = blendCometPalette(CometPalette.ICE_SILVER, CometPalette.ROSE_NEBULA, 0f)
        assertEquals(CometPalette.ICE_SILVER.ionCore, native.ionCore)
        val fullShift = blendCometPalette(CometPalette.ICE_SILVER, CometPalette.ROSE_NEBULA, 1f)
        assertEquals(CometPalette.ROSE_NEBULA.ionCore, fullShift.ionCore)
    }

    @Test
    fun gapExclusionAllowsOpenSkyAndForgivingEdgeButBlocksDeepCardBody() {
        val rects = listOf(SkyExclusionRect(left = 100f, top = 200f, right = 500f, bottom = 600f))
        val forgivenessPx = 14f * 3f // 14dp at 3x density = 42px

        // Open sky outside card
        assertFalse(isPointBlockedByCards(50f, 150f, rects, forgivenessPx))
        assertFalse(isPointBlockedByCards(520f, 400f, rects, forgivenessPx))

        // Inside card but within ~2.5mm forgiving outer edge strip
        assertFalse(isPointBlockedByCards(120f, 400f, rects, forgivenessPx))
        assertFalse(isPointBlockedByCards(300f, 242f, rects, forgivenessPx))
        assertFalse(isPointBlockedByCards(480f, 580f, rects, forgivenessPx))

        // Deep interior strictly blocked
        assertTrue(isPointBlockedByCards(143f, 400f, rects, forgivenessPx))
        assertTrue(isPointBlockedByCards(300f, 400f, rects, forgivenessPx))
        assertTrue(isPointBlockedByCards(300f, 557f, rects, forgivenessPx))
    }

    @Test
    fun compassFramingCircularAzimuthZoomBoundsAndAltRangeWorkCleanly() {
        assertEquals(40.0, SkyDomeMath.COMPASS_START_FOV_DEG, 1e-6)
        assertEquals(22.0, SkyDomeMath.COMPASS_MIN_FOV_DEG, 1e-6)
        assertEquals(22.0, SkyDomeMath.clampCompassFov(12.0), 1e-6)
        assertEquals(78.0, SkyDomeMath.clampCompassFov(95.0), 1e-6)
        assertEquals(54.0, SkyDomeMath.clampCompassFov(54.0), 1e-6)
        assertEquals(42.5, SkyDomeMath.clampCompassFov(42.5), 1e-6)

        assertEquals(-10.0, SkyDomeMath.clampCompassSensorAlt(-20.0), 1e-6)
        assertEquals(80.0, SkyDomeMath.clampCompassSensorAlt(88.0), 1e-6)
        assertEquals(10.0, SkyDomeMath.shortestAngleDeltaDeg(355.0, 5.0), 1e-6)
        assertEquals(-10.0, SkyDomeMath.shortestAngleDeltaDeg(5.0, 355.0), 1e-6)

        val levelAlt = SkyDomeMath.compassTargetAltDeg(0.0, SkyDomeMath.COMPASS_START_FOV_DEG)
        val zenithAlt = SkyDomeMath.compassTargetAltDeg(80.0, SkyDomeMath.COMPASS_START_FOV_DEG)
        assertTrue("Level phone should sit in low-horizon portrait band: $levelAlt", levelAlt in 29.0..35.0)
        assertEquals(82.0, zenithAlt, 1e-6)
        val proj = SkyDomeMath.projectHorizontalToAtlas(0.0, 180.0, 180.0, levelAlt, SkyDomeMath.COMPASS_START_FOV_DEG)
        assertTrue("Horizon should sit low for portrait H/W (sy ~1.52..1.75): $proj", proj != null && proj.second in 1.52..1.75)
        val yFrac = 0.5 + proj!!.second / (2.0 * SkyDomeMath.DEFAULT_COMPASS_ASPECT_RATIO)
        assertTrue("Default portrait horizon yFrac should sit in 0.86..0.88: $yFrac", yFrac in 0.86..0.88)
        val levelAlt54 = SkyDomeMath.compassTargetAltDeg(0.0, SkyDomeMath.DEFAULT_ATLAS_FOV_DEG)
        val proj54 = SkyDomeMath.projectHorizontalToAtlas(0.0, 180.0, 180.0, levelAlt54, SkyDomeMath.DEFAULT_ATLAS_FOV_DEG)
        val yFrac54 = 0.5 + proj54!!.second / (2.0 * SkyDomeMath.DEFAULT_COMPASS_ASPECT_RATIO)
        assertTrue("Default 54deg compass horizon yFrac should sit in 0.86..0.88: $yFrac54", yFrac54 in 0.86..0.88)

        assertTrue("Compass disengage threshold must be in 32..36dp: $COMPASS_PAN_DISENGAGE_DP", COMPASS_PAN_DISENGAGE_DP in 32f..36f)
        assertEquals(80L, COMPASS_PINCH_GRACE_MS)
        val density = 3f
        assertFalse(shouldDisengageCompassOnPan(true, 1, false, 150f, density, elapsedSinceDownMs = 50L, panDeltaX = 10f))
        assertFalse(shouldDisengageCompassOnPan(true, 1, false, 90f, density, elapsedSinceDownMs = 120L, panDeltaX = 10f))
        assertTrue(shouldDisengageCompassOnPan(true, 1, false, 105f, density, elapsedSinceDownMs = 80L, panDeltaX = 10f))
        assertFalse(shouldDisengageCompassOnPan(true, 1, true, 200f, density, elapsedSinceDownMs = 200L, panDeltaX = 10f))
        assertFalse(shouldDisengageCompassOnPan(true, 2, false, 200f, density, elapsedSinceDownMs = 200L, panDeltaX = 10f))
        assertTrue(shouldDisengageCompassOnPan(false, 1, false, 1f, density, elapsedSinceDownMs = 5L, panDeltaX = 1f))
        val highFrame = SkyDomeMath.projectSkyAtlas(
            epochMillis = 1_735_689_600_000L, viewAzDeg = 180.0, viewAltDeg = 80.0, fovDeg = 40.0,
        )
        assertEquals(80.0, highFrame.viewAltDeg, 1e-6)
        assertEquals(40.0, highFrame.fovDeg, 1e-6)
    }

    @Test
    fun sputnikDynamicFlybyHapticsAndCardEdgeTapInterceptPolicy() {
        // Active only on Tab 0 with active pass, resumed, no reduced motion, haptics on, no modal, not scrubbing
        assertTrue(shouldPlaySputnikFlybyHaptics(0, true, false, true, false, false, activeSputnikPassId = 1))
        assertFalse(shouldPlaySputnikFlybyHaptics(0, true, false, true, false, false, activeSputnikPassId = -1))
        // Card tabs silent
        assertFalse(shouldPlaySputnikFlybyHaptics(1, true, false, true, false, false, activeSputnikPassId = 1))
        assertFalse(shouldPlaySputnikFlybyHaptics(2, true, false, true, false, false, activeSputnikPassId = 1))
        assertFalse(shouldPlaySputnikFlybyHaptics(3, true, false, true, false, false, activeSputnikPassId = 1))
        // Modal or scrub silences even on Tab 0
        assertFalse(shouldPlaySputnikFlybyHaptics(0, true, false, true, true, false, activeSputnikPassId = 1))
        assertFalse(shouldPlaySputnikFlybyHaptics(0, true, false, true, false, true, activeSputnikPassId = 1))
        // Return to Tab 0 mid-pass resumes immediately
        assertTrue(shouldPlaySputnikFlybyHaptics(0, true, false, true, false, false, activeSputnikPassId = 1))

        val rects = listOf(SkyExclusionRect(left = 100f, top = 200f, right = 500f, bottom = 600f))
        val edgePx = 12f * 3f
        val hitPx = 52f * 3f
        // Open sky near Sputnik -> intercept
        assertTrue(shouldInterceptSputnikEdgeTap(90f, 190f, 120f, 210f, hitPx, rects, edgePx))
        // Forgiving outer edge strip of card near Sputnik -> intercept
        assertTrue(shouldInterceptSputnikEdgeTap(120f, 220f, 120f, 210f, hitPx, rects, edgePx))
        // Deep interior of card -> NEVER intercept
        assertFalse(shouldInterceptSputnikEdgeTap(250f, 350f, 250f, 350f, hitPx, rects, edgePx))
        // Open sky far from Sputnik -> NEVER intercept
        assertFalse(shouldInterceptSputnikEdgeTap(20f, 20f, 400f, 400f, hitPx, rects, edgePx))
    }

    @Test
    fun sputnikFirstLaunchDailyWelcomeAndOrganicIrregularSchedule() {
        // First launch of the day: guaranteed passId=1 right at STARTUP_SPUTNIK_MORATORIUM_SEC.
        val welcome = sputnikPassAt(STARTUP_SPUTNIK_MORATORIUM_SEC, sessionSalt = 7, firstLaunchToday = true)
        assertTrue(welcome != null && welcome.passId == 1 && abs(welcome.elapsed) < 1e-5f)

        // Repeat launches on the same day: never fires before 60s, always fires in 60..120s, varies with salt.
        val repeatStarts = mutableSetOf<Float>()
        for (salt in intArrayOf(0, 1, 7, 42, 137, 2026, 9999)) {
            assertEquals(null, sputnikPassAt(2.5f, sessionSalt = salt, firstLaunchToday = false))
            assertEquals(null, sputnikPassAt(10.0f, sessionSalt = salt, firstLaunchToday = false))
            assertEquals(null, sputnikPassAt(59.99f, sessionSalt = salt, firstLaunchToday = false))
            val start = sputnikPassStartSec(0, sessionSalt = salt, firstLaunchToday = false)
            assertTrue("repeat start=$start out of 60..120s", start in 60.0f..120.0f)
            assertTrue(sputnikPassAt(start + 0.1f, sessionSalt = salt, firstLaunchToday = false)?.passId == 1)
            repeatStarts.add(start)
        }
        assertTrue("Expected salt-varied repeat start delays, got $repeatStarts", repeatStarts.size >= 5)

        // Subsequent passes: cumulative irregular intervals in 90..150s (1.5-2.5 min), non-equal and salt-dependent.
        val gapsSalt7 = (1..8).map { i ->
            val g = sputnikPassStartSec(i, 7, true) - sputnikPassStartSec(i - 1, 7, true)
            assertTrue("gap[$i]=$g out of 90..150s", g in 90.0f..150.0f)
            g
        }
        assertTrue("Expected organic gap spread >= 30s, got $gapsSalt7", gapsSalt7.maxOrNull()!! - gapsSalt7.minOrNull()!! >= 30f)
        val gapsSalt42 = (1..8).map { i -> sputnikPassStartSec(i, 42, true) - sputnikPassStartSec(i - 1, 42, true) }
        assertNotEquals("Expected different irregular schedules across salts", gapsSalt7, gapsSalt42)

        // Premiere consumption at early progress (0.08f) keeps current pass intact and blocks replay next session.
        val prevSalt = SkySessionClock.sessionSalt
        val prevEpoch = SkySessionClock.cometResumeEpoch
        val prevFirst = SkySessionClock.isFirstLaunchToday
        val prevSessionFirst = SkySessionClock.sessionFirstLaunchToday
        val prevWaveEpoch = SkySessionClock.premiereWaveFiredForEpoch
        try {
            SkySessionClock.sessionSalt = 7
            SkySessionClock.forceFirstLaunchPremiere()
            assertTrue(SkySessionClock.isFirstLaunchToday)
            assertTrue(SkySessionClock.sessionFirstLaunchToday)
            assertEquals(-1, SkySessionClock.premiereWaveFiredForEpoch)
            val start1 = sputnikPassStartSec(0, 7, firstLaunchToday = true)
            val dur1 = sputnikPassDurationSec(0, 7)
            assertEquals(1, currentSessionSputnik(start1 + dur1 * 0.08f)?.passId)
            SkySessionClock.premiereWaveFiredForEpoch = SkySessionClock.cometResumeEpoch
            SkySessionClock.consumeFirstLaunchPremiere()
            assertFalse(SkySessionClock.isFirstLaunchToday)
            assertTrue(SkySessionClock.sessionFirstLaunchToday)
            assertEquals(1, currentSessionSputnik(start1 + dur1 * 0.98f)?.passId)
            SkySessionClock.advanceCometSession()
            assertFalse(SkySessionClock.sessionFirstLaunchToday)
            assertEquals(null, currentSessionSputnik(STARTUP_SPUTNIK_MORATORIUM_SEC))
            SkySessionClock.forceFirstLaunchPremiere()
            assertTrue(SkySessionClock.isFirstLaunchToday)
            assertEquals(-1, SkySessionClock.premiereWaveFiredForEpoch)
        } finally {
            SkySessionClock.sessionSalt = prevSalt
            SkySessionClock.cometResumeEpoch = prevEpoch
            SkySessionClock.isFirstLaunchToday = prevFirst
            SkySessionClock.sessionFirstLaunchToday = prevSessionFirst
            SkySessionClock.premiereWaveFiredForEpoch = prevWaveEpoch
        }
    }

    @Test
    fun sparseTwinklePoolIsStrictlyBoundedSmoothAndOrganic() {
        assertEquals(2, SPARSE_TWINKLE_SLOT_COUNT)
        assertTrue(SPARSE_TWINKLE_MIN_DUR_SEC == 1.6f && SPARSE_TWINKLE_MAX_DUR_SEC == 2.6f)
        assertTrue(SPARSE_TWINKLE_MIN_COOLDOWN_SEC == 3.5f && SPARSE_TWINKLE_MAX_COOLDOWN_SEC == 7.5f)
        for (edge in floatArrayOf(-0.1f, 0f, 1f, 1.2f)) {
            val s = computeSparseTwinkleSample(edge, edge * 2.0f, seedIdx = 17, strength = 1f)
            assertEquals(0f, s.alphaLift, 1e-6f); assertEquals(1f, s.radiusMul, 1e-6f); assertEquals(1f, s.haloMul, 1e-6f)
        }
        val samples = (1..99).map { i ->
            val u = i / 100f
            computeSparseTwinkleSample(u, u * 2.2f, seedIdx = 31, strength = 1f)
        }
        var minLift = 1f; var maxLift = 0f; var maxHalo = 1f
        for (s in samples) {
            assertTrue("alphaLift out of bounds: ${s.alphaLift}", s.alphaLift in 0f..0.381f)
            assertTrue("radiusMul out of bounds: ${s.radiusMul}", s.radiusMul in 1f..1.281f)
            assertTrue("haloMul out of bounds: ${s.haloMul}", s.haloMul in 1f..1.281f)
            minLift = minOf(minLift, s.alphaLift); maxLift = maxOf(maxLift, s.alphaLift); maxHalo = maxOf(maxHalo, s.haloMul)
        }
        assertTrue("Expected noticeable peak alpha lift >= 0.25f, got $maxLift", maxLift >= 0.25f)
        assertTrue("Expected noticeable halo breath >= 1.18x, got $maxHalo", maxHalo >= 1.18f)
        assertTrue("Expected organic dual-frequency shimmer variation", maxLift - minLift >= 0.15f)
    }
}
