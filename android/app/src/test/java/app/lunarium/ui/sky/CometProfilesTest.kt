package app.lunarium.ui.sky

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CometProfilesTest {
    @Test
    fun catalogDefinesTenDistinctProfilesWithSafeBrightnessBounds() {
        assertEquals(10, COMET_PROFILE_CATALOG.size)
        assertEquals(10, COMET_PROFILE_CATALOG.map { it.profileId }.toSet().size)
        assertEquals(10, COMET_PROFILE_CATALOG.map { it.shape }.toSet().size)

        for (p in COMET_PROFILE_CATALOG) {
            assertTrue("${p.profileId} dustOuterAlpha out of safe range", p.dustOuterAlpha in 0f..0.16f)
            assertTrue("${p.profileId} dustInnerAlpha out of safe range", p.dustInnerAlpha in 0f..0.12f)
            assertTrue("${p.profileId} dustHaloAlpha out of safe range", p.dustHaloAlpha in 0f..0.06f)
            assertTrue("${p.profileId} ionOuterAlpha out of safe range", p.ionOuterAlpha in 0f..0.14f)
            assertTrue("${p.profileId} ionCoreAlpha out of safe range", p.ionCoreAlpha in 0f..0.16f)
            assertTrue("${p.profileId} secondaryProngAlpha out of safe range", p.secondaryProngAlpha in 0f..0.12f)
            assertTrue("${p.profileId} antiTailAlpha out of safe range", p.antiTailAlpha in 0f..0.12f)
            assertTrue("${p.profileId} antiTailLenMul out of safe range", p.antiTailLenMul in 0f..0.40f)
            if (p.shape == CometShape.SUNWARD_ANTITAIL) {
                assertTrue("SUNWARD_ANTITAIL must enable antiTail", p.antiTailAlpha > 0f && p.antiTailLenMul > 0f)
            } else {
                assertEquals("${p.profileId} antiTailAlpha must be disabled", 0f, p.antiTailAlpha, 1e-6f)
                assertEquals("${p.profileId} antiTailLenMul must be disabled", 0f, p.antiTailLenMul, 1e-6f)
            }
            assertTrue("${p.profileId} wingAlpha out of safe range", p.wingAlpha in 0f..0.10f)
            assertTrue("${p.profileId} comaPeakAlpha out of safe range", p.comaPeakAlpha in 0.40f..0.54f)
            assertTrue(
                "${p.profileId} must render at least dust or ion",
                p.dustOuterAlpha > 0f || p.ionOuterAlpha > 0f || p.ionCoreAlpha > 0f,
            )
        }
    }

    @Test
    fun selectionByPassIdIsDeterministicAntiRepeatAndCoversAllTenProfiles() {
        for (salt in intArrayOf(0, 1, 7, 42, 137, 2026, 9999)) {
            for (passId in 1..30) {
                val first = cometProfileForPass(passId, salt)
                val second = cometProfileForPass(passId, salt)
                assertEquals("Selection must be deterministic for passId=$passId salt=$salt", first, second)
                val next = cometProfileForPass(passId + 1, salt)
                assertNotEquals(
                    "Adjacent passes $passId and ${passId + 1} must not repeat for salt=$salt",
                    first.profileId,
                    next.profileId,
                )
            }
            for (startPass in listOf(1, 5, 11, 20)) {
                val window = (startPass until startPass + 10).map { cometProfileForPass(it, salt).profileId }.toSet()
                assertEquals(
                    "10 consecutive passes starting at $startPass (salt=$salt) must cover all 10 profiles",
                    10,
                    window.size,
                )
            }
        }
    }

    @Test
    fun allTenProfilesHaveDistinctStructuralSilhouettes() {
        val ionNeedle = cometProfileFor(CometShape.PURE_ION_NEEDLE)
        val dustPlume = cometProfileFor(CometShape.PURE_DUST_PLUME)
        val vFork = cometProfileFor(CometShape.SHARP_V_FORK)
        val teardrop = cometProfileFor(CometShape.MISTY_TEARDROP)
        val gossamer = cometProfileFor(CometShape.TEAL_GOSSAMER_HAIR)
        val amber = cometProfileFor(CometShape.CRESCENT_AMBER_SWEEP)
        val antiTail = cometProfileFor(CometShape.SUNWARD_ANTITAIL)
        val parallel = cometProfileFor(CometShape.TWIN_PARALLEL_RIBBONS)
        val triple = cometProfileFor(CometShape.TRIPLE_FAN_CROWN)
        val classic = cometProfileFor(CometShape.CLASSIC_TWIN_TAIL)

        // Upgraded ion spear: twin-spike silhouette with soft dust mist backing (no bare needle).
        assertTrue(ionNeedle.dustOuterAlpha > 0.05f && ionNeedle.hasInnerDustCore)
        assertTrue(ionNeedle.ionCoreAlpha > classic.ionCoreAlpha)
        assertTrue(ionNeedle.secondaryProngAlpha > 0.07f && ionNeedle.secondaryProngLenMul >= 0.7f)

        // Pure dust plume: zero ion beam, wide curved dust plume, lush coma.
        assertEquals(0f, dustPlume.ionOuterAlpha, 1e-6f)
        assertEquals(0f, dustPlume.ionCoreAlpha, 1e-6f)
        assertTrue(dustPlume.fanBaseMinDp > classic.fanBaseMinDp)
        assertTrue(dustPlume.dustCtrlYFactor > classic.dustCtrlYFactor)

        // Sharp V-fork: widest diverging secondary prong with soft dust mist backing.
        assertTrue(vFork.dustOuterAlpha > 0.04f && vFork.hasInnerDustCore)
        assertTrue(vFork.ionSplayRad in 0.10f..0.12f)
        assertTrue(vFork.secondaryProngAlpha > classic.secondaryProngAlpha * 2.5f)
        assertTrue(vFork.secondaryProngLenMul >= 0.9f)

        // Misty teardrop: puffed coma + short compact stubby veil, zero rigid ion beam.
        assertEquals(0f, teardrop.ionOuterAlpha, 1e-6f)
        assertEquals(0f, teardrop.ionCoreAlpha, 1e-6f)
        assertTrue(teardrop.comaOuterScale >= 1.4f)
        assertTrue(teardrop.ionLenMul < 0.55f && teardrop.dustLenMul < 0.55f)

        // Upgraded teal gossamer trident: longest teal plasma stream with side wings and soft dust veil.
        assertTrue(gossamer.dustOuterAlpha > 0.04f && gossamer.hasInnerDustCore)
        assertTrue(gossamer.ionLenMul > ionNeedle.ionLenMul)
        assertTrue(gossamer.wingAlpha > 0.05f && gossamer.wingAngleRad >= 0.10f && gossamer.wingLenMul > 0.6f)
        assertTrue(gossamer.ionTealBias > 0.5f)

        // Crescent amber sweep: pure curved amber dust fan, zero rigid ion beam.
        assertEquals(0f, amber.ionOuterAlpha, 1e-6f)
        assertEquals(0f, amber.ionCoreAlpha, 1e-6f)
        assertTrue(amber.dustCtrlYFactor > dustPlume.dustCtrlYFactor)
        assertTrue(amber.dustWarmBias > 0.7f)

        // Sunward anti-tail: active forward anti-tail spike + 2nd trailing ray + luminous dust veil.
        assertTrue(antiTail.dustOuterAlpha > 0.06f && antiTail.hasInnerDustCore)
        assertTrue(antiTail.antiTailAlpha > 0.05f && antiTail.antiTailLenMul in 0.2f..0.4f)
        assertTrue(antiTail.secondaryProngAlpha > 0.06f && antiTail.secondaryProngLenMul >= 0.7f)

        // Twin parallel ribbons: visible gap between two side-by-side streams with soft dust mist.
        assertTrue(parallel.dustOuterAlpha > 0.04f && parallel.hasInnerDustCore)
        assertTrue(parallel.parallelGapDp >= 5f && parallel.secondaryProngAlpha > 0.07f)

        // Triple fan crown: symmetric side wings flanking central ray with soft dust mist.
        assertTrue(triple.dustOuterAlpha > 0.04f && triple.hasInnerDustCore)
        assertTrue(triple.wingAlpha > 0.05f && triple.wingAngleRad > 0.12f && triple.wingLenMul > 0.6f)

        // Classic twin tail: balanced dust angle + inner dust core + both ion and dust visible.
        assertTrue(classic.hasInnerDustCore && classic.dustOuterAlpha > 0.09f && classic.ionCoreAlpha > 0.10f)

        // Zero bare single-line needles anywhere in catalog; lush dust + multi-ray richness.
        val bareNeedleCount = COMET_PROFILE_CATALOG.count {
            it.dustOuterAlpha == 0f && it.secondaryProngAlpha == 0f && it.wingAlpha == 0f && it.antiTailAlpha == 0f
        }
        val multiRayCount = COMET_PROFILE_CATALOG.count {
            it.secondaryProngAlpha > 0f || it.wingAlpha > 0f || it.antiTailAlpha > 0f || it.parallelGapDp > 0f
        }
        val pureDustCount = COMET_PROFILE_CATALOG.count { it.ionOuterAlpha == 0f && it.ionCoreAlpha == 0f && it.dustOuterAlpha > 0f }
        assertEquals("Expected zero bare thin single-line needle profiles", 0, bareNeedleCount)
        assertTrue("Expected >= 7 multi-ray/twin/anti-tail profiles, got $multiRayCount", multiRayCount >= 7)
        assertTrue("Expected >= 3 pure dust/teardrop profiles, got $pureDustCount", pureDustCount >= 3)
        val comaMin = COMET_PROFILE_CATALOG.minOf { it.comaOuterScale }
        val comaMax = COMET_PROFILE_CATALOG.maxOf { it.comaOuterScale }
        assertTrue("Expected noticeable coma size variety, got $comaMin..$comaMax", comaMax - comaMin >= 0.50f)
    }

    @Test
    fun resumeEpochAdvancesFirstCometWithoutRepeatingFamilyAndUnlocksVariedPalettes() {
        val prevSalt = SkySessionClock.sessionSalt
        val prevEpoch = SkySessionClock.cometResumeEpoch
        try {
            SkySessionClock.sessionSalt = 100
            SkySessionClock.cometResumeEpoch = 0
            val firstPassShapes = mutableListOf<CometShape>()
            val firstPassFamilies = mutableListOf<CometSilhouetteFamily>()
            val firstPassPalettes = mutableSetOf<CometPalette>()
            for (ep in 0 until 10) {
                val salt = SkySessionClock.sessionSalt
                val first = (130..150).firstNotNullOf { cometPassAt(it * 0.1f, unlockedAurora = false, sessionSalt = salt) }
                assertEquals(1, first.passId)
                firstPassShapes.add(first.shape)
                firstPassFamilies.add(cometProfileFor(first.shape).family)
                firstPassPalettes.add(first.palette)
                if (ep > 0) {
                    assertNotEquals("Resume epoch $ep repeated comet #1 shape", firstPassShapes[ep - 1], first.shape)
                    assertNotEquals("Resume epoch $ep repeated comet #1 family", firstPassFamilies[ep - 1], firstPassFamilies[ep])
                }
                SkySessionClock.advanceCometSession()
            }
            assertEquals("10 resume epochs must cover all 10 shapes on pass #1", 10, firstPassShapes.toSet().size)
            assertEquals(10, SkySessionClock.cometResumeEpoch)
            assertTrue("Expected richer palette variety from pass #1, got $firstPassPalettes", firstPassPalettes.size >= 5)
            assertFalse("Locked pass #1 must not expose AURORA_OPAL", firstPassPalettes.contains(CometPalette.AURORA_OPAL))
        } finally {
            SkySessionClock.sessionSalt = prevSalt
            SkySessionClock.cometResumeEpoch = prevEpoch
        }
    }

    @Test
    fun consecutivePassesNeverRepeatSilhouetteFamily() {
        for (salt in intArrayOf(0, 1, 7, 42, 137, 2026, 9999)) {
            for (passId in 1..25) {
                val a = cometProfileForPass(passId, salt)
                val b = cometProfileForPass(passId + 1, salt)
                assertNotEquals(
                    "Adjacent passes $passId/${passId + 1} repeated family ${a.family} for salt=$salt",
                    a.family,
                    b.family,
                )
            }
        }
    }

    @Test
    fun twoColorSplitDuosContrastCoolIonAgainstWarmDustAndShimmerNaturally() {
        assertEquals(TAP_SHIFT_PALETTES.size, TAP_SPLIT_DUOS.size)
        for (palette in TAP_SHIFT_PALETTES) {
            val duo = splitDuoForPalette(palette)
            val ionCool = duo.ionCore.blue > duo.ionCore.red || duo.ionCore.green > duo.ionCore.red
            val dustWarm = duo.dustInner.red > duo.dustInner.blue
            assertTrue("${duo.id} ionCore must be cool-tinted", ionCool)
            assertTrue("${duo.id} dustInner must be warm-tinted", dustWarm)

            val native = blendCometSplitColors(CometPalette.ICE_SILVER, duo, 0f)
            assertEquals(CometPalette.ICE_SILVER.ionCore, native.ionCore)
            val split = blendCometSplitColors(CometPalette.ICE_SILVER, duo, 1f)
            assertEquals(duo.ionCore, split.ionCore)
            assertEquals(duo.dustInner, split.dustInner)
            assertNotEquals(split.ionCore, split.dustInner)
        }

        val mkPass = { passId: Int, elapsedFrac: Float ->
            CometPass(
                passId = passId, elapsed = 30f * elapsedFrac, dur = 30f, yFrac = 0.3f, dir = 1f,
                slope = 0.1f, bendFrac = 0.03f, scale = 0.85f, shape = CometShape.CLASSIC_TWIN_TAIL,
                palette = CometPalette.ICE_SILVER, ionLenDp = 260f, dustLenDp = 230f,
                dustFanWidthDp = 36f, dustAngleRad = 0.34f, particleCount = 24,
            )
        }
        val activePasses = (1..10).count { naturalCometShimmer(mkPass(it, 0.50f), salt = 7) != null }
        assertEquals("Exactly 3 of 10 passes (~30%) should carry natural two-color shimmer", 3, activePasses)
        val shimmeringPassId = (1..10).first { naturalCometShimmer(mkPass(it, 0.50f), salt = 7) != null }
        assertEquals(null, naturalCometShimmer(mkPass(shimmeringPassId, 0.10f), salt = 7))
        assertEquals(null, naturalCometShimmer(mkPass(shimmeringPassId, 0.90f), salt = 7))
        val peak = naturalCometShimmer(mkPass(shimmeringPassId, 0.50f), salt = 7)!!
        assertTrue("Expected noticeable mid-pass natural shimmer wave, got ${peak.blend}", peak.blend in 0.5f..0.85f)
    }

    @Test
    fun cometTrailCurveReflectsDistinctProfileCurvature() {
        val mkPass = { shape: CometShape ->
            val p = cometProfileFor(shape)
            CometPass(
                passId = 1, elapsed = 10f, dur = 30f, yFrac = 0.3f, dir = 1f,
                slope = 0.1f, bendFrac = 0.03f, scale = 0.85f, shape = shape,
                palette = CometPalette.ICE_SILVER, ionLenDp = 260f * p.ionLenMul, dustLenDp = 230f * p.dustLenMul,
                dustFanWidthDp = p.fanBaseMinDp, dustAngleRad = p.dustAngleRad,
                particleCount = 24,
            )
        }
        val cNeedle = cometTrailCurve(mkPass(CometShape.PURE_ION_NEEDLE), density = 3f)
        val cAmber = cometTrailCurve(mkPass(CometShape.CRESCENT_AMBER_SWEEP), density = 3f)
        val cTeardrop = cometTrailCurve(mkPass(CometShape.MISTY_TEARDROP), density = 3f)
        val cGossamer = cometTrailCurve(mkPass(CometShape.TEAL_GOSSAMER_HAIR), density = 3f)

        assertTrue("Amber sweep must curve much more than needle", abs(cAmber.dustCtrlY) > abs(cNeedle.dustCtrlY) * 4f)
        assertTrue("Gossamer hair must be much longer than teardrop", cGossamer.ionLen > cTeardrop.ionLen * 2.5f)
    }

    @Test
    fun allProfilesKeepSleekTailAnglesAndGentleCometGlide() {
        for (p in COMET_PROFILE_CATALOG) {
            assertTrue("${p.profileId} dustAngleRad=${p.dustAngleRad} > 0.16f", p.dustAngleRad <= 0.16f)
            assertTrue("${p.profileId} ionSplayRad=${p.ionSplayRad} > 0.12f", p.ionSplayRad <= 0.12f)
            assertTrue("${p.profileId} secondaryProngAngleOffsetRad=${p.secondaryProngAngleOffsetRad} > 0.14f", p.secondaryProngAngleOffsetRad <= 0.14f)
            assertTrue("${p.profileId} wingAngleRad=${p.wingAngleRad} > 0.15f", p.wingAngleRad <= 0.15f)
            if (p.shape != CometShape.CLASSIC_TWIN_TAIL) {
                assertTrue("${p.profileId} dustAngleRad=${p.dustAngleRad} > 0.14f", p.dustAngleRad <= 0.14f)
            }
        }
        var sampled = 0
        for (salt in intArrayOf(0, 7, 42, 137)) {
            for (tick in 0..4000) {
                val c = cometPassAt(tick * 0.25f, sessionSalt = salt) ?: continue
                val angleDeg = abs(kotlin.math.atan(c.slope)) * (180f / kotlin.math.PI.toFloat())
                assertTrue("salt=$salt angleDeg=$angleDeg out of 3..7.5", angleDeg in 2.99f..7.51f)
                assertTrue("salt=$salt bendFrac=${c.bendFrac} out of <=0.018", abs(c.bendFrac) <= 0.0181f)
                assertTrue("salt=$salt dustAngleRad=${c.dustAngleRad} > 0.16f", c.dustAngleRad <= 0.16f)
                sampled += 1
            }
        }
        assertTrue("Expected sampled comet passes, got $sampled", sampled > 20)
    }

    @Test
    fun sputnikGlossStateStaysMatteWhenUntappedAndGleamsWhenTapped() {
        val matte = computeSputnikGlossState(aura = 0f, rho = 0.8f, elapsedSec = 2.0f)
        assertEquals(0f, matte.metallicMix, 1e-6f)
        assertEquals(0f, matte.crescentAlpha, 1e-6f)
        assertEquals(0f, matte.horizonBandAlpha, 1e-6f)
        assertEquals(0f, matte.warmBounceAlpha, 1e-6f)
        assertEquals(0f, matte.solarGlintAlpha, 1e-6f)
        assertEquals(0f, matte.starFlareAlpha, 1e-6f)

        val glossy = computeSputnikGlossState(aura = 1f, rho = 0.6f, elapsedSec = 1.2f)
        assertEquals(1f, glossy.metallicMix, 1e-6f)
        assertTrue("Expected crisp crescent highlight", glossy.crescentAlpha >= 0.8f)
        assertTrue("Expected deep horizon band contrast", glossy.horizonBandAlpha >= 0.65f)
        assertTrue("Expected warm bounce rim", glossy.warmBounceAlpha >= 0.5f)
        assertTrue("Expected bright solar glint", glossy.solarGlintAlpha >= 0.45f)
        assertTrue("Expected star flare", glossy.starFlareAlpha > 0.3f)

        val moved = computeSputnikGlossState(aura = 1f, rho = 1.9f, elapsedSec = 2.8f)
        assertNotEquals("Solar glint should sweep across hemisphere", glossy.solarGlintOffsetX, moved.solarGlintOffsetX)
    }

    @Test
    fun cometTapColorTransitionIsContinuousWithoutMidFlightJump() {
        val salt = 7
        val mkPass = { passId: Int ->
            CometPass(
                passId = passId, elapsed = 15f, dur = 30f, yFrac = 0.3f, dir = 1f,
                slope = 0.08f, bendFrac = 0.01f, scale = 0.85f, shape = CometShape.CRESCENT_AMBER_SWEEP,
                palette = CometPalette.ICE_SILVER, ionLenDp = 240f, dustLenDp = 230f,
                dustFanWidthDp = 42f, dustAngleRad = 0.12f, particleCount = 24,
            )
        }
        val shimmerId = (1..10).first { naturalCometShimmer(mkPass(it), salt) != null }
        val plainId = (1..10).first { naturalCometShimmer(mkPass(it), salt) == null }
        val tapStart = 10f

        for (passId in listOf(shimmerId, plainId)) {
            val basePass = mkPass(passId)
            var prev: Pair<CometColorSet, Float>? = null
            for (step in 0..200) {
                val dt = step * 0.01f
                val now = tapStart + dt
                val blend = computeCometColorBlend(now, tapStart, 1, passId, passId)
                val override = if (effectiveCometWarmupStage(now, tapStart, 1, passId, passId) > 0) CometPalette.ROSE_NEBULA else null
                val cur = resolveCometColorsAndSplit(basePass, override, blend, salt)
                prev?.let { (pc, ps) ->
                    val maxSplitStep = abs(cur.second - ps)
                    assertTrue("pass=$passId dt=$dt splitBlend jump=$maxSplitStep", maxSplitStep < 0.16f)
                    val maxRgbStep = listOf(
                        abs(cur.first.ionCore.red - pc.ionCore.red), abs(cur.first.ionCore.green - pc.ionCore.green), abs(cur.first.ionCore.blue - pc.ionCore.blue),
                        abs(cur.first.dustInner.red - pc.dustInner.red), abs(cur.first.dustInner.green - pc.dustInner.green), abs(cur.first.dustInner.blue - pc.dustInner.blue),
                        abs(cur.first.comaHalo.red - pc.comaHalo.red), abs(cur.first.comaHalo.green - pc.comaHalo.green), abs(cur.first.comaHalo.blue - pc.comaHalo.blue),
                    ).maxOrNull()!!
                    assertTrue("pass=$passId dt=$dt color jump=$maxRgbStep", maxRgbStep < 0.16f)
                }
                prev = cur
            }
            // At dt=0 and dt=1.60s, resolved colors must match untouched natural/base colors exactly.
            val untouched = resolveCometColorsAndSplit(basePass, null, 0f, salt)
            assertEquals(untouched, resolveCometColorsAndSplit(basePass, CometPalette.ROSE_NEBULA, 0f, salt))
        }

        // Catch #1 flipping unlockedAurora mid-pass must not mutate active pass lock.
        val prevEpoch = SkySessionClock.cometResumeEpoch
        try {
            SkySessionClock.advanceCometSession()
            assertFalse(SkySessionClock.unlockedAuroraForPass(passId = 1, currentUnlocked = false))
            assertFalse(SkySessionClock.unlockedAuroraForPass(passId = 1, currentUnlocked = true))
            assertTrue(SkySessionClock.unlockedAuroraForPass(passId = 2, currentUnlocked = true))
        } finally {
            SkySessionClock.cometResumeEpoch = prevEpoch
        }
    }

    @Test
    fun cometDirectionMatchesSunSideForEveryLunarPhaseAndTailTrailsBehind() {
        val sampleSec = (130..150).firstNotNullOf { tick ->
            val t = tick * 0.1f
            if (cometPassAt(t, sessionSalt = 7) != null) t else null
        }
        val phases = (0..99).map { it / 100.0 } + listOf(-0.25, -0.01, 1.0, 1.25, 1.75)
        for (salt in intArrayOf(0, 7, 42, 137)) {
            for (phase in phases) {
                val norm = ((phase % 1.0) + 1.0) % 1.0
                val expectedDir = if (norm < 0.5) 1f else -1f
                val pass = cometPassAt(sampleSec, sessionSalt = salt, moonPhase = phase) ?: continue
                assertEquals("salt=$salt phase=$phase (norm=$norm) wrong dir", expectedDir, pass.dir, 1e-6f)
                val curve = cometTrailCurve(pass, density = 3f)
                assertTrue("ion tail must trail behind head (-X)", curve.ionEndX < 0f && curve.ionCtrlX < 0f)
                assertTrue("dust tail must trail behind head (-X)", curve.dustEndX < 0f && curve.dustCtrlX < 0f)
            }
        }
    }

    @Test
    fun twoPhaseCometCadenceStartsLivelyThenSettlesIntoCalmRhythm() {
        assertEquals(75f, cometCycleWindowSec(0), 1e-5f)
        assertEquals(75f, cometCycleWindowSec(1), 1e-5f)
        assertEquals(185f, cometCycleWindowSec(2), 1e-5f)
        assertEquals(185f, cometCycleWindowSec(5), 1e-5f)
        assertEquals(STARTUP_SPUTNIK_MORATORIUM_SEC, cometCycleStartSec(0), 1e-5f)
        assertEquals(STARTUP_SPUTNIK_MORATORIUM_SEC + 75f, cometCycleStartSec(1), 1e-5f)
        assertEquals(STARTUP_SPUTNIK_MORATORIUM_SEC + 150f, cometCycleStartSec(2), 1e-5f)
        assertEquals(STARTUP_SPUTNIK_MORATORIUM_SEC + 335f, cometCycleStartSec(3), 1e-5f)
        assertEquals(0, cometCycleIndexAt(1.9f)); assertEquals(0, cometCycleIndexAt(76.9f))
        assertEquals(1, cometCycleIndexAt(77f)); assertEquals(1, cometCycleIndexAt(151.9f))
        assertEquals(2, cometCycleIndexAt(152f)); assertEquals(2, cometCycleIndexAt(336.9f))
        assertEquals(3, cometCycleIndexAt(337f))
        for (salt in intArrayOf(1, 7, 42)) {
            val starts = mutableMapOf<Int, Float>()
            for (tick in 0..3600) {
                val sec = tick * 0.25f
                val c = cometPassAt(sec, sessionSalt = salt) ?: continue
                if (c.passId !in starts) starts[c.passId] = sec
            }
            assertTrue("pass 1 missing for salt=$salt", starts[1] != null && starts[1]!! in 13f..15.2f)
            assertTrue("pass 2 out of lively window for salt=$salt: ${starts[2]}", starts[2] != null && starts[2]!! in 87f..152f)
            val calmGap = starts[4]!! - starts[3]!!
            assertTrue("calm gap=$calmGap out of ~185s window for salt=$salt", calmGap in 140f..235f)
        }
    }
}
