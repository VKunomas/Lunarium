package app.lunarium.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import app.lunarium.ui.i18n.AppLanguage
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

internal const val TELESCOPE_SEEING_FREQ_PRIMARY_HZ = 7.3f
internal const val TELESCOPE_SEEING_FREQ_SECONDARY_HZ = 11.7f
internal const val TELESCOPE_SEEING_FREQ_TERTIARY_HZ = 16.4f
internal const val TELESCOPE_SEEING_FREQ_DRIFT_HZ = 1.8f
internal const val TELESCOPE_SEEING_MIN_HIGH_ZOOM_DP = 0.25f
internal const val TELESCOPE_SEEING_MAX_OFFSET_DP = 0.95f
internal const val TELESCOPE_SEEING_MIN_SCALE = 0.996f
internal const val TELESCOPE_SEEING_MAX_SCALE = 1.004f
internal const val TELESCOPE_SHADER_START_ZOOM = 1.5f
internal const val TELESCOPE_SHADER_LOW_ZOOM_AMPLITUDE_DP = 0.0f
internal const val TELESCOPE_SHADER_HIGH_ZOOM_AMPLITUDE_DP = 1.36f
internal const val TELESCOPE_SHADER_AMPLITUDE_EXPONENT = 0.58f
internal const val TELESCOPE_SHADER_LOW_ZOOM_WAVE_SCALE = 5.8f
internal const val TELESCOPE_SHADER_HIGH_ZOOM_WAVE_SCALE = 3.4f
internal const val TELESCOPE_SHADER_MAX_BLUR_DP = 0.95f
internal const val TELESCOPE_SHADER_BLUR_START_ZOOM = 1.5f
internal const val TELESCOPE_SHADER_BLUR_FULL_ZOOM = 4.6f
internal const val TELESCOPE_ATMOSPHERE_TOAST_MS = 1400L
private const val TAU = 6.2831853f

/**
 * Native AGSL strictly-upward rising Kolmogorov lunar seeing shader (Moon layer, API 33+).
 * Analytical gradient noise across 4 unit-norm incommensurate lattices (du_x/dt=0, du_y/dt<0),
 * 6-13 Hz micro-boiling with convective plume envelope (zero sin/cos, zero dispersion), and
 * compact isotropic 5-tap linear-light PSF with bilateral terminator and alpha-edge gating.
 */
internal const val TELESCOPE_REFRACTION_AGSL = """
uniform shader contents;
uniform float2 uResolution;
uniform float uTime;
uniform float uAmplitudePx;
uniform float uWaveScale;
uniform float uZoomNorm;
uniform float uBlurPx;
float2 hash22(float2 p) {
    float3 p3 = fract(float3(p.xyx) * float3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    float2 g = fract((p3.xx + p3.yz) * p3.zy) * 2.0 - 1.0;
    return g / max(length(g), 0.001);
}
float3 gnoiseGrad(float2 p) {
    float2 i = floor(p), f = fract(p);
    float2 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    float2 du = 30.0 * f * f * (f * (f - 2.0) + 1.0);
    float2 ga = hash22(i), gb = hash22(i + float2(1.0, 0.0));
    float2 gc = hash22(i + float2(0.0, 1.0)), gd = hash22(i + float2(1.0, 1.0));
    float va = dot(ga, f), vb = dot(gb, f - float2(1.0, 0.0));
    float vc = dot(gc, f - float2(0.0, 1.0)), vd = dot(gd, f - float2(1.0, 1.0));
    float k1 = vb - va, k2 = vc - va, k3 = va - vb - vc + vd;
    float val = va + k1 * u.x + k2 * u.y + k3 * u.x * u.y;
    float2 grad = ga + (gb - ga) * u.x + (gc - ga) * u.y + (ga - gb - gc + gd) * u.x * u.y
        + du * float2(k1 + k3 * u.y, k2 + k3 * u.x);
    return float3(val, grad);
}
float plumeScalar(float2 uv, float2 sc, float rise, float2 cs, float2 seed) {
    float2 w = float2(uv.x * sc.x, uv.y * sc.y + rise);
    return gnoiseGrad(float2(cs.x * w.x - cs.y * w.y, cs.y * w.x + cs.x * w.y) + seed).x;
}
float2 plumeGrad(float2 uv, float scale, float rise, float2 cs, float2 seed) {
    float2 w = float2(uv.x * (scale * 1.12), uv.y * (scale * 0.90) + rise);
    float2 g = gnoiseGrad(float2(cs.x * w.x - cs.y * w.y, cs.y * w.x + cs.x * w.y) + seed).yz;
    return float2(cs.x * g.x + cs.y * g.y, -cs.y * g.x + cs.x * g.y);
}
half4 main(float2 fragCoord) {
    if (uAmplitudePx <= 0.001) { return contents.eval(fragCoord); }
    float2 safeRes = max(uResolution, float2(1.0));
    float minRes = max(min(uResolution.x, uResolution.y), 1.0);
    float2 isoUv = (fragCoord - 0.5 * safeRes) / minRes;
    float t = max(uTime, 0.0);
    t -= 4096.0 * floor(t * 0.000244140625);
    float zNorm = clamp(uZoomNorm, 0.0, 1.0);
    float fineGain = 0.88 + 0.24 * zNorm;
    float s1 = max(uWaveScale * 1.65, 3.0);
    float env1 = plumeScalar(isoUv, float2(2.05, 1.55), t * 0.96, float2(0.882353, 0.470588), float2(5.7, 13.1));
    float env2 = plumeScalar(isoUv, float2(3.35, 2.50), t * 1.54, float2(0.923077, -0.384615), float2(23.4, 7.9));
    float plumeEnv = 0.26 + 0.74 * smoothstep(-0.22, 0.24, 0.62 * env1 + 0.38 * env2);
    float2 rawGrad = plumeGrad(isoUv, s1, t * 5.4, float2(0.970143, 0.242536), float2(3.1, 7.3)) * 0.34
        + plumeGrad(isoUv, s1 * 2.25, t * 11.2, float2(0.600000, -0.800000), float2(17.9, 29.3)) * 0.46
        + plumeGrad(isoUv, s1 * 4.85, t * 18.2, float2(0.514496, 0.857493), float2(41.7, 11.3)) * (0.30 * fineGain)
        + plumeGrad(isoUv, s1 * 5.53, t * 21.4, float2(0.980581, -0.196116), float2(59.1, 37.7)) * (0.26 * fineGain);
    float2 rawDisp = rawGrad * (1.32 * plumeEnv);
    float2 normDisp = rawDisp / sqrt(1.0 + dot(rawDisp, rawDisp));
    float2 maxCoord = safeRes - 1.0;
    float2 sampleCoord = clamp(fragCoord + normDisp * uAmplitudePx, float2(0.0), maxCoord);
    half4 baseCol = contents.eval(sampleCoord);
    float focusStrength = smoothstep(0.36, 0.92, plumeEnv);
    float blurRad = uBlurPx * focusStrength;
    if (blurRad <= 0.08 || float(baseCol.a) <= 0.96) { return baseCol; }
    float3 b0 = float3(baseCol.rgb);
    float y0 = dot(b0, float3(0.2126, 0.7152, 0.0722));
    if (y0 <= 0.13) { return baseCol; }
    float d = blurRad * 0.70710678;
    half4 c1 = contents.eval(clamp(sampleCoord + float2(d, d), float2(0.0), maxCoord));
    half4 c2 = contents.eval(clamp(sampleCoord + float2(-d, d), float2(0.0), maxCoord));
    half4 c3 = contents.eval(clamp(sampleCoord + float2(d, -d), float2(0.0), maxCoord));
    half4 c4 = contents.eval(clamp(sampleCoord + float2(-d, -d), float2(0.0), maxCoord));
    float minA = min(min(float(c1.a), float(c2.a)), min(float(c3.a), float(c4.a)));
    if (minA <= 0.96) { return baseCol; }
    float3 b1 = float3(c1.rgb), b2 = float3(c2.rgb), b3 = float3(c3.rgb), b4 = float3(c4.rgb);
    float y1 = dot(b1, float3(0.2126, 0.7152, 0.0722)), y2 = dot(b2, float3(0.2126, 0.7152, 0.0722));
    float y3 = dot(b3, float3(0.2126, 0.7152, 0.0722)), y4 = dot(b4, float3(0.2126, 0.7152, 0.0722));
    float minY = min(y0, min(min(y1, y2), min(y3, y4)));
    float maxY = max(y0, max(max(y1, y2), max(y3, y4)));
    float psfGate = smoothstep(0.96, 0.999, min(float(baseCol.a), minA))
        * smoothstep(0.13, 0.24, minY) * (1.0 - smoothstep(0.24, 0.42, maxY - minY));
    float3 linPsf = (b0 * b0) * 0.28 + (b1 * b1 + b2 * b2 + b3 * b3 + b4 * b4) * 0.18;
    float3 srgbPsf = sqrt(max(linPsf, float3(0.0)));
    return half4(half3(mix(b0, srgbPsf, 0.62 * focusStrength * psfGate)), baseCol.a);
}
"""

private val ATMOS_SHIMMER_TINT = Color(0xFFDCE7FF)
private val ATMOS_RIPPLE_TINT = Color(0xFFF2F6FF)
private val ATMOS_RIPPLE_MID = Color(0xFFD4E1FF)

internal data class TelescopeSeeingSample(
    val dxDp: Float, val dyDp: Float, val scaleFactor: Float, val shimmerAlpha: Float,
) {
    companion object { val NEUTRAL = TelescopeSeeingSample(0f, 0f, 1f, 0f) }
}

internal data class TelescopeRefractionUniforms(
    val timeSec: Float, val amplitudePx: Float, val waveScale: Float,
    val widthPx: Float, val heightPx: Float, val zoomNorm: Float = 0f, val blurPx: Float = 0f,
) {
    companion object {
        val NEUTRAL = TelescopeRefractionUniforms(0f, 0f, TELESCOPE_SHADER_LOW_ZOOM_WAVE_SCALE, 1f, 1f, 0f, 0f)
    }
}

internal fun supportsTelescopeRefractionShader(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt >= Build.VERSION_CODES.TIRAMISU

internal fun computeTelescopeRefractionUniforms(
    timeSec: Float, zoom: Float, widthPx: Float, heightPx: Float, density: Float,
    liveAtmosphereEnabled: Boolean, reducedMotion: Boolean,
): TelescopeRefractionUniforms {
    if (!liveAtmosphereEnabled || reducedMotion) return TelescopeRefractionUniforms.NEUTRAL
    val safeTime = if (timeSec.isFinite()) timeSec else 0f
    val safeZoom = if (zoom.isFinite()) zoom.coerceIn(1f, 5f) else 1f
    val safeDensity = if (density.isFinite() && density > 0f) density else 1f
    val safeW = if (widthPx.isFinite() && widthPx > 1f) widthPx else 1f
    val safeH = if (heightPx.isFinite() && heightPx > 1f) heightPx else 1f
    if (safeZoom <= TELESCOPE_SHADER_START_ZOOM) {
        return TelescopeRefractionUniforms(safeTime, 0f, TELESCOPE_SHADER_LOW_ZOOM_WAVE_SCALE, safeW, safeH, 0f, 0f)
    }
    val z = ((safeZoom - TELESCOPE_SHADER_START_ZOOM) / (5f - TELESCOPE_SHADER_START_ZOOM)).coerceIn(0f, 1f)
    val ampRamp = z.toDouble().pow(TELESCOPE_SHADER_AMPLITUDE_EXPONENT.toDouble()).toFloat()
    val ampDp = TELESCOPE_SHADER_LOW_ZOOM_AMPLITUDE_DP + (TELESCOPE_SHADER_HIGH_ZOOM_AMPLITUDE_DP - TELESCOPE_SHADER_LOW_ZOOM_AMPLITUDE_DP) * ampRamp
    val waveScale = TELESCOPE_SHADER_LOW_ZOOM_WAVE_SCALE + (TELESCOPE_SHADER_HIGH_ZOOM_WAVE_SCALE - TELESCOPE_SHADER_LOW_ZOOM_WAVE_SCALE) * z
    val blurDp = TELESCOPE_SHADER_MAX_BLUR_DP * smoothStep(TELESCOPE_SHADER_BLUR_START_ZOOM, TELESCOPE_SHADER_BLUR_FULL_ZOOM, safeZoom)
    return TelescopeRefractionUniforms(safeTime, ampDp * safeDensity, waveScale, safeW, safeH, z, blurDp * safeDensity)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object TelescopeRefractionApi33 {
    fun createShader(): RuntimeShader = RuntimeShader(TELESCOPE_REFRACTION_AGSL)
    fun buildEffect(handle: Any, u: TelescopeRefractionUniforms): RenderEffect? {
        val shader = handle as? RuntimeShader ?: return null
        shader.setFloatUniform("uResolution", u.widthPx, u.heightPx)
        shader.setFloatUniform("uTime", u.timeSec)
        shader.setFloatUniform("uAmplitudePx", u.amplitudePx)
        shader.setFloatUniform("uWaveScale", u.waveScale)
        shader.setFloatUniform("uZoomNorm", u.zoomNorm)
        shader.setFloatUniform("uBlurPx", u.blurPx)
        return android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "contents").asComposeRenderEffect()
    }
}

@Composable
internal fun rememberTelescopeShaderHandle(): Any? = remember {
    if (supportsTelescopeRefractionShader()) {
        runCatching { TelescopeRefractionApi33.createShader() }
            .onFailure { Log.w("TelescopeAtmosphereFx", "Failed to create refraction RuntimeShader", it) }
            .getOrNull()
    } else null
}

internal fun buildTelescopeRefractionEffect(
    shaderHandle: Any?, timeSec: Float, zoom: Float, widthPx: Float, heightPx: Float,
    density: Float, liveAtmosphereEnabled: Boolean, reducedMotion: Boolean,
): RenderEffect? {
    if (!supportsTelescopeRefractionShader() || shaderHandle == null || !liveAtmosphereEnabled || reducedMotion) return null
    val u = computeTelescopeRefractionUniforms(timeSec, zoom, widthPx, heightPx, density, true, false)
    if (u.amplitudePx <= 0.001f || u.widthPx <= 1f || u.heightPx <= 1f) return null
    return TelescopeRefractionApi33.buildEffect(shaderHandle, u)
}

internal const val STAR_BRIGHT_RADIUS_THRESHOLD_DP = 0.95f
internal const val STAR_JITTER_START_ZOOM = 2.0f
internal const val STAR_MAX_JITTER_AT_5X_DP = 0.28f
internal const val STAR_JITTER_CLAMP_DP = 0.32f
internal const val STAR_TWINKLE_MIN_HZ = 1.6f
internal const val STAR_TWINKLE_MAX_HZ = 4.2f
internal const val STAR_OPENING_BURST_PEAK = 1.55f
internal const val STAR_OPENING_BURST_RAMP_SEC = 0.12f
internal const val STAR_OPENING_BURST_END_SEC = 1.25f

/** Smooth first-second opening twinkle burst (1.0 -> 1.55 in 0.12s, back to exact 1.0 by 1.25s). */
internal fun computeStarOpeningBurst(timeSec: Float): Float {
    val t = if (timeSec.isFinite()) timeSec else return 1f
    if (t <= 0f || t >= STAR_OPENING_BURST_END_SEC) return 1f
    val env = if (t < STAR_OPENING_BURST_RAMP_SEC) {
        smoothStep(0f, STAR_OPENING_BURST_RAMP_SEC, t)
    } else {
        1f - smoothStep(STAR_OPENING_BURST_RAMP_SEC, STAR_OPENING_BURST_END_SEC, t)
    }
    return 1f + (STAR_OPENING_BURST_PEAK - 1f) * env
}

internal data class StarScintillationSample(
    val dxDp: Float, val dyDp: Float, val alphaFactor: Float, val chromaticShift: Float, val haloBreath: Float = 1f,
) {
    companion object { val NEUTRAL = StarScintillationSample(0f, 0f, 1f, 0f, 1f) }
}

private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** Smooth lucky-seeing envelope (0.30..1.0): brief ~0.4-0.7s razor-sharp lulls every few seconds. */
internal fun computeLuckySeeingEnvelope(timeSec: Float): Float {
    val t = if (timeSec.isFinite()) timeSec else 0f
    val lullWave = (0.5f - 0.5f * sin(t * 0.22f * TAU + 0.3f)) * (0.86f + 0.14f * sin(t * 0.13f * TAU + 1.4f))
    return (1f - 0.70f * smoothStep(0.68f, 0.92f, lullWave)).coerceIn(0.30f, 1f)
}

/**
 * Pure deterministic atmospheric seeing fallback for API < 33 (fine 0.25..0.95dp boiling + lucky-seeing lulls).
 */
internal fun computeTelescopeSeeing(
    timeSec: Float, zoom: Float, liveAtmosphereEnabled: Boolean, reducedMotion: Boolean,
): TelescopeSeeingSample {
    if (!liveAtmosphereEnabled || reducedMotion) return TelescopeSeeingSample.NEUTRAL
    val t = if (timeSec.isFinite()) timeSec else 0f
    val safeZoom = if (zoom.isFinite()) zoom.coerceIn(1f, 5f) else 1f
    val zoomAmp = 0.26f + 0.74f * ((safeZoom - 1f) / 4f).coerceIn(0f, 1f)
    val lucky = computeLuckySeeingEnvelope(t)

    val rawX = 0.46f * sin(t * TELESCOPE_SEEING_FREQ_PRIMARY_HZ * TAU + 0.2f) +
        0.34f * sin(t * TELESCOPE_SEEING_FREQ_SECONDARY_HZ * TAU + 1.4f) +
        0.20f * cos(t * TELESCOPE_SEEING_FREQ_TERTIARY_HZ * TAU + 0.7f)
    val rawY = 0.44f * cos(t * TELESCOPE_SEEING_FREQ_PRIMARY_HZ * TAU * 0.96f + 0.9f) +
        0.34f * sin(t * TELESCOPE_SEEING_FREQ_SECONDARY_HZ * TAU * 1.03f + 2.3f) +
        0.22f * sin(t * TELESCOPE_SEEING_FREQ_TERTIARY_HZ * TAU * 0.98f + 0.4f)
    val rawScale = 0.62f * sin(t * TELESCOPE_SEEING_FREQ_DRIFT_HZ * TAU + 0.5f) +
        0.38f * cos(t * (TELESCOPE_SEEING_FREQ_DRIFT_HZ * 1.63f) * TAU + 1.8f)

    val dxDp = (rawX * 0.95f * zoomAmp * lucky).coerceIn(-TELESCOPE_SEEING_MAX_OFFSET_DP, TELESCOPE_SEEING_MAX_OFFSET_DP)
    val dyDp = (rawY * 0.92f * zoomAmp * lucky).coerceIn(-TELESCOPE_SEEING_MAX_OFFSET_DP, TELESCOPE_SEEING_MAX_OFFSET_DP)
    val scaleFactor = (1f + rawScale * 0.0038f * zoomAmp * lucky).coerceIn(TELESCOPE_SEEING_MIN_SCALE, TELESCOPE_SEEING_MAX_SCALE)

    val waveA = 0.5f + 0.5f * sin(t * TELESCOPE_SEEING_FREQ_PRIMARY_HZ * TAU + 0.3f)
    val waveB = 0.5f + 0.5f * sin(t * TELESCOPE_SEEING_FREQ_SECONDARY_HZ * TAU + 2.1f)
    val shimmerAlpha = ((0.014f + 0.036f * (0.60f * waveA + 0.40f * waveB)) * zoomAmp * lucky).coerceIn(0f, 0.056f)

    return TelescopeSeeingSample(dxDp = dxDp, dyDp = dyDp, scaleFactor = scaleFactor, shimmerAlpha = shimmerAlpha)
}

/** Local atmospheric turbulence pocket activity (0.10..1.0) over normalized sky coords (nx, ny). */
internal fun computeAtmosphericPocketActivity(timeSec: Float, starXNorm: Float, starYNorm: Float): Float {
    val t = if (timeSec.isFinite()) timeSec else 0f
    val nx = if (starXNorm.isFinite()) starXNorm.coerceIn(0f, 1f) else 0.5f
    val ny = if (starYNorm.isFinite()) starYNorm.coerceIn(0f, 1f) else 0.5f
    fun g(cx: Float, cy: Float, invR2: Float): Float {
        val dx = nx - cx; val dy = ny - cy
        return exp(-(dx * dx + dy * dy) * invR2)
    }
    val p1 = g(0.5f + 0.62f * sin(t * 0.48f + 0.28f), 0.5f + 0.56f * cos(t * 0.34f + 2.22f), 13.5f)
    val p2 = g(0.5f + 0.64f * cos(t * 0.37f + 1.95f), 0.5f + 0.58f * sin(t * 0.52f + 0.65f), 11.5f)
    val p3 = g(0.5f + 0.60f * sin(t * 0.29f + 4.10f), 0.5f + 0.62f * sin(t * 0.43f + 2.85f), 15.0f)
    return (0.10f + 0.90f * smoothStep(0.18f, 0.85f, maxOf(p1, p2, p3))).coerceIn(0.10f, 1.0f)
}

/** Per-star optics: 1.6..4.2 Hz cadence, drifting air pockets, 0 jitter at 1x..2x, <=0.28dp at 5x. */
internal fun computeStarScintillation(
    timeSec: Float, starPhase: Float, starIndex: Int, zoom: Float,
    liveAtmosphereEnabled: Boolean, reducedMotion: Boolean, isBright: Boolean = true,
    starXNorm: Float = 0.5f, starYNorm: Float = 0.5f,
): StarScintillationSample {
    if (!liveAtmosphereEnabled || reducedMotion) return StarScintillationSample.NEUTRAL
    val t = if (timeSec.isFinite()) timeSec else 0f
    val p = if (starPhase.isFinite()) starPhase else 0f
    val safeZoom = if (zoom.isFinite()) zoom.coerceIn(1f, 5f) else 1f
    val i = starIndex and 0x7FFF
    val freqA = 1.6f + (i % 7) * 0.24f
    val freqB = 2.4f + ((i * 3) % 6) * 0.36f
    val sensitivity = when (i % 5) { 0 -> 0.45f; 1, 2 -> 0.78f; else -> 1.15f }
    val pocket = computeAtmosphericPocketActivity(t, starXNorm, starYNorm)
    val localEnv = (pocket * sensitivity).coerceIn(0.08f, 1.0f)
    val twinkleWave = 0.62f * sin(t * freqA * TAU + p) + 0.38f * cos(t * freqB * TAU + p * 1.37f)
    val openingBurst = computeStarOpeningBurst(t)
    val burstFrac = ((openingBurst - 1f) / (STAR_OPENING_BURST_PEAK - 1f)).coerceIn(0f, 1f)
    val baseAmp = if (isBright) 0.36f + (i % 5) * 0.035f else 0.10f + (i % 4) * 0.02f
    val minAlpha = if (isBright) 0.50f - 0.08f * burstFrac else 0.82f - 0.04f * burstFrac
    val maxAlpha = if (isBright) 1.50f + 0.15f * burstFrac else 1.18f + 0.04f * burstFrac
    val alphaFactor = (1f + baseAmp * localEnv * twinkleWave * openingBurst).coerceIn(minAlpha, maxAlpha)
    val highZoomRamp = if (safeZoom <= STAR_JITTER_START_ZOOM) 0f else smoothStep(STAR_JITTER_START_ZOOM, 5f, safeZoom)
    val lucky = computeLuckySeeingEnvelope(t)
    val jitterAmp = STAR_MAX_JITTER_AT_5X_DP * highZoomRamp * (0.65f + (i % 5) * 0.08f) * (0.30f + 0.70f * localEnv) * (0.65f + 0.35f * lucky)
    val dxDp = if (highZoomRamp == 0f) 0f else (sin(t * freqA * TAU * 0.93f + p * 1.9f) * jitterAmp).coerceIn(-STAR_JITTER_CLAMP_DP, STAR_JITTER_CLAMP_DP)
    val dyDp = if (highZoomRamp == 0f) 0f else (cos(t * freqB * TAU * 0.89f + p * 0.7f) * jitterAmp).coerceIn(-STAR_JITTER_CLAMP_DP, STAR_JITTER_CLAMP_DP)
    val chromaGate = if (isBright) smoothStep(0.30f, 0.76f, pocket) * (0.58f + 0.62f * sensitivity) else 0f
    val chromaticShift = if (isBright) ((0.65f * sin(t * freqB * TAU + p * 1.7f) + 0.35f * cos(t * freqA * TAU * 0.87f + p)) * chromaGate * openingBurst).coerceIn(-1f, 1f) else 0f
    val burstHalo = (openingBurst - 1f) * 0.40f
    val haloBreath = if (isBright) (1f + (highZoomRamp * 0.24f + burstHalo) * (0.5f + 0.5f * twinkleWave) * localEnv * lucky).coerceIn(0.95f, 1.28f + 0.14f * burstFrac) else 1f
    return StarScintillationSample(dxDp = dxDp, dyDp = dyDp, alphaFactor = alphaFactor, chromaticShift = chromaticShift, haloBreath = haloBreath)
}

internal fun telescopeAtmosphereModeLabel(stabilized: Boolean, lang: AppLanguage): String =
    when (lang) {
        AppLanguage.RU -> if (stabilized) "Стабилизация оптики" else "Живая атмосфера"
        AppLanguage.EN -> if (stabilized) "Optical Stabilization" else "Live Atmosphere"
    }

internal fun telescopeStabilizerStateLabel(stabilized: Boolean, lang: AppLanguage): String =
    when (lang) {
        AppLanguage.RU -> if (stabilized) "Включена" else "Выключена"
        AppLanguage.EN -> if (stabilized) "On" else "Off"
    }

/**
 * Draws a whisper-soft translucent atmospheric wave highlight clipped strictly to the Moon circle.
 */
internal fun DrawScope.drawMoonAtmosphericShimmer(
    center: Offset,
    diskRadius: Float,
    timeSec: Float,
    shimmerAlpha: Float,
) {
    if (shimmerAlpha <= 0.001f || diskRadius <= 1f || !timeSec.isFinite()) return
    val sweep = sin(timeSec * 0.41f) * diskRadius * 0.48f
    val perp = cos(timeSec * 0.29f) * diskRadius * 0.22f
    drawCircle(
        brush = Brush.linearGradient(
            colorStops = arrayOf(0f to Color.Transparent, 0.34f to ATMOS_SHIMMER_TINT.copy(alpha = shimmerAlpha * 0.25f), 0.5f to ATMOS_SHIMMER_TINT.copy(alpha = shimmerAlpha), 0.66f to ATMOS_SHIMMER_TINT.copy(alpha = shimmerAlpha * 0.22f), 1f to Color.Transparent),
            start = Offset(center.x - diskRadius * 0.92f + sweep, center.y - diskRadius * 0.72f + perp),
            end = Offset(center.x + diskRadius * 0.92f + sweep, center.y + diskRadius * 0.72f + perp),
        ),
        radius = diskRadius, center = center,
    )
    val rippleCenter = Offset(center.x + sin(timeSec * 0.79f + 1.1f) * diskRadius * 0.34f, center.y + cos(timeSec * 0.67f + 0.5f) * diskRadius * 0.28f)
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(0f to ATMOS_RIPPLE_TINT.copy(alpha = shimmerAlpha * 0.52f), 0.58f to ATMOS_RIPPLE_MID.copy(alpha = shimmerAlpha * 0.14f), 1f to Color.Transparent),
            center = rippleCenter, radius = diskRadius * 0.55f,
        ),
        radius = diskRadius, center = center,
    )
}
