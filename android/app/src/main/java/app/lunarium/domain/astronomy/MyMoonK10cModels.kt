package app.lunarium.domain.astronomy

enum class VerdictFocusLens(val key: String) {
    GENERAL("general"),
    WORK("work"),
    RELATIONSHIPS("relationships"),
    ENERGY("energy");

    companion object {
        fun fromKey(raw: String?): VerdictFocusLens =
            entries.firstOrNull { it.key == raw } ?: GENERAL
    }
}

enum class ProfileGender(val key: String) {
    UNSPECIFIED("unspecified"),
    MALE("male"),
    FEMALE("female");

    companion object {
        fun fromKey(raw: String?): ProfileGender =
            entries.firstOrNull { it.key == raw } ?: UNSPECIFIED
    }
}

enum class VerdictDialogueChoice(val index: Int) {
    FOCUS_A(0),
    FOCUS_B(1),
    OPPORTUNITY(2),
    PRECAUTION(3),
}

enum class EveningEchoMatch(val key: String) {
    SPOT_ON("spot_on"),
    PARTIAL("partial"),
    DIFFERENT("different"),
}

enum class BreathingModeId(val key: String) {
    LUNAR_SLEEP("sleep"),
    ANXIETY_RESET("sos"),
    CLEAR_FOCUS("focus"),
    MORNING_IMPULSE("impulse"),
}

data class LensVerdictComputation(
    val lens: VerdictFocusLens,
    val scorePercent: Int,
    val tone: DailyVerdictTone,
    val waveIndex: Int,
    val blindSpotIndex: Int,
    val doIndex: Int,
    val dontIndex: Int,
    val dialogueChoice: VerdictDialogueChoice? = null,
)
