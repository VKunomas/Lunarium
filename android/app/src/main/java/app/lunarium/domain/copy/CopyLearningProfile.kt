package app.lunarium.domain.copy

import kotlin.math.max

/** Beta(alpha, beta) counts rounded to 1/1000 so the codec round-trips exactly. */
data class BetaCount(val alpha: Double = 1.0, val beta: Double = 1.0) {
    val evidence: Double get() = alpha + beta - 2.0

    /** In -1..1 and exactly `0.0` at the prior (cold start). */
    val signal: Double get() = (alpha - beta) / (alpha + beta)

    fun decayed(factor: Double) =
        BetaCount(round3(1.0 + (alpha - 1.0) * factor), round3(1.0 + (beta - 1.0) * factor))

    fun bump(da: Double, db: Double) =
        BetaCount(round3(minOf(alpha + da, MAX_COUNT)), round3(minOf(beta + db, MAX_COUNT)))

    companion object {
        const val MAX_COUNT = 400.0
        fun round3(v: Double): Double = Math.round(v * 1000.0) / 1000.0
    }
}

/** Persistent set of keyed Beta counts with 0% calendar-time decay; only non-prior cells stored. */
data class LearningBank(val day: Int = NEVER, val cells: Map<String, BetaCount> = emptyMap()) {
    fun get(key: String): BetaCount = cells[key] ?: BetaCount()

    fun add(today: Int, key: String, da: Double, db: Double, capacity: Int = Int.MAX_VALUE): LearningBank {
        val advance = day == NEVER || today > day
        val next = LinkedHashMap(cells)
        next[key] = (next[key] ?: BetaCount()).bump(da, db)
        while (next.size > capacity) {
            val weakest = next.entries.filter { it.key != key }.minByOrNull { it.value.evidence } ?: break
            next.remove(weakest.key)
        }
        return LearningBank(if (advance) today else day, next)
    }

    fun addOpt(today: Int, key: String?, da: Double, db: Double): LearningBank =
        if (key == null) this else add(today, key, da, db)

    /** Gently dampens stale anchor evidence only when shift-aware drift detection fires. */
    fun dampen(factor: Double): LearningBank =
        LearningBank(day, cells.mapValues { it.value.decayed(factor) }.filterValues { it.evidence > 0.0 })

    fun <E : Enum<E>> top(all: Collection<E>): E? =
        all.filter { get(it.name).signal > 0.0 }
            .maxWithOrNull(compareBy<E> { get(it.name).signal }.thenByDescending { it.ordinal })

    companion object {
        const val NEVER = Int.MIN_VALUE
    }
}

/**
 * Offline two-contour shift-aware learning profile (encoded < 4 KB, pure Kotlin, 0% idle decay).
 *
 * Contour A (shared delivery): axes, speech forms, tone. Contour B1 (cycle accuracy): [triggers].
 * Contour B2 (Tarot preferences): [tarot]. B1 and B2 are strictly isolated; learning never touches
 * card draws and crisis context never gets scored.
 */
data class CopyLearningProfile(
    val axes: LearningBank = LearningBank(),
    val forms: LearningBank = LearningBank(),
    val tones: LearningBank = LearningBank(),
    val triggers: LearningBank = LearningBank(),
    val tarot: LearningBank = LearningBank(),
    val lastWeakPositiveDay: Int = LearningBank.NEVER,
    val totalSignals: Int = 0,
    val shiftState: ShiftState = ShiftState(),
) {
    val lastUpdateDay: Int get() = maxOf(axes.day, forms.day, tones.day, triggers.day, tarot.day)

    fun daysSinceLastActive(today: Int): Int = shiftState.daysSinceLastActive(today)
    fun consecutiveMisses(): Int = shiftState.consecutiveMisses
    fun hasShiftedRecently(): Boolean = shiftState.hasShiftedRecently()

    private fun signal(): Int = minOf(totalSignals + 1, MAX_SIGNALS)

    private fun applyShift(today: Int, positive: Boolean, axis: LifeAxis?, dampenTriggers: Boolean): CopyLearningProfile {
        val eval = ShiftAwareLearning.recordSignal(
            shiftState, today, positive, axis?.name, axes.top(LifeAxis.entries)?.name,
        )
        if (!eval.shouldDampenAnchor) return copy(shiftState = eval.state)
        val f = ShiftAwareLearning.ANCHOR_DAMP_FACTOR
        return copy(
            axes = axes.dampen(f), forms = forms.dampen(f), tones = tones.dampen(f),
            triggers = if (dampenTriggers) triggers.dampen(f) else triggers, shiftState = eval.state,
        )
    }

    private fun contourA(
        today: Int, axis: LifeAxis?, form: CopySpeechForm?, tone: ToneRegister?,
        da: Double, db: Double, axisExtra: Double = 0.0, formExtra: Double = 0.0, toneExtra: Double = 0.0,
    ) = copy(
        axes = axes.addOpt(today, axis?.name, da, db + axisExtra),
        forms = forms.addOpt(today, form?.name, da, db + formExtra),
        tones = tones.addOpt(today, tone?.name, da, db + toneExtra),
    )

    private fun contourB1(today: Int, active: Set<CycleTrigger>, da: Double, db: Double) =
        copy(triggers = active.fold(triggers) { bank, t -> bank.add(today, t.name, da, db) })

    fun recordEveningEcho(
        today: Int, accuracy: FeedbackAccuracy, detail: FeedbackDetail?,
        axis: LifeAxis?, form: CopySpeechForm?, tone: ToneRegister?,
        activeTriggers: Set<CycleTrigger>,
    ): CopyLearningProfile {
        val (da, db) = when (accuracy) {
            FeedbackAccuracy.SPOT_ON -> 1.0 to 0.0
            FeedbackAccuracy.PARTIAL -> 0.4 to 0.2
            FeedbackAccuracy.DIFFERENT -> 0.0 to 1.0
        }
        val amp = if (accuracy == FeedbackAccuracy.SPOT_ON) 0.0 else DETAIL_AMPLIFY
        val shifted = applyShift(today, accuracy != FeedbackAccuracy.DIFFERENT, axis, dampenTriggers = true)
        val a = shifted.contourA(
            today, axis, form, tone, da, db,
            axisExtra = if (detail == FeedbackDetail.TOPIC) amp else 0.0,
            formExtra = if (detail == FeedbackDetail.TONE) amp else 0.0,
            toneExtra = if (detail == FeedbackDetail.TONE) amp else 0.0,
        )
        val energyExtra = if (detail == FeedbackDetail.ENERGY) amp else 0.0
        return a.contourB1(today, activeTriggers, da, db + energyExtra).copy(totalSignals = signal())
    }

    fun recordVerdictFeedback(
        today: Int, feedback: VerdictFeedback, axis: LifeAxis?, form: CopySpeechForm?,
        tone: ToneRegister?, activeTriggers: Set<CycleTrigger>,
    ): CopyLearningProfile {
        val positive = feedback == VerdictFeedback.RESONATES
        val da = if (positive) VERDICT_WEIGHT else 0.0
        val db = if (!positive) VERDICT_WEIGHT else 0.0
        val shifted = applyShift(today, positive, axis, dampenTriggers = true)
        return shifted.contourA(today, axis, form, tone, da, db)
            .contourB1(today, activeTriggers, da, db).copy(totalSignals = signal())
    }

    /** Auto-correlates real state (1..5) with cycle signals; feeds ONLY Contour B1 at 0.5 weight. */
    fun recordCalibrationCorrelation(
        today: Int, bodyScore: Int, emotionScore: Int, mindScore: Int,
        physicalPct: Int, emotionalPct: Int, intellectualPct: Int, phaseMatchPct: Int?,
    ): CopyLearningProfile {
        fun state(score: Int) = when { score >= 4 -> 1; score <= 2 -> -1; else -> 0 }
        fun cycle(pct: Int) = when { pct >= CYCLE_PCT_BAND -> 1; pct <= -CYCLE_PCT_BAND -> -1; else -> 0 }
        var bank = triggers; var compared = 0; var agreed = 0
        fun compare(trigger: CycleTrigger, predicted: Int, actual: Int) {
            if (predicted == 0 || actual == 0) return
            compared++
            val hit = predicted == actual
            if (hit) agreed++
            bank = bank.add(today, trigger.name, if (hit) CALIBRATION_WEIGHT else 0.0, if (hit) 0.0 else CALIBRATION_WEIGHT)
        }
        val scores = listOf(bodyScore, emotionScore, mindScore).map { it.coerceIn(1, 5) }
        compare(CycleTrigger.PHYSICAL, cycle(physicalPct), state(scores[0]))
        compare(CycleTrigger.EMOTIONAL, cycle(emotionalPct), state(scores[1]))
        compare(CycleTrigger.INTELLECTUAL, cycle(intellectualPct), state(scores[2]))
        if (phaseMatchPct != null) {
            val predicted = when { phaseMatchPct >= 60 -> 1; phaseMatchPct <= 40 -> -1; else -> 0 }
            val overall = when { scores.sum() >= 11 -> 1; scores.sum() <= 7 -> -1; else -> 0 }
            compare(CycleTrigger.SKY_PHASE, predicted, overall)
        }
        if (compared == 0) return this
        if (agreed * 2 != compared) {
            val hit = agreed * 2 > compared
            bank = bank.add(today, CycleTrigger.CALIBRATION.name, if (hit) CALIBRATION_WEIGHT else 0.0, if (hit) 0.0 else CALIBRATION_WEIGHT)
        }
        return copy(triggers = bank, totalSignals = signal(), shiftState = ShiftAwareLearning.touchActiveDay(shiftState, today))
    }

    /** Silent opens/taps: weak positive to Contour A, at most once per [today]. */
    fun recordWeakPositive(today: Int, axis: LifeAxis?, form: CopySpeechForm?, tone: ToneRegister?): CopyLearningProfile {
        if (today == lastWeakPositiveDay || (axis == null && form == null && tone == null)) return this
        return contourA(today, axis, form, tone, WEAK_WEIGHT, 0.0).copy(lastWeakPositiveDay = today)
    }

    /** Tarot Mirror: Contour A at 0.5x and Contour B2 only; Contour B1 is never touched. */
    fun recordTarotResonance(
        today: Int, event: TarotResonanceEvent, axis: LifeAxis?, form: CopySpeechForm?, tone: ToneRegister?,
    ): CopyLearningProfile {
        val da = if (event.resonanceKey == "resonated") TAROT_FACTOR else 0.0
        val db = if (event.resonanceKey == "different") TAROT_FACTOR else 0.0
        if (da == 0.0 && db == 0.0) return this
        val shifted = applyShift(today, da > 0.0, axis, dampenTriggers = false)
        var bank = shifted.tarot
        for (key in listOf("r_" + sanitize(event.readingStyleKey), "s_" + sanitize(event.spreadKindKey))) {
            bank = bank.add(today, key, da, db, TAROT_CAPACITY)
        }
        return shifted.contourA(today, axis, form, tone, da, db).copy(tarot = bank, totalSignals = signal())
    }

    /** Combines Contour A + B1. Crisis context is flattened to `0.0` (never favors or suppresses). */
    fun scoreCandidate(
        axis: LifeAxis?, form: CopySpeechForm, tone: ToneRegister?,
        trigger: CycleTrigger?, isCrisisContext: Boolean,
    ): Double {
        if (isCrisisContext) return 0.0
        return (axis?.let { axes.get(it.name).signal } ?: 0.0) * W_AXIS +
            forms.get(form.name).signal * W_FORM +
            (tone?.let { tones.get(it.name).signal } ?: 0.0) * W_TONE +
            (trigger?.let { triggers.get(it.name).signal } ?: 0.0) * W_TRIGGER
    }

    fun dominantCycleTrigger(activeTriggers: Set<CycleTrigger>): CycleTrigger? =
        activeTriggers.maxWithOrNull(
            compareBy<CycleTrigger> { triggers.get(it.name).signal }.thenByDescending { it.ordinal },
        )

    fun summarize(): LearningSummary =
        if (totalSignals < MIN_SUMMARY_SIGNALS) LearningSummary(totalSignals, null, null, null)
        else LearningSummary(totalSignals, axes.top(LifeAxis.entries), forms.top(CopySpeechForm.entries), triggers.top(CycleTrigger.entries))

    companion object {
        val EMPTY = CopyLearningProfile()
        const val MIN_SUMMARY_SIGNALS = 5
        internal const val MAX_SIGNALS = 9_999
        internal const val TAROT_CAPACITY = 16
        private const val DETAIL_AMPLIFY = 0.6; private const val VERDICT_WEIGHT = 0.8
        private const val CALIBRATION_WEIGHT = 0.5; private const val WEAK_WEIGHT = 0.35
        private const val TAROT_FACTOR = 0.5; private const val CYCLE_PCT_BAND = 30
        private const val W_AXIS = 1.0; private const val W_FORM = 0.8
        private const val W_TONE = 0.6; private const val W_TRIGGER = 1.0
        internal fun sanitize(key: String): String =
            key.lowercase().filter { it.isLetterOrDigit() && it.code < 128 || it == '_' }.take(24).ifEmpty { "x" }
    }
}

/** Deterministic `L2|weak|total|axes|forms|tones|triggers|tarot|shift` codec with `L1` migration. */
object CopyLearningCodec {
    const val MAX_BYTES = 4096
    private const val HEADER_V2 = "L2"; private const val HEADER_V1 = "L1"
    private val VALID_AXES = LifeAxis.entries.map { it.name }.toSet()
    private val VALID_FORMS = CopySpeechForm.entries.map { it.name }.toSet()
    private val VALID_TONES = ToneRegister.entries.map { it.name }.toSet()
    private val VALID_TRIGGERS = CycleTrigger.entries.map { it.name }.toSet()

    fun encode(profile: CopyLearningProfile): String {
        val banks = listOf(profile.axes, profile.forms, profile.tones, profile.triggers, profile.tarot)
        val raw = listOf(HEADER_V2, profile.lastWeakPositiveDay, profile.totalSignals).joinToString("|") +
            "|" + banks.joinToString("|") { encodeBank(it) } +
            "|" + ShiftAwareLearning.encode(profile.shiftState)
        return if (raw.toByteArray(Charsets.UTF_8).size < MAX_BYTES) raw else encode(CopyLearningProfile.EMPTY)
    }

    fun decode(raw: String?): CopyLearningProfile {
        if (raw.isNullOrBlank()) return CopyLearningProfile.EMPTY
        return try {
            val parts = raw.trim().split("|")
            val isV2 = parts.size == 9 && parts[0] == HEADER_V2
            val isV1 = parts.size == 8 && parts[0] == HEADER_V1
            if (!isV2 && !isV1) return CopyLearningProfile.EMPTY
            val axes = decodeBank(parts[3], VALID_AXES, Int.MAX_VALUE)
            val forms = decodeBank(parts[4], VALID_FORMS, Int.MAX_VALUE)
            val tones = decodeBank(parts[5], VALID_TONES, Int.MAX_VALUE)
            val triggers = decodeBank(parts[6], VALID_TRIGGERS, Int.MAX_VALUE)
            val tarot = decodeBank(parts[7], null, CopyLearningProfile.TAROT_CAPACITY)
            val lastDay = maxOf(axes.day, forms.day, tones.day, triggers.day, tarot.day)
            val shift = if (isV2) ShiftAwareLearning.decode(parts[8], VALID_AXES) else ShiftState(lastActiveDay = lastDay)
            CopyLearningProfile(
                axes = axes, forms = forms, tones = tones, triggers = triggers, tarot = tarot,
                lastWeakPositiveDay = parts[1].toInt(),
                totalSignals = parts[2].toInt().coerceIn(0, CopyLearningProfile.MAX_SIGNALS),
                shiftState = shift,
            )
        } catch (_: NumberFormatException) {
            CopyLearningProfile.EMPTY
        }
    }

    private fun milli(v: Double): Long = Math.round(v * 1000.0)
    private fun encodeBank(bank: LearningBank): String =
        bank.day.toString() + "~" + bank.cells.entries.sortedBy { it.key }.joinToString(",") {
            "${it.key}=${milli(it.value.alpha)}/${milli(it.value.beta)}"
        }

    private fun decodeBank(raw: String, validKeys: Set<String>?, capacity: Int): LearningBank {
        val sep = raw.indexOf('~')
        if (sep < 0) return LearningBank()
        val day = raw.substring(0, sep).toInt()
        val cells = LinkedHashMap<String, BetaCount>()
        for (token in raw.substring(sep + 1).split(",")) {
            val eq = token.indexOf('='); val slash = token.indexOf('/')
            if (eq <= 0 || slash < eq) continue
            val key = token.substring(0, eq)
            val valid = if (validKeys != null) key in validKeys else key.length <= 26 && key.all { it.isLetterOrDigit() || it == '_' }
            val a = token.substring(eq + 1, slash).toLongOrNull()
            val b = token.substring(slash + 1).toLongOrNull()
            if (!valid || a == null || b == null || cells.size >= capacity) continue
            cells[key] = BetaCount(clampMilli(a), clampMilli(b))
        }
        return LearningBank(day, cells)
    }

    private fun clampMilli(v: Long): Double =
        max(1000L, minOf(v, (BetaCount.MAX_COUNT * 1000.0).toLong())) / 1000.0
}
