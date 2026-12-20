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
import kotlin.math.sin

internal const val TELESCOPE_SEEING_FREQ_PRIMARY_HZ = 7.3f
internal const val TELESCOPE_SEEING_FREQ_SECONDARY_HZ = 11.7f
internal const val TELESCOPE_SEEING_FREQ_TERTIARY_HZ = 16.4f
internal const val TELESCOPE_SEEING_FREQ_DRIFT_HZ = 1.8f
internal const val TELESCOPE_SEEING_MIN_HIGH_ZOOM_DP = 0.25f
internal const val TELESCOPE_SEEING_MAX_OFFSET_DP = 0.95f
internal const val TELESCOPE_SEEING_MIN_SCALE = 0.996f
internal const val TELESCOPE_SEEING_MAX_SCALE = 1.004f
internal const val TELESCOPE_SHADER_MIN_AMPLITUDE_DP = 0.40f
internal const val TELESCOPE_SHADER_MAX_AMPLITUDE_DP = 1.85f
internal const val TELESCOPE_SHADER_MIN_WAVE_SCALE = 2.8f
internal const val TELESCOPE_SHADER_MAX_WAVE_SCALE = 5.4f
internal const val TELESCOPE_ATMOSPHERE_TOAST_MS = 1400L
private const val TAU = 6.2831853f

/**
 * Native AGSL isotropic Kolmogorov phase-gradient + Taylor frozen-flow seeing shader (Moon layer, API 33+).
 * Uses quintic gradient noise, 3-octave Kolmogorov decay (1.0 / 0.315 / 0.10), crossing wind layers,
 * curl-free spatial phase gradient refraction, slow lucky-seeing windows, and subtle 3-tap micro-softening.
 */
internal const val TELESCOPE_REFRACTION_AGSL = """
uniform shader contents;
uniform float2 uResolution;
uniform float uTime;
uniform float uAmplitudePx;
uniform float uWaveScale;

float2 hash22(float2 p) {
    float3 p3 = fract(float3(p.xyx) * float3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    float2 g = fract((p3.xx + p3.yz) * p3.zy) * 2.0 - 1.0;
    return g / max(length(g), 0.001);
}

float gnoise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    float a = dot(hash22(i), f);
    float b = dot(hash22(i + float2(1.0, 0.0)), f - float2(1.0, 0.0));
    float c = dot(hash22(i + float2(0.0, 1.0)), f - float2(0.0, 1.0));
    float d = dot(hash22(i + float2(1.0, 1.0)), f - float2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float2 rot2(float2 p) {
    return float2(0.80 * p.x - 0.60 * p.y, 0.60 * p.x + 0.80 * p.y);
}

float kolmogorovPhase(float2 p, float t) {
    float phase = gnoise(p + float2(0.46, 0.14) * t);
    float2 p2 = rot2(p) * 2.03 + float2(17.1, 31.7) + float2(0.26, -0.32) * t;
    phase += 0.315 * gnoise(p2);
    float2 p3 = rot2(rot2(p)) * 4.07 + float2(43.3, 11.9) + float2(-0.18, 0.34) * t;
    phase += 0.10 * gnoise(p3);
    return phase;
}

half4 main(float2 fragCoord) {
    if (uAmplitudePx <= 0.001) {
        return contents.eval(fragCoord);
    }
    float2 safeRes = max(uResolution, float2(1.0));
    float minRes = max(min(uResolution.x, uResolution.y), 1.0);
    float2 isoUv = (fragCoord - 0.5 * safeRes) / minRes;
    float2 sp = isoUv * uWaveScale;
    float t = uTime;

    float eps = 0.045;
    float p0 = kolmogorovPhase(sp, t);
    float px = kolmogorovPhase(sp + float2(eps, 0.0), t);
    float py = kolmogorovPhase(sp + float2(0.0, eps), t);
    float2 grad = float2(px - p0, py - p0) / eps;
    grad = (grad * 0.28) / (1.0 + 0.35 * length(grad));

    float envNoise = 0.5 + 0.5 * gnoise(isoUv * 1.3 + float2(0.19, -0.14) * t + float2(5.2, 19.8));
    float luckyEnv = 0.20 + 0.80 * smoothstep(0.28, 0.72, envNoise);
    float turbStrength = luckyEnv * clamp(length(grad) * 2.2, 0.0, 1.0);

    float2 maxCoord = safeRes - 1.0;
    float2 sampleCoord = clamp(fragCoord + grad * (uAmplitudePx * luckyEnv), float2(0.0), maxCoord);
    half4 baseCol = contents.eval(sampleCoord);

    float2 blurOff = (grad / max(length(grad), 0.001)) * 0.55;
    half4 softCol = baseCol * 0.5
        + contents.eval(clamp(sampleCoord + blurOff, float2(0.0), maxCoord)) * 0.25
        + contents.eval(clamp(sampleCoord - blurOff, float2(0.0), maxCoord)) * 0.25;
    return mix(baseCol, softCol, half(0.20 * turbStrength));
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
    val timeSec: Float, val amplitudePx: Float, val waveScale: Float, val widthPx: Float, val heightPx: Float,
) {
    companion object {
        val NEUTRAL = TelescopeRefractionUniforms(0f, 0f, TELESCOPE_SHADER_MIN_WAVE_SCALE, 1f, 1f)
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
    val z = ((safeZoom - 1f) / 4f).coerceIn(0f, 1f)
    val ampDp = TELESCOPE_SHADER_MIN_AMPLITUDE_DP + (TELESCOPE_SHADER_MAX_AMPLITUDE_DP - TELESCOPE_SHADER_MIN_AMPLITUDE_DP) * z
    val waveScale = TELESCOPE_SHADER_MIN_WAVE_SCALE + (TELESCOPE_SHADER_MAX_WAVE_SCALE - TELESCOPE_SHADER_MIN_WAVE_SCALE) * z
    return TelescopeRefractionUniforms(safeTime, ampDp * safeDensity, waveScale, safeW, safeH)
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
