package app.lunarium.domain.copy

import app.lunarium.domain.astronomy.PerceptionMode

/** Which wave copy pool a perception lens draws from. */
enum class WavePoolKind {
    SCIENCE,
    RHYTHM,
    MYSTIC,
}

/** Declarative capability and vocabulary rules for one [PerceptionMode]. */
data class LensSpec(
    val mode: PerceptionMode,
    val wavePool: WavePoolKind,
    val allowAstrologyMetaphors: Boolean,
    val allowArcanaBridge: Boolean,
    val allowIntuitionVocabulary: Boolean,
    val forbidOfficeJargon: Boolean,
    val showScienceMetrics: Boolean,
    val defaultToneRegister: ToneRegister,
    val strictMysticPool: Boolean = false,
    val forbidCoachingFocus: Boolean = false,
)

/** Single source of truth replacing scattered `mode == SCIENCE/MYSTIC` branches. */
object LensManifest {
    private val SCIENCE_SPEC = LensSpec(
        mode = PerceptionMode.SCIENCE,
        wavePool = WavePoolKind.SCIENCE,
        allowAstrologyMetaphors = false,
        allowArcanaBridge = false,
        allowIntuitionVocabulary = false,
        forbidOfficeJargon = true,
        showScienceMetrics = true,
        defaultToneRegister = ToneRegister.PRECISE,
        strictMysticPool = false,
        forbidCoachingFocus = false,
    )

    private val RHYTHM_SPEC = LensSpec(
        mode = PerceptionMode.RHYTHM,
        wavePool = WavePoolKind.RHYTHM,
        allowAstrologyMetaphors = false,
        allowArcanaBridge = false,
        allowIntuitionVocabulary = false,
        forbidOfficeJargon = false,
        showScienceMetrics = false,
        defaultToneRegister = ToneRegister.WARM,
        strictMysticPool = false,
        forbidCoachingFocus = false,
    )

    private val MYSTIC_SPEC = LensSpec(
        mode = PerceptionMode.MYSTIC,
        wavePool = WavePoolKind.MYSTIC,
        allowAstrologyMetaphors = true,
        allowArcanaBridge = true,
        allowIntuitionVocabulary = true,
        forbidOfficeJargon = true,
        showScienceMetrics = false,
        defaultToneRegister = ToneRegister.FOCUSED,
        strictMysticPool = true,
        forbidCoachingFocus = true,
    )

    fun forMode(mode: PerceptionMode): LensSpec = when (mode) {
        PerceptionMode.SCIENCE -> SCIENCE_SPEC
        PerceptionMode.RHYTHM -> RHYTHM_SPEC
        PerceptionMode.MYSTIC -> MYSTIC_SPEC
    }

    fun forModeKey(key: String?): LensSpec =
        forMode(PerceptionMode.fromKey(key?.trim()?.lowercase()))

    fun wavePoolFor(modeKey: String?): WavePoolKind = forModeKey(modeKey).wavePool
}
