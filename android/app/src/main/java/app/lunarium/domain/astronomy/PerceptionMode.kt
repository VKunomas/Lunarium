package app.lunarium.domain.astronomy

/**
 * Controls how Lunarium frames lunar observations and personal resonance cues.
 */
enum class PerceptionMode(val key: String) {
    SCIENCE("science"),
    RHYTHM("rhythm"),
    MYSTIC("mystic");

    val isPureAstronomy: Boolean
        get() = this == SCIENCE

    val showPersonalResonance: Boolean
        get() = this != SCIENCE

    val resonanceAuraGain: Float
        get() = when (this) {
            SCIENCE -> 0f
            RHYTHM -> 1f
            MYSTIC -> 1.48f
        }

    companion object {
        fun fromKey(raw: String?, legacyPureAstronomy: Boolean = false): PerceptionMode {
            if (raw.isNullOrBlank()) {
                return if (legacyPureAstronomy) SCIENCE else RHYTHM
            }
            return entries.firstOrNull { it.key == raw } ?: RHYTHM
        }
    }
}
