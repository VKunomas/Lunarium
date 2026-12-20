package app.lunarium.ui.components

import androidx.compose.ui.graphics.Color
import app.lunarium.ui.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class TelescopeAtmosphereFxTest {

    @Test
    fun `returns exact neutral sample when stabilized or under reduced motion`() {
        val stabilized = computeTelescopeSeeing(timeSec = 12.3f, zoom = 4.2f, liveAtmosphereEnabled = false, reducedMotion = false)
        assertEquals(0f, stabilized.dxDp, 0f)
        assertEquals(0f, stabilized.dyDp, 0f)
        assertEquals(1f, stabilized.scaleFactor, 0f)
        assertEquals(0f, stabilized.shimmerAlpha, 0f)

        val reduced = computeTelescopeSeeing(timeSec = 12.3f, zoom = 4.2f, liveAtmosphereEnabled = true, reducedMotion = true)
        assertEquals(TelescopeSeeingSample.NEUTRAL, reduced)

        val bothOff = computeTelescopeSeeing(timeSec = 5.7f, zoom = 2.5f, liveAtmosphereEnabled = false, reducedMotion = true)
        assertEquals(TelescopeSeeingSample.NEUTRAL, bothOff)
    }

    @Test
    fun `active fallback seeing stays in realistic 0_25 to 0_95dp micro-boiling range`() {
        var maxOffset = 0f
        var sawScaleDelta = false
        var sawShimmer = false
        var minLucky = 1f
        var maxLucky = 0f

        for (step in 0..800) {
            val t = step * 0.03f
            val s = computeTelescopeSeeing(timeSec = t, zoom = 5f, liveAtmosphereEnabled = true, reducedMotion = false)
            assertTrue("dxDp out of bounds at t=$t: ${s.dxDp}", abs(s.dxDp) <= TELESCOPE_SEEING_MAX_OFFSET_DP)
            assertTrue("dyDp out of bounds at t=$t: ${s.dyDp}", abs(s.dyDp) <= TELESCOPE_SEEING_MAX_OFFSET_DP)
            assertTrue("scaleFactor out of bounds at t=$t: ${s.scaleFactor}", s.scaleFactor in TELESCOPE_SEEING_MIN_SCALE..TELESCOPE_SEEING_MAX_SCALE)
            assertTrue("shimmerAlpha out of bounds at t=$t: ${s.shimmerAlpha}", s.shimmerAlpha in 0f..0.060f)
            maxOffset = maxOf(maxOffset, abs(s.dxDp), abs(s.dyDp))
            if (abs(s.scaleFactor - 1f) > 0.001f) sawScaleDelta = true
            if (s.shimmerAlpha > 0.015f) sawShimmer = true
            val env = computeLuckySeeingEnvelope(t)
            assertTrue("lucky envelope out of bounds at t=$t: $env", env in 0.30f..1.0f)
            minLucky = minOf(minLucky, env)
            maxLucky = maxOf(maxLucky, env)
        }

        assertTrue("Expected fine high-zoom fallback >= 0.25dp, got $maxOffset", maxOffset >= TELESCOPE_SEEING_MIN_HIGH_ZOOM_DP)
        assertTrue("Expected fallback max <= 0.95dp, got $maxOffset", maxOffset <= 0.95f)
        assertTrue("Expected lucky-seeing lulls <= 0.40, got $minLucky", minLucky <= 0.40f)
        assertTrue("Expected active seeing peaks >= 0.95, got $maxLucky", maxLucky >= 0.95f)
        assertTrue(sawScaleDelta)
        assertTrue(sawShimmer)
    }

    @Test
    fun `agsl shader uses kolmogorov phase gradient with taylor frozen flow and micro softness`() {
        assertEquals(0.40f, TELESCOPE_SHADER_MIN_AMPLITUDE_DP, 0.001f)
        assertEquals(1.85f, TELESCOPE_SHADER_MAX_AMPLITUDE_DP, 0.001f)
        assertTrue(TELESCOPE_SHADER_MIN_WAVE_SCALE in 2.6f..3.0f)
        assertTrue(TELESCOPE_SHADER_MAX_WAVE_SCALE in 5.2f..5.6f)
        listOf(
            "uniform shader contents;", "uniform float2 uResolution;", "uniform float uTime;",
            "uniform float uAmplitudePx;", "uniform float uWaveScale;", "min(uResolution.x, uResolution.y)",
            "safeRes - 1.0", "float2 hash22(", "float gnoise(", "float kolmogorovPhase(",
            "0.315", "0.045", "px - p0", "py - p0", "0.28", "luckyEnv", "turbStrength", "0.55",
            "smoothstep(", "contents.eval(", "half4 main(float2 fragCoord)",
        ).forEach { token -> assertTrue("Missing AGSL token: $token", TELESCOPE_REFRACTION_AGSL.contains(token)) }
        listOf("sin(", "cos(", "float e1", "patchEnv", "float vnoise(", "float fbm(").forEach { banned ->
            assertFalse("Legacy token must be gone: $banned", TELESCOPE_REFRACTION_AGSL.contains(banned))
        }
        assertFalse(supportsTelescopeRefractionShader(sdkInt = 32))
        assertTrue(supportsTelescopeRefractionShader(sdkInt = 33))
        assertNull(buildTelescopeRefractionEffect(null, 1f, 3f, 1080f, 2400f, 2.75f, true, false))
    }

    @Test
    fun `shader uniforms scale with magnification and neutralize when disabled or reduced motion`() {
        val off = computeTelescopeRefractionUniforms(4.2f, 4.0f, 1080f, 2400f, 2.75f, false, false)
        assertEquals(0f, off.amplitudePx, 0f)
        val reduced = computeTelescopeRefractionUniforms(4.2f, 4.0f, 1080f, 2400f, 2.75f, true, true)
        assertEquals(0f, reduced.amplitudePx, 0f)

        val low = computeTelescopeRefractionUniforms(2.0f, 1.0f, 1080f, 2400f, 1.0f, true, false)
        val mid = computeTelescopeRefractionUniforms(2.0f, 2.5f, 1080f, 2400f, 1.0f, true, false)
        val high = computeTelescopeRefractionUniforms(2.0f, 5.0f, 1080f, 2400f, 1.0f, true, false)
        assertTrue("Expected noticeable 60x refraction > 24x", mid.amplitudePx > low.amplitudePx)
        assertTrue("Expected 120x refraction > 60x", high.amplitudePx > mid.amplitudePx)
        assertTrue(high.waveScale > mid.waveScale && mid.waveScale > low.waveScale)
        assertTrue("Expected broad 24x waveScale in 2.7..2.9", low.waveScale in 2.7f..2.9f)
        assertTrue("Expected broad 120x waveScale in 5.3..5.5", high.waveScale in 5.3f..5.5f)
        assertTrue("Expected restrained amplitude <= 1.90dp at 120x", high.amplitudePx <= 1.90f)
        assertTrue("Expected subtle amplitude >= 0.35dp at 24x", low.amplitudePx >= 0.35f)

        val bad = computeTelescopeRefractionUniforms(Float.NaN, Float.POSITIVE_INFINITY, Float.NaN, -5f, 0f, true, false)
        assertTrue(bad.timeSec.isFinite() && bad.amplitudePx.isFinite() && bad.waveScale.isFinite())
        assertTrue(bad.widthPx >= 1f && bad.heightPx >= 1f)
    }

    @Test
    fun `star optics have zero jitter at 1x to 2x subtle jitter at 5x and distinct bright vs faint tiers`() {
        assertEquals(StarScintillationSample.NEUTRAL, computeStarScintillation(3.4f, 0.7f, 2, 4f, false, false, true))
        assertEquals(StarScintillationSample.NEUTRAL, computeStarScintillation(3.4f, 0.7f, 2, 4f, true, true, true))
        assertTrue(STAR_TWINKLE_MIN_HZ in 1.5f..2.0f && STAR_TWINKLE_MAX_HZ in 3.8f..4.5f)

        // Sweep across 30s so drifting pockets pass over (0.5, 0.5) multiple times
        for (zoom in listOf(1f, 1.5f, 2f)) {
            var minBrightAlpha = 2f
            var maxBrightAlpha = 0f
            var sawBlue = false
            var sawAmber = false
            for (i in 0..1000) {
                val t = i * 0.03f
                val bright = computeStarScintillation(t, 0.9f, 4, zoom, true, false, isBright = true, starXNorm = 0.5f, starYNorm = 0.5f)
                val faint = computeStarScintillation(t, 0.9f, 4, zoom, true, false, isBright = false, starXNorm = 0.5f, starYNorm = 0.5f)
                assertEquals("Expected zero dxDp at ${zoom}x", 0f, bright.dxDp, 0f)
                assertEquals("Expected zero dyDp at ${zoom}x", 0f, bright.dyDp, 0f)
                assertEquals("Expected zero faint dxDp at ${zoom}x", 0f, faint.dxDp, 0f)
                assertEquals("Expected zero faint dyDp at ${zoom}x", 0f, faint.dyDp, 0f)
                assertEquals("Expected no color noise on faint star", 0f, faint.chromaticShift, 0f)
                assertEquals(1f, faint.haloBreath, 0f)
                if (t >= 1.3f) assertEquals(1f, bright.haloBreath, 0f)
                minBrightAlpha = minOf(minBrightAlpha, bright.alphaFactor)
                maxBrightAlpha = maxOf(maxBrightAlpha, bright.alphaFactor)
                if (bright.chromaticShift < -0.5f) sawBlue = true
                if (bright.chromaticShift > 0.5f) sawAmber = true
            }
            assertTrue("Expected bright twinkle span >= 0.45 at ${zoom}x, got ${maxBrightAlpha - minBrightAlpha}", maxBrightAlpha - minBrightAlpha >= 0.45f)
            assertTrue("Expected prismatic blue/amber swing at ${zoom}x", sawBlue && sawAmber)
        }

        var maxDance5x = 0f
        var brightMinA = 2f; var brightMaxA = 0f
        var faintMinA = 2f; var faintMaxA = 0f
        var maxHaloBreath5x = 1f
        var sawBlue5x = false; var sawAmber5x = false
        for (i in 0..1000) {
            val t = i * 0.03f
            val bright = computeStarScintillation(t, 0.9f, 4, 5f, true, false, isBright = true, starXNorm = 0.5f, starYNorm = 0.5f)
            val faint = computeStarScintillation(t, 0.9f, 4, 5f, true, false, isBright = false, starXNorm = 0.5f, starYNorm = 0.5f)
            assertTrue("5x dxDp out of bounds: ${bright.dxDp}", abs(bright.dxDp) <= STAR_JITTER_CLAMP_DP)
            assertTrue("5x dyDp out of bounds: ${bright.dyDp}", abs(bright.dyDp) <= STAR_JITTER_CLAMP_DP)
            if (t >= 1.3f) {
                assertTrue(bright.alphaFactor in 0.50f..1.50f)
                assertTrue(faint.alphaFactor in 0.82f..1.18f)
            } else {
                assertTrue(bright.alphaFactor in 0.42f..1.65f)
                assertTrue(faint.alphaFactor in 0.78f..1.22f)
            }
            assertEquals(0f, faint.chromaticShift, 0f)
            assertEquals(1f, faint.haloBreath, 0f)
            maxDance5x = maxOf(maxDance5x, abs(bright.dxDp), abs(bright.dyDp))
            brightMinA = minOf(brightMinA, bright.alphaFactor); brightMaxA = maxOf(brightMaxA, bright.alphaFactor)
            faintMinA = minOf(faintMinA, faint.alphaFactor); faintMaxA = maxOf(faintMaxA, faint.alphaFactor)
            maxHaloBreath5x = maxOf(maxHaloBreath5x, bright.haloBreath)
            if (bright.chromaticShift < -0.5f) sawBlue5x = true
            if (bright.chromaticShift > 0.5f) sawAmber5x = true
        }
        assertTrue("Expected subtle non-zero 5x jitter in (0.05, 0.30]dp, got $maxDance5x", maxDance5x > 0.05f && maxDance5x <= 0.30f)
        assertTrue("Expected bright twinkle span > faint span", (brightMaxA - brightMinA) > (faintMaxA - faintMinA))
        assertTrue("Expected seeing-halo breathing at 5x", maxHaloBreath5x > 1.05f)
        assertTrue(sawBlue5x && sawAmber5x)
        assertEquals(1.0f, computeStarOpeningBurst(0f), 0f)
        assertEquals(STAR_OPENING_BURST_PEAK, computeStarOpeningBurst(0.12f), 0.001f)
        assertTrue(computeStarOpeningBurst(0.25f) > 1.45f)
        assertTrue(computeStarOpeningBurst(0.25f) > computeStarOpeningBurst(3.0f))
        assertEquals(1.0f, computeStarOpeningBurst(1.25f), 0f)
        assertEquals(1.0f, computeStarOpeningBurst(3.0f), 0f)
        assertEquals(1.0f, computeStarOpeningBurst(Float.NaN), 0f)
        assertTrue(shouldShowTelescopeStabilizerHint(hintAlreadySeen = false, atmosphereStabilized = false, reducedMotion = false))
        assertFalse(shouldShowTelescopeStabilizerHint(hintAlreadySeen = true, atmosphereStabilized = false, reducedMotion = false))
        assertFalse(shouldShowTelescopeStabilizerHint(hintAlreadySeen = false, atmosphereStabilized = true, reducedMotion = false))
        assertFalse(shouldShowTelescopeStabilizerHint(hintAlreadySeen = false, atmosphereStabilized = false, reducedMotion = true))
        assertEquals("Живая атмосфера · нажмите для стабилизации", telescopeStabilizerHintText(AppLanguage.RU))
        assertEquals("Live Atmosphere · tap to stabilize", telescopeStabilizerHintText(AppLanguage.EN))
    }

    @Test
    fun `deep zoom cadence triggers above 2x with hysteresis and mutually exclusive comet rim`() {
        assertEquals(OnboardingAccentMode.NONE, evaluateTelescopeStabilizerAccent(0, false))
        assertEquals(OnboardingAccentMode.NONE, evaluateTelescopeStabilizerAccent(-2, false))
        listOf(1, 2, 3, 6, 9, 12).forEach { n ->
            assertEquals("Untapped deep zoom $n -> FULL_HINT", OnboardingAccentMode.FULL_HINT, evaluateTelescopeStabilizerAccent(n, false))
        }
        listOf(4, 5, 7, 8, 10, 11).forEach { n ->
            assertEquals("Untapped deep zoom $n -> NONE", OnboardingAccentMode.NONE, evaluateTelescopeStabilizerAccent(n, false))
        }
        listOf(1, 2, 4, 5, 7, 8, 10, 11).forEach { n ->
            assertEquals("Tapped deep zoom $n -> NONE", OnboardingAccentMode.NONE, evaluateTelescopeStabilizerAccent(n, true))
        }
        listOf(3, 6, 9, 12, 15).forEach { n ->
            assertEquals("Tapped deep zoom $n -> QUIET_GLOW_ONLY", OnboardingAccentMode.QUIET_GLOW_ONLY, evaluateTelescopeStabilizerAccent(n, true))
        }
        for (n in 1..100) assertTrue(evaluateTelescopeStabilizerAccent(n, true) != OnboardingAccentMode.FULL_HINT)
        assertEquals(false to true, evaluateDeepZoomCrossing(1.0f, true))
        assertEquals(false to true, evaluateDeepZoomCrossing(2.0f, true))
        assertEquals(true to false, evaluateDeepZoomCrossing(2.05f, true))
        assertEquals(false to false, evaluateDeepZoomCrossing(2.8f, false))
        assertEquals(false to false, evaluateDeepZoomCrossing(1.6f, false))
        assertEquals(false to true, evaluateDeepZoomCrossing(1.55f, false))
        assertEquals(true to false, evaluateDeepZoomCrossing(2.2f, true))
        val fullRim = resolveTelescopeCometRimTarget(OnboardingAccentMode.FULL_HINT, toastVisible = false)
        assertTrue(fullRim.onHintPill && fullRim.onButton)
        val quietRim = resolveTelescopeCometRimTarget(OnboardingAccentMode.QUIET_GLOW_ONLY, toastVisible = false)
        assertTrue(!quietRim.onHintPill && quietRim.onButton)
        val noneRim = resolveTelescopeCometRimTarget(OnboardingAccentMode.NONE, toastVisible = false)
        assertTrue(!noneRim.onHintPill && !noneRim.onButton)
        val toastRim = resolveTelescopeCometRimTarget(OnboardingAccentMode.FULL_HINT, toastVisible = true)
        assertTrue(!toastRim.onHintPill && !toastRim.onButton)
        assertEquals(5, TELESCOPE_BUTTON_COMET_LAPS)
        assertEquals(1650L, TELESCOPE_BUTTON_COMET_LAP_MS)
        assertEquals(8400L, TELESCOPE_STABILIZER_HINT_AUTO_HIDE_MS)
        assertEquals(8400L, TELESCOPE_STABILIZER_QUIET_GLOW_MS)
        assertTrue(TELESCOPE_STABILIZER_HINT_AUTO_HIDE_MS >= TELESCOPE_BUTTON_COMET_LAP_MS * TELESCOPE_BUTTON_COMET_LAPS)
        assertTrue(TELESCOPE_STABILIZER_QUIET_GLOW_MS >= TELESCOPE_BUTTON_COMET_LAP_MS * TELESCOPE_BUTTON_COMET_LAPS)
        assertTrue(TELESCOPE_BUTTON_COMET_LAP_MS != TELESCOPE_PILL_COMET_LAP_MS)
        assertEquals(2600L, TELESCOPE_PILL_COMET_LAP_MS)
        assertEquals(0.5f, TELESCOPE_PILL_COMET_PHASE_OFFSET, 0.001f)
        assertEquals(OnboardingAccentMode.FULL_HINT, evaluateOnboardingAccent(1, false))
        assertEquals(OnboardingAccentMode.QUIET_GLOW_ONLY, evaluateOnboardingAccent(20, true))
        val quietFx = computeCapsuleFx(1_200f, showHint = false)
        assertEquals(0f, quietFx.hintAlpha, 0f)
        assertTrue(quietFx.iconSparkles[0] > 0.9f && quietFx.sweepAlpha > 0.3f)
    }

    @Test
    fun `first 2 seconds graze visible bright stars with strong scintillation and chroma`() {
        // Real upper/lower sky bright-star positions from TELESCOPE_STARS (Random(4409))
        val skyBrightStars = listOf(
            Triple(28, 0.711f, 0.193f),
            Triple(42, 0.731f, 0.195f),
            Triple(91, 0.360f, 0.883f),
            Triple(98, 0.971f, 0.163f),
        )
        var grazedStars = 0
        var sawStrongChroma = false
        for ((idx, nx, ny) in skyBrightStars) {
            var peakAct = 0f
            for (step in 0..40) {
                val t = step * 0.05f
                peakAct = maxOf(peakAct, computeAtmosphericPocketActivity(t, nx, ny))
                val s = computeStarScintillation(t, idx * 0.41f, idx, 1f, true, false, isBright = true, starXNorm = nx, starYNorm = ny)
                if (abs(s.chromaticShift) > 0.6f) sawStrongChroma = true
            }
            if (peakAct >= 0.85f) grazedStars++
        }
        assertTrue("Expected >= 2 bright stars grazed in t=0..2s, got $grazedStars", grazedStars >= 2)
        assertTrue("Expected strong bright-star chroma within t=0..2s", sawStrongChroma)
    }

    @Test
    fun `telescope controls share unified 55 percent dark graphite glass backing and hairline border`() {
        assertEquals(Color(0x8C0E1220), TELESCOPE_GLASS_BG)
        assertEquals(Color(0x28C4CFE2), TELESCOPE_HAIRLINE_BORDER)
        assertEquals(TELESCOPE_GLASS_BG, ATMOS_STABILIZER_LIVE_BG)
        assertEquals(TELESCOPE_HAIRLINE_BORDER, ATMOS_STABILIZER_BORDER_LIVE)
        assertEquals(TELESCOPE_HAIRLINE_BORDER, HINT_PILL_LIGHT_HAIRLINE)
        assertTrue("Silver text must stay muted (<= 0.85f)", TELESCOPE_SILVER_TEXT.alpha in 0.72f..0.85f)
        assertTrue("Silver icon must stay muted (<= 0.85f)", TELESCOPE_SILVER_ICON.alpha in 0.72f..0.85f)
        assertTrue("Silver subtle must stay calmer than text", TELESCOPE_SILVER_SUBTLE.alpha < TELESCOPE_SILVER_TEXT.alpha)
        assertEquals(34f, TELESCOPE_STATUS_SLOT_HEIGHT.value, 0f)
        assertTrue("Stabilizer icon must have breathing room inside 36dp circle", TELESCOPE_STABILIZER_ICON_SIZE.value <= 16.5f)
        assertTrue("Stabilizer outer arc must sit inward from rim", TELESCOPE_STABILIZER_ARC_RADIUS_RATIO in 0.35f..0.40f)
        assertTrue("Unified glass alpha must be ~55%: ${TELESCOPE_GLASS_BG.alpha}", TELESCOPE_GLASS_BG.alpha in 0.52f..0.58f)
        assertTrue("Live bg must stay dark charcoal-navy", ATMOS_STABILIZER_LIVE_BG.red < 0.12f && ATMOS_STABILIZER_LIVE_BG.green < 0.12f && ATMOS_STABILIZER_LIVE_BG.blue < 0.18f)
        assertTrue("Stabilized bg must stay dark translucent with warm gold tint", ATMOS_STABILIZER_STABILIZED_BG.alpha in 0.55f..0.72f && ATMOS_STABILIZER_STABILIZED_BG.red > ATMOS_STABILIZER_STABILIZED_BG.blue)
        assertTrue("Active bg must stay dark translucent with warm gold tint", TELESCOPE_ACTIVE_BG.alpha in 0.55f..0.72f && TELESCOPE_ACTIVE_BG.red > TELESCOPE_ACTIVE_BG.blue)
        assertTrue("Stabilized border must be calm harmonized gold (<= 0.72f)", ATMOS_STABILIZER_BORDER_STABILIZED.alpha in 0.45f..0.72f)
        assertTrue("Stabilized icon must be bright gold", ATMOS_ICON_STABILIZED.red > ATMOS_ICON_STABILIZED.blue && ATMOS_ICON_STABILIZED.alpha >= 0.99f)
        assertEquals(36f, TIDAL_LOCK_CONTROL_DIAMETER.value, 0f)
        assertEquals(19f, TIDAL_LOCK_GLYPH_SIZE.value, 0f)
        assertEquals(1f, TIDAL_LOCK_BORDER_WIDTH.value, 0f)
    }

    @Test
    fun `drifting spatial pockets desynchronize stars and drive bright chroma only inside dense pockets`() {
        val corners = listOf(0.08f to 0.12f, 0.92f to 0.12f, 0.08f to 0.88f, 0.92f to 0.88f)
        var maxSpatialSpread = 0f
        var sawCalmWindow = false
        var maxChromaCalm = 0f
        var maxChromaDense = 0f
        var peakTimesDifferent = false
        val peakTimes = mutableListOf<Float>()

        for ((nx, ny) in corners) {
            var bestT = 0f
            var bestAct = -1f
            for (step in 0..800) {
                val t = step * 0.025f
                val act = computeAtmosphericPocketActivity(t, nx, ny)
                assertTrue("pocket activity out of bounds: $act", act in 0.10f..1.0f)
                if (act > bestAct) { bestAct = act; bestT = t }
                val s = computeStarScintillation(t, 0.9f, 4, 2f, true, false, isBright = true, starXNorm = nx, starYNorm = ny)
                if (act <= 0.22f) {
                    sawCalmWindow = true
                    maxChromaCalm = maxOf(maxChromaCalm, abs(s.chromaticShift))
                } else if (act >= 0.85f) {
                    maxChromaDense = maxOf(maxChromaDense, abs(s.chromaticShift))
                }
            }
            peakTimes.add(bestT)
        }
        for (step in 0..400) {
            val t = step * 0.05f
            val acts = corners.map { (nx, ny) -> computeAtmosphericPocketActivity(t, nx, ny) }
            maxSpatialSpread = maxOf(maxSpatialSpread, acts.max() - acts.min())
        }
        if (peakTimes.max() - peakTimes.min() > 0.5f) peakTimesDifferent = true

        assertTrue("Expected calm windows between pockets", sawCalmWindow)
        assertTrue("Expected clear spatial pocket contrast across sky, got $maxSpatialSpread", maxSpatialSpread >= 0.5f)
        assertTrue("Expected corners to peak at different times, got $peakTimes", peakTimesDifferent)
        assertTrue("Expected dense-pocket chroma ($maxChromaDense) > calm-window chroma ($maxChromaCalm)", maxChromaDense > 0.5f && maxChromaDense > maxChromaCalm * 4f)
        assertTrue("Expected near-zero chroma in calm windows, got $maxChromaCalm", maxChromaCalm < 0.05f)
    }

    @Test
    fun `amplitude grows monotonically with higher optical zoom`() {
        val sampleTime = 2.7f
        var prevMag = -1f
        var prevScaleDev = -1f
        var prevShimmer = -1f

        for (zStep in 10..50 step 5) {
            val zoom = zStep / 10f
            val s = computeTelescopeSeeing(sampleTime, zoom, liveAtmosphereEnabled = true, reducedMotion = false)
            val mag = hypot(s.dxDp.toDouble(), s.dyDp.toDouble()).toFloat()
            val scaleDev = abs(s.scaleFactor - 1f)
            assertTrue("Expected displacement magnitude to grow at zoom=$zoom: $mag < $prevMag", mag >= prevMag)
            assertTrue("Expected scale deviation to grow at zoom=$zoom: $scaleDev < $prevScaleDev", scaleDev >= prevScaleDev)
            assertTrue("Expected shimmer alpha to grow at zoom=$zoom: ${s.shimmerAlpha} < $prevShimmer", s.shimmerAlpha >= prevShimmer)
            prevMag = mag
            prevScaleDev = scaleDev
            prevShimmer = s.shimmerAlpha
        }
    }

    @Test
    fun `seeing trajectory is finite and smooth across 60Hz frames`() {
        val dt = 1f / 60f
        var prev = computeTelescopeSeeing(0f, 4.2f, liveAtmosphereEnabled = true, reducedMotion = false)
        for (i in 1..2400) {
            val t = i * dt
            val curr = computeTelescopeSeeing(t, 4.2f, liveAtmosphereEnabled = true, reducedMotion = false)
            assertTrue(curr.dxDp.isFinite() && curr.dyDp.isFinite() && curr.scaleFactor.isFinite() && curr.shimmerAlpha.isFinite())
            assertTrue("dx jump too large at t=$t", abs(curr.dxDp - prev.dxDp) < 0.95f)
            assertTrue("dy jump too large at t=$t", abs(curr.dyDp - prev.dyDp) < 0.95f)
            assertTrue("scale jump too large at t=$t", abs(curr.scaleFactor - prev.scaleFactor) < 0.0025f)
            assertTrue("shimmer jump too large at t=$t", abs(curr.shimmerAlpha - prev.shimmerAlpha) < 0.02f)
            prev = curr
        }
    }

    @Test
    fun `non-finite inputs degrade safely and mode labels match RU and EN specs`() {
        val bad = computeTelescopeSeeing(Float.NaN, Float.POSITIVE_INFINITY, liveAtmosphereEnabled = true, reducedMotion = false)
        assertTrue(bad.dxDp.isFinite() && bad.dyDp.isFinite() && bad.scaleFactor.isFinite() && bad.shimmerAlpha.isFinite())
        assertTrue(abs(bad.dxDp) <= TELESCOPE_SEEING_MAX_OFFSET_DP)
        assertTrue(bad.scaleFactor in TELESCOPE_SEEING_MIN_SCALE..TELESCOPE_SEEING_MAX_SCALE)

        assertEquals("Стабилизация оптики", telescopeAtmosphereModeLabel(true, AppLanguage.RU))
        assertEquals("Живая атмосфера", telescopeAtmosphereModeLabel(false, AppLanguage.RU))
        assertEquals("Optical Stabilization", telescopeAtmosphereModeLabel(true, AppLanguage.EN))
        assertEquals("Live Atmosphere", telescopeAtmosphereModeLabel(false, AppLanguage.EN))
    }
}
