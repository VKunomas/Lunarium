package app.lunarium.ui.sky

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

internal enum class CometSilhouetteFamily {
    PURE_ION,
    PURE_DUST,
    GEOMETRIC_RAYS,
    MISTY_TEARDROP,
    SUNWARD_ANTITAIL,
    CLASSIC_TWIN_TAIL,
}

internal enum class CometShape {
    PURE_ION_NEEDLE,
    PURE_DUST_PLUME,
    SHARP_V_FORK,
    MISTY_TEARDROP,
    TEAL_GOSSAMER_HAIR,
    CRESCENT_AMBER_SWEEP,
    SUNWARD_ANTITAIL,
    TWIN_PARALLEL_RIBBONS,
    TRIPLE_FAN_CROWN,
    CLASSIC_TWIN_TAIL,
}

internal enum class CometPalette(
    val comaCore: Color, val comaHalo: Color, val ionCore: Color, val ionOuter: Color, val dustInner: Color, val dustOuter: Color,
) {
    ICE_SILVER(Color(0xFFF0F5F9), Color(0xFFB5CFD6), Color(0xFFD5E4EC), Color(0xFF8CAFC4), Color(0xFFE3E7EC), Color(0xFF9EAAB8)),
    PALE_SAPPHIRE(Color(0xFFF2F6FC), Color(0xFFB8C9E2), Color(0xFFD2E0F4), Color(0xFF7E99C2), Color(0xFFE2E7F0), Color(0xFF9AA7BC)),
    TEAL_MIST(Color(0xFFEFF7F6), Color(0xFFA9CFCB), Color(0xFFC8E0DF), Color(0xFF78A4A6), Color(0xFFE3EAE8), Color(0xFF9BA9A8)),
    CHAMPAGNE_WHISPER(Color(0xFFFFF5DC), Color(0xFFF2C16E), Color(0xFFFFE6A8), Color(0xFFD49844), Color(0xFFF7D8A0), Color(0xFFB88248)),
    AURORA_OPAL(Color(0xFFFFF4D2), Color(0xFFFFD16E), Color(0xFF8DFBF0), Color(0xFF2CD9D2), Color(0xFFFFE2B0), Color(0xFFD99B62)),
    ROSE_NEBULA(Color(0xFFFFEAF2), Color(0xFFFF8FB8), Color(0xFFFFB4E2), Color(0xFFE056A8), Color(0xFFFFC4BE), Color(0xFFC9688E)),
    EMERALD_AURORA(Color(0xFFE8FFF4), Color(0xFF69F0B8), Color(0xFF8CFFE0), Color(0xFF28C994), Color(0xFFB6F7D8), Color(0xFF4BA88A)),
    AMETHYST_DUSK(Color(0xFFF4EAFF), Color(0xFFB78CFF), Color(0xFFC8B5FF), Color(0xFF7E5CE6), Color(0xFFDEC4FF), Color(0xFF946EC8)),
}

internal val TAP_SHIFT_PALETTES = listOf(
    CometPalette.AURORA_OPAL, CometPalette.ROSE_NEBULA, CometPalette.EMERALD_AURORA,
    CometPalette.AMETHYST_DUSK, CometPalette.CHAMPAGNE_WHISPER,
)

internal val BASE_COMET_PALETTES = listOf(
    CometPalette.ICE_SILVER, CometPalette.PALE_SAPPHIRE, CometPalette.TEAL_MIST, CometPalette.CHAMPAGNE_WHISPER,
)

internal val PASS_COMET_PALETTES = listOf(
    CometPalette.ICE_SILVER, CometPalette.CHAMPAGNE_WHISPER, CometPalette.TEAL_MIST,
    CometPalette.EMERALD_AURORA, CometPalette.PALE_SAPPHIRE, CometPalette.AMETHYST_DUSK, CometPalette.ROSE_NEBULA,
)

internal data class CometSplitDuo(
    val id: String,
    val ionCore: Color, val ionOuter: Color,
    val dustInner: Color, val dustOuter: Color,
    val comaCore: Color, val comaHalo: Color,
)

internal val TAP_SPLIT_DUOS = listOf(
    CometSplitDuo("cyan_gold", Color(0xFF8FFCF2), Color(0xFF28D6CF), Color(0xFFFFDF9B), Color(0xFFE39E4D), Color(0xFFFFF5DC), Color(0xFFFFC966)),
    CometSplitDuo("violet_rose", Color(0xFFC5C9FF), Color(0xFF6B7AE8), Color(0xFFFFC4B8), Color(0xFFE07494), Color(0xFFFFEDF0), Color(0xFFFF9AB2)),
    CometSplitDuo("emerald_amber", Color(0xFF8EFFDC), Color(0xFF22C79B), Color(0xFFFFDB94), Color(0xFFD99542), Color(0xFFFFF6DE), Color(0xFFF2C26B)),
    CometSplitDuo("amethyst_peach", Color(0xFFCDB4FF), Color(0xFF815AE8), Color(0xFFFFCEAC), Color(0xFFDB8C66), Color(0xFFFFF0E6), Color(0xFFF5B28C)),
    CometSplitDuo("blue_champagne", Color(0xFFC6E6FF), Color(0xFF5FA6E6), Color(0xFFFFE5AE), Color(0xFFD49646), Color(0xFFFFF6E0), Color(0xFFF2C472)),
)

internal fun splitDuoForPalette(palette: CometPalette): CometSplitDuo = when (palette) {
    CometPalette.AURORA_OPAL -> TAP_SPLIT_DUOS[0]
    CometPalette.ROSE_NEBULA -> TAP_SPLIT_DUOS[1]
    CometPalette.EMERALD_AURORA -> TAP_SPLIT_DUOS[2]
    CometPalette.AMETHYST_DUSK -> TAP_SPLIT_DUOS[3]
    CometPalette.CHAMPAGNE_WHISPER -> TAP_SPLIT_DUOS[4]
    CometPalette.ICE_SILVER -> TAP_SPLIT_DUOS[0]
    CometPalette.PALE_SAPPHIRE -> TAP_SPLIT_DUOS[1]
    CometPalette.TEAL_MIST -> TAP_SPLIT_DUOS[2]
}

internal data class CometNaturalShimmer(val duo: CometSplitDuo, val blend: Float)

internal fun naturalCometShimmer(pass: CometPass, salt: Int = 0): CometNaturalShimmer? {
    val safeSalt = salt and 0x7FFF_FFFF
    if ((pass.passId * 37 + safeSalt * 13) % 10 >= 3) return null
    val p = pass.progress
    if (p <= 0.24f || p >= 0.76f) return null
    val u = ((p - 0.24f) / 0.52f).coerceIn(0f, 1f)
    val wave = sin(PI.toFloat() * u).pow(1.35f) * 0.78f
    if (wave <= 0.01f) return null
    return CometNaturalShimmer(TAP_SPLIT_DUOS[(pass.passId + safeSalt) % TAP_SPLIT_DUOS.size], wave)
}

internal data class CometProfileSpec(
    val shape: CometShape,
    val family: CometSilhouetteFamily,
    val profileId: String,
    val ionLenMul: Float,
    val dustLenMul: Float,
    val fanBaseMinDp: Float,
    val fanBaseJitterDp: Float,
    val dustAngleRad: Float,
    val dustCtrlYFactor: Float,
    val ionBendFactor: Float,
    val dustOuterAlpha: Float,
    val dustInnerAlpha: Float,
    val ionOuterAlpha: Float,
    val ionCoreAlpha: Float,
    val ionWidenDp: Float,
    val ionSplayRad: Float,
    val secondaryProngLenMul: Float,
    val secondaryProngAlpha: Float,
    val secondaryProngAngleOffsetRad: Float,
    val hasInnerDustCore: Boolean,
    val comaOuterScale: Float,
    val comaPeakAlpha: Float,
    val dustWarmBias: Float,
    val dustHaloAlpha: Float = 0.042f,
    val antiTailLenMul: Float = 0f,
    val antiTailAlpha: Float = 0f,
    val parallelGapDp: Float = 0f,
    val wingAngleRad: Float = 0f,
    val wingLenMul: Float = 0f,
    val wingAlpha: Float = 0f,
    val ionTealBias: Float = 0f,
)

internal data class CometPass(
    val passId: Int, val elapsed: Float, val dur: Float, val yFrac: Float, val dir: Float,
    val slope: Float, val bendFrac: Float, val scale: Float, val shape: CometShape, val palette: CometPalette,
    val ionLenDp: Float, val dustLenDp: Float, val dustFanWidthDp: Float, val dustAngleRad: Float,
    val particleCount: Int, val gossamerBoost: Boolean = false,
) {
    val progress: Float get() = if (dur > 0f) (elapsed / dur).coerceIn(0f, 1f) else 0f
}

internal data class CometTrailCurve(
    val dustLen: Float, val ionLen: Float,
    val dustCtrlX: Float, val dustCtrlY: Float, val dustEndX: Float, val dustEndY: Float,
    val ionCtrlX: Float, val ionCtrlY: Float, val ionEndX: Float, val ionEndY: Float,
)

/** 10 structurally distinct procedural comet silhouettes balanced for OLED & IPS legibility. */
internal val COMET_PROFILE_CATALOG: List<CometProfileSpec> = listOf(
    CometProfileSpec(
        shape = CometShape.PURE_ION_NEEDLE,
        family = CometSilhouetteFamily.PURE_ION,
        profileId = "pure_ion_needle",
        ionLenMul = 1.28f, dustLenMul = 0.78f,
        fanBaseMinDp = 28.0f, fanBaseJitterDp = 5.0f,
        dustAngleRad = 0.08f, dustCtrlYFactor = 0.22f, ionBendFactor = 0.012f,
        dustOuterAlpha = 0.072f, dustInnerAlpha = 0.044f, dustHaloAlpha = 0.032f,
        ionOuterAlpha = 0.098f, ionCoreAlpha = 0.148f,
        ionWidenDp = 4.2f, ionSplayRad = 0.065f,
        secondaryProngLenMul = 0.84f, secondaryProngAlpha = 0.092f, secondaryProngAngleOffsetRad = 0.095f,
        hasInnerDustCore = true, comaOuterScale = 0.96f, comaPeakAlpha = 0.50f, dustWarmBias = 0.08f,
    ),
    CometProfileSpec(
        shape = CometShape.PURE_DUST_PLUME,
        family = CometSilhouetteFamily.PURE_DUST,
        profileId = "pure_dust_plume",
        ionLenMul = 0.65f, dustLenMul = 1.22f,
        fanBaseMinDp = 54.0f, fanBaseJitterDp = 8.0f,
        dustAngleRad = 0.09f, dustCtrlYFactor = 0.36f, ionBendFactor = 0.018f,
        dustOuterAlpha = 0.136f, dustInnerAlpha = 0.092f, dustHaloAlpha = 0.048f,
        ionOuterAlpha = 0f, ionCoreAlpha = 0f,
        ionWidenDp = 6.0f, ionSplayRad = 0f,
        secondaryProngLenMul = 0f, secondaryProngAlpha = 0f, secondaryProngAngleOffsetRad = 0f,
        hasInnerDustCore = true, comaOuterScale = 1.26f, comaPeakAlpha = 0.47f, dustWarmBias = 0.30f,
    ),
    CometProfileSpec(
        shape = CometShape.SHARP_V_FORK,
        family = CometSilhouetteFamily.GEOMETRIC_RAYS,
        profileId = "sharp_v_fork",
        ionLenMul = 1.16f, dustLenMul = 0.88f,
        fanBaseMinDp = 26.0f, fanBaseJitterDp = 5.0f,
        dustAngleRad = 0.11f, dustCtrlYFactor = 0.22f, ionBendFactor = 0.044f,
        dustOuterAlpha = 0.064f, dustInnerAlpha = 0.038f, dustHaloAlpha = 0.030f,
        ionOuterAlpha = 0.092f, ionCoreAlpha = 0.132f,
        ionWidenDp = 3.8f, ionSplayRad = 0.12f,
        secondaryProngLenMul = 0.98f, secondaryProngAlpha = 0.120f, secondaryProngAngleOffsetRad = 0.14f,
        hasInnerDustCore = true, comaOuterScale = 0.96f, comaPeakAlpha = 0.49f, dustWarmBias = 0.08f,
    ),
    CometProfileSpec(
        shape = CometShape.MISTY_TEARDROP,
        family = CometSilhouetteFamily.MISTY_TEARDROP,
        profileId = "misty_teardrop",
        ionLenMul = 0.42f, dustLenMul = 0.44f,
        fanBaseMinDp = 28.0f, fanBaseJitterDp = 5.0f,
        dustAngleRad = 0.06f, dustCtrlYFactor = 0.18f, ionBendFactor = 0.010f,
        dustOuterAlpha = 0.118f, dustInnerAlpha = 0.082f, dustHaloAlpha = 0.050f,
        ionOuterAlpha = 0f, ionCoreAlpha = 0f,
        ionWidenDp = 5.8f, ionSplayRad = 0f,
        secondaryProngLenMul = 0f, secondaryProngAlpha = 0f, secondaryProngAngleOffsetRad = 0f,
        hasInnerDustCore = true, comaOuterScale = 1.48f, comaPeakAlpha = 0.52f, dustWarmBias = 0.16f,
    ),
    CometProfileSpec(
        shape = CometShape.TEAL_GOSSAMER_HAIR,
        family = CometSilhouetteFamily.PURE_ION,
        profileId = "teal_gossamer_hair",
        ionLenMul = 1.38f, dustLenMul = 0.74f,
        fanBaseMinDp = 26.0f, fanBaseJitterDp = 5.0f,
        dustAngleRad = 0.07f, dustCtrlYFactor = 0.20f, ionBendFactor = 0.014f,
        dustOuterAlpha = 0.068f, dustInnerAlpha = 0.040f, dustHaloAlpha = 0.036f,
        ionOuterAlpha = 0.092f, ionCoreAlpha = 0.136f,
        ionWidenDp = 3.6f, ionSplayRad = 0.045f,
        secondaryProngLenMul = 0f, secondaryProngAlpha = 0f, secondaryProngAngleOffsetRad = 0f,
        hasInnerDustCore = true, comaOuterScale = 0.94f, comaPeakAlpha = 0.49f, dustWarmBias = 0f,
        wingAngleRad = 0.11f, wingLenMul = 0.72f, wingAlpha = 0.076f,
        ionTealBias = 0.80f,
    ),
    CometProfileSpec(
        shape = CometShape.CRESCENT_AMBER_SWEEP,
        family = CometSilhouetteFamily.PURE_DUST,
        profileId = "crescent_amber_sweep",
        ionLenMul = 0.72f, dustLenMul = 1.28f,
        fanBaseMinDp = 46.0f, fanBaseJitterDp = 8.0f,
        dustAngleRad = 0.14f, dustCtrlYFactor = 0.42f, ionBendFactor = 0.028f,
        dustOuterAlpha = 0.132f, dustInnerAlpha = 0.088f, dustHaloAlpha = 0.046f,
        ionOuterAlpha = 0f, ionCoreAlpha = 0f,
        ionWidenDp = 4.0f, ionSplayRad = 0f,
        secondaryProngLenMul = 0f, secondaryProngAlpha = 0f, secondaryProngAngleOffsetRad = 0f,
        hasInnerDustCore = true, comaOuterScale = 1.20f, comaPeakAlpha = 0.47f, dustWarmBias = 0.85f,
    ),
    CometProfileSpec(
        shape = CometShape.SUNWARD_ANTITAIL,
        family = CometSilhouetteFamily.SUNWARD_ANTITAIL,
        profileId = "sunward_antitail",
        ionLenMul = 1.18f, dustLenMul = 0.92f,
        fanBaseMinDp = 34.0f, fanBaseJitterDp = 6.0f,
        dustAngleRad = 0.12f, dustCtrlYFactor = 0.28f, ionBendFactor = 0.012f,
        dustOuterAlpha = 0.088f, dustInnerAlpha = 0.056f, dustHaloAlpha = 0.038f,
        ionOuterAlpha = 0.090f, ionCoreAlpha = 0.126f,
        ionWidenDp = 4.0f, ionSplayRad = 0.04f,
        secondaryProngLenMul = 0.78f, secondaryProngAlpha = 0.084f, secondaryProngAngleOffsetRad = 0.10f,
        hasInnerDustCore = true, comaOuterScale = 1.10f, comaPeakAlpha = 0.51f, dustWarmBias = 0.22f,
        antiTailLenMul = 0.34f, antiTailAlpha = 0.095f,
    ),
    CometProfileSpec(
        shape = CometShape.TWIN_PARALLEL_RIBBONS,
        family = CometSilhouetteFamily.GEOMETRIC_RAYS,
        profileId = "twin_parallel_ribbons",
        ionLenMul = 1.18f, dustLenMul = 0.82f,
        fanBaseMinDp = 28.0f, fanBaseJitterDp = 5.0f,
        dustAngleRad = 0.10f, dustCtrlYFactor = 0.18f, ionBendFactor = 0.010f,
        dustOuterAlpha = 0.062f, dustInnerAlpha = 0.036f, dustHaloAlpha = 0.032f,
        ionOuterAlpha = 0.090f, ionCoreAlpha = 0.122f,
        ionWidenDp = 3.2f, ionSplayRad = 0f,
        secondaryProngLenMul = 0.94f, secondaryProngAlpha = 0.102f, secondaryProngAngleOffsetRad = 0f,
        hasInnerDustCore = true, comaOuterScale = 0.98f, comaPeakAlpha = 0.49f, dustWarmBias = 0.06f,
        parallelGapDp = 7.4f,
    ),
    CometProfileSpec(
        shape = CometShape.TRIPLE_FAN_CROWN,
        family = CometSilhouetteFamily.GEOMETRIC_RAYS,
        profileId = "triple_fan_crown",
        ionLenMul = 1.08f, dustLenMul = 0.90f,
        fanBaseMinDp = 32.0f, fanBaseJitterDp = 5.0f,
        dustAngleRad = 0.12f, dustCtrlYFactor = 0.24f, ionBendFactor = 0.008f,
        dustOuterAlpha = 0.066f, dustInnerAlpha = 0.038f, dustHaloAlpha = 0.034f,
        ionOuterAlpha = 0.084f, ionCoreAlpha = 0.120f,
        ionWidenDp = 3.6f, ionSplayRad = 0f,
        secondaryProngLenMul = 0f, secondaryProngAlpha = 0f, secondaryProngAngleOffsetRad = 0f,
        hasInnerDustCore = true, comaOuterScale = 1.08f, comaPeakAlpha = 0.50f, dustWarmBias = 0.08f,
        wingAngleRad = 0.15f, wingLenMul = 0.80f, wingAlpha = 0.088f,
    ),
    CometProfileSpec(
        shape = CometShape.CLASSIC_TWIN_TAIL,
        family = CometSilhouetteFamily.CLASSIC_TWIN_TAIL,
        profileId = "classic_twin_tail",
        ionLenMul = 1.16f, dustLenMul = 1.00f,
        fanBaseMinDp = 38.0f, fanBaseJitterDp = 6.0f,
        dustAngleRad = 0.15f, dustCtrlYFactor = 0.32f, ionBendFactor = 0.014f,
        dustOuterAlpha = 0.118f, dustInnerAlpha = 0.078f, dustHaloAlpha = 0.042f,
        ionOuterAlpha = 0.094f, ionCoreAlpha = 0.122f,
        ionWidenDp = 5.2f, ionSplayRad = 0.020f,
        secondaryProngLenMul = 0.64f, secondaryProngAlpha = 0.034f, secondaryProngAngleOffsetRad = 0.055f,
        hasInnerDustCore = true, comaOuterScale = 1.02f, comaPeakAlpha = 0.47f, dustWarmBias = 0.22f,
    ),
)

/** Fixed cycle order where no two adjacent indices (including wrap 9->0) share a silhouette family. */
private val COMET_ANTI_REPEAT_ORDER: List<CometShape> = listOf(
    CometShape.CLASSIC_TWIN_TAIL,
    CometShape.TRIPLE_FAN_CROWN,
    CometShape.CRESCENT_AMBER_SWEEP,
    CometShape.PURE_ION_NEEDLE,
    CometShape.MISTY_TEARDROP,
    CometShape.SHARP_V_FORK,
    CometShape.PURE_DUST_PLUME,
    CometShape.SUNWARD_ANTITAIL,
    CometShape.TWIN_PARALLEL_RIBBONS,
    CometShape.TEAL_GOSSAMER_HAIR,
)

internal fun cometProfileFor(shape: CometShape): CometProfileSpec =
    COMET_PROFILE_CATALOG.first { it.shape == shape }

internal fun cometShapeForPass(passId: Int, salt: Int = 0): CometShape {
    val count = COMET_ANTI_REPEAT_ORDER.size
    val cycleIdx = (passId - 1).coerceAtLeast(0)
    val safeSalt = salt and 0x7FFF_FFFF
    val dir = if (((safeSalt / count) and 1) == 0) 1 else (count - 1)
    return COMET_ANTI_REPEAT_ORDER[(safeSalt + cycleIdx * dir) % count]
}

internal fun cometProfileForPass(passId: Int, salt: Int = 0): CometProfileSpec =
    cometProfileFor(cometShapeForPass(passId, salt))

internal fun cometTrailCurve(pass: CometPass, density: Float, flare: Float = 0f): CometTrailCurve {
    val profile = cometProfileFor(pass.shape)
    val ionLen = pass.ionLenDp * density * (1f + 0.06f * flare)
    val dustLen = pass.dustLenDp * density * (1f + 0.05f * flare)
    val dustSign = if (pass.bendFrac >= 0f) 1f else -1f
    val dustEndX = -dustLen * cos(pass.dustAngleRad)
    val dustEndY = dustLen * sin(pass.dustAngleRad) * dustSign
    val ionSign = -dustSign
    return CometTrailCurve(
        dustLen = dustLen, ionLen = ionLen,
        dustCtrlX = dustEndX * 0.44f, dustCtrlY = dustEndY * profile.dustCtrlYFactor,
        dustEndX = dustEndX, dustEndY = dustEndY,
        ionCtrlX = -ionLen * 0.48f, ionCtrlY = ionSign * ionLen * (profile.ionBendFactor * 0.45f),
        ionEndX = -ionLen, ionEndY = ionSign * ionLen * profile.ionBendFactor,
    )
}
