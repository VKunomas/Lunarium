package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.LunarTarotAntiRepeatDirector
import app.lunarium.domain.astronomy.LunarTarotCrossMethodology
import app.lunarium.domain.astronomy.TarotElement
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.domain.astronomy.TarotSpreadReading
import app.lunarium.domain.astronomy.analyzeSpreadDynamics
import app.lunarium.domain.copy.CopyHash
import app.lunarium.domain.copy.CopyMood
import app.lunarium.domain.copy.CopySelector
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopyTags

/**
 * Directed spread synthesis text paired with the concrete variant IDs chosen
 * by [LunarTarotAntiRepeatDirector] for rolling anti-repeat persistence and exact replay.
 */
data class TarotDirectedSpreadText(
    val text: String,
    val usedVariantIds: List<String>,
)

/**
 * Bilingual RU+EN Level-2 director wiring for the 4-card Small Cross,
 * Elemental Dignities / Trajectory Arc notes on 3-card spreads,
 * daily refraction picking, and compact PNG export text.
 */
internal object LunarTarotCrossCopy {
    const val MAX_COMPACT_EXPORT_CHARS = 420
    const val MAX_COMPACT_QUESTION_CHARS = 80
    private val WORD_REGEX = Regex("\\p{L}+")

    internal class BlockPicker(
        private val seed: Long,
        private val initialRecent: Set<String>,
        private val mood: CopyMood = CopyMood.CALM,
        private val replayIds: Set<String> = emptySet(),
        private val position: Long = 0L,
    ) {
        private val chosenIds = mutableListOf<String>()
        private val usedOpeners = mutableSetOf<String>()
        private var lastForm: CopySpeechForm? = null

        fun pick(blockKey: String, variants: List<TarotCopyVariant>): String {
            require(variants.isNotEmpty()) { "variants must not be empty for block '$blockKey'" }
            if (replayIds.isNotEmpty()) {
                variants.firstOrNull { it.id in replayIds }?.let { replayed ->
                    record(replayed)
                    return replayed.text
                }
            }
            val avoid = lastForm?.let { setOf(it) } ?: emptySet()
            val recent = initialRecent + chosenIds
            val blockSeed = CopyHash.combine(seed, CopyHash.fnv1a64(blockKey))
            val hasMoodAndOpener = variants.any { it.tags.allowedIn(mood) && openerAllowed(it.text) }
            val chosenIdx = CopySelector.select(
                candidates = variants,
                idOf = { it.id },
                formOf = { it.form },
                allowed = { v -> if (hasMoodAndOpener) v.tags.allowedIn(mood) && openerAllowed(v.text) else v.tags.allowedIn(mood) },
                seed = blockSeed,
                position = position,
                recentIds = recent,
                avoidForms = avoid,
            )
            return variants[chosenIdx].also(::record).text
        }

        fun usedIds(): List<String> = chosenIds.toList()

        private fun openerAllowed(text: String): Boolean {
            val key = openerKey(text)
            return key.isEmpty() || key !in usedOpeners
        }

        private fun record(variant: TarotCopyVariant) {
            chosenIds += variant.id
            lastForm = variant.form
            openerKey(variant.text).takeIf { it.isNotEmpty() }?.let { usedOpeners += it }
        }
    }

    internal fun openerKey(text: String): String =
        WORD_REGEX.findAll(text.lowercase()).take(2).joinToString(" ") { it.value }

    internal fun pickDailyDirected(
        blockKey: String,
        variants: List<TarotCopyVariant>,
        personSeed: Long,
        localEpochDay: Int,
        arcanaIndex: Int,
        isTurned: Boolean = false,
        recentIds: Set<String> = emptySet(),
        position: Long = 0L,
        replayIds: Set<String> = emptySet(),
        mood: CopyMood = CopyMood(LunarTarotAntiRepeatDirector.isCrisisArcana(arcanaIndex), false),
    ): TarotDirectedSpreadText {
        val seed = LunarTarotAntiRepeatDirector.computeDailySeed(personSeed, localEpochDay, arcanaIndex, isTurned)
        val picker = BlockPicker(seed, recentIds, mood, replayIds, position)
        return TarotDirectedSpreadText(picker.pick(blockKey, variants), picker.usedIds())
    }

    @Deprecated("Use pickDailyDirected with personSeed and localEpochDay.")
    internal fun pickDaily(
        blockKey: String,
        variants: List<TarotCopyVariant>,
        birthDayIndex: Int,
        localDayIndex: Int,
        arcanaIndex: Int,
    ): String {
        val seed = LunarTarotAntiRepeatDirector.computeDailySeed(birthDayIndex, localDayIndex, arcanaIndex)
        val mood = CopyMood(LunarTarotAntiRepeatDirector.isCrisisArcana(arcanaIndex), false)
        return BlockPicker(seed, emptySet(), mood).pick(blockKey, variants)
    }

    fun smallCrossDirected(
        reading: TarotSpreadReading,
        lang: AppLanguage,
        personSeed: Long,
        localEpochDay: Int,
        position: Long = 0L,
        recentIds: Set<String> = emptySet(),
        replayIds: Set<String> = emptySet(),
    ): TarotDirectedSpreadText {
        val seed = LunarTarotAntiRepeatDirector.computeSpreadSeed(reading, personSeed, localEpochDay)
        val picker = BlockPicker(seed, recentIds, LunarTarotCrossMethodology.moodOf(reading), replayIds, position)
        return buildSmallCross(reading, lang, picker)
    }

    @Deprecated("Use smallCrossDirected with personSeed and localEpochDay.")
    fun smallCrossDirected(
        reading: TarotSpreadReading,
        lang: AppLanguage,
        birthDayIndex: Int = 0,
        sequenceIndex: Int = 0,
        recentIds: Set<String> = emptySet(),
    ): TarotDirectedSpreadText {
        val seed = LunarTarotAntiRepeatDirector.computeSpreadSeed(reading, birthDayIndex, sequenceIndex)
        val picker = BlockPicker(seed, recentIds, LunarTarotCrossMethodology.moodOf(reading))
        return buildSmallCross(reading, lang, picker)
    }

    private fun buildSmallCross(reading: TarotSpreadReading, lang: AppLanguage, picker: BlockPicker): TarotDirectedSpreadText {
        val ru = lang == AppLanguage.RU
        val parts = mutableListOf(crossLead(reading, lang, includeMeta = true, includeQuestion = true))
        val dynamics = analyzeSpreadDynamics(reading)
        if (dynamics != null) {
            parts += picker.pick("cross_dignity", if (ru) LunarTarotSynthesisPoolsRuA.dignityCross(dynamics) else LunarTarotSynthesisPoolsEnA.dignityCross(dynamics))
            parts += picker.pick("cross_trajectory", if (ru) LunarTarotSynthesisPoolsRuA.trajectoryCross(dynamics.trajectory) else LunarTarotSynthesisPoolsEnA.trajectoryCross(dynamics.trajectory))
            parts += picker.pick("cross_modifiability", if (ru) LunarTarotSynthesisPoolsRuA.modifiabilityCross(dynamics) else LunarTarotSynthesisPoolsEnA.modifiabilityCross(dynamics))
        }
        parts += picker.pick("cross_style", if (ru) LunarTarotSynthesisPoolsRuB.styleCrossVariants(reading.readingStyle) else LunarTarotSynthesisPoolsEnB.styleCrossVariants(reading.readingStyle))
        reading.calibrationState?.let { parts += picker.pick("state_note", stateNoteVariants(it, lang)) }
        parts += picker.pick("cross_voice", if (ru) LunarTarotSynthesisPoolsRuB.voiceClosingCrossVariants(reading.voice) else LunarTarotSynthesisPoolsEnB.voiceClosingCrossVariants(reading.voice))
        return TarotDirectedSpreadText(parts.joinToString(" "), picker.usedIds())
    }

    fun compactCrossText(
        reading: TarotSpreadReading,
        lang: AppLanguage,
        usedVariantIds: List<String>,
        question: String? = reading.question,
    ): String {
        val ru = lang == AppLanguage.RU
        val picker = BlockPicker(
            seed = LunarTarotAntiRepeatDirector.computeSpreadSeed(reading, 0L, 0),
            initialRecent = emptySet(),
            mood = LunarTarotCrossMethodology.moodOf(reading),
            replayIds = usedVariantIds.toSet(),
        )
        val parts = mutableListOf(crossLead(reading, lang, includeMeta = false, includeQuestion = false))
        analyzeSpreadDynamics(reading)?.let { d ->
            parts += picker.pick("cross_trajectory", if (ru) LunarTarotSynthesisPoolsRuA.trajectoryCross(d.trajectory) else LunarTarotSynthesisPoolsEnA.trajectoryCross(d.trajectory))
            parts += picker.pick("cross_modifiability", if (ru) LunarTarotSynthesisPoolsRuA.modifiabilityCross(d) else LunarTarotSynthesisPoolsEnA.modifiabilityCross(d))
        }
        parts += picker.pick("cross_voice", if (ru) LunarTarotSynthesisPoolsRuB.voiceClosingCrossVariants(reading.voice) else LunarTarotSynthesisPoolsEnB.voiceClosingCrossVariants(reading.voice))
        return assembleCompact(question, parts.joinToString(" "))
    }

    fun compactThreeCardText(
        reading: TarotSpreadReading,
        lang: AppLanguage,
        leadSlotList: String,
        usedVariantIds: List<String>,
        question: String? = reading.question,
    ): String {
        val ru = lang == AppLanguage.RU
        val picker = BlockPicker(
            seed = LunarTarotAntiRepeatDirector.computeSpreadSeed(reading, 0L, 0),
            initialRecent = emptySet(),
            mood = LunarTarotCrossMethodology.moodOf(reading),
            replayIds = usedVariantIds.toSet(),
        )
        val parts = mutableListOf("$leadSlotList.")
        val dynamics = analyzeSpreadDynamics(reading)
        parts += if (dynamics != null) {
            picker.pick("spread_trajectory", if (ru) LunarTarotSynthesisPoolsRuA.trajectoryThreeCard(dynamics.trajectory) else LunarTarotSynthesisPoolsEnA.trajectoryThreeCard(dynamics.trajectory))
        } else {
            picker.pick("spread_pattern", if (ru) LunarTarotSynthesisPoolsRuB.patternVariants(reading.pattern) else LunarTarotSynthesisPoolsEnB.patternVariants(reading.pattern))
        }
        parts += picker.pick("spread_voice", if (ru) LunarTarotSynthesisPoolsRuB.voiceClosingSpreadVariants(reading.voice) else LunarTarotSynthesisPoolsEnB.voiceClosingSpreadVariants(reading.voice))
        return assembleCompact(question, parts.joinToString(" "))
    }

    fun threeCardDynamicsParts(reading: TarotSpreadReading, lang: AppLanguage, picker: BlockPicker): List<String> {
        val dynamics = analyzeSpreadDynamics(reading) ?: return emptyList()
        val ru = lang == AppLanguage.RU
        val axis = if (ru) threeCardAxisRu(reading.spreadKind) else threeCardAxisEn(reading.spreadKind)
        val dignity = picker.pick("spread_dignity", if (ru) LunarTarotSynthesisPoolsRuA.dignityThreeCard(dynamics, axis) else LunarTarotSynthesisPoolsEnA.dignityThreeCard(dynamics, axis))
        val trajectory = picker.pick("spread_trajectory", if (ru) LunarTarotSynthesisPoolsRuA.trajectoryThreeCard(dynamics.trajectory) else LunarTarotSynthesisPoolsEnA.trajectoryThreeCard(dynamics.trajectory))
        return listOf(dignity, trajectory)
    }

    internal fun stateNoteVariants(state: CalibrationStateTag, lang: AppLanguage): List<TarotCopyVariant> {
        val ru = lang == AppLanguage.RU
        val prefix = if (ru) "state_ru" else "state_en"
        val (suffix, form, text) = when (state) {
            CalibrationStateTag.ENERGIZED -> Triple("energized", CopySpeechForm.MICRO_ACTION,
                if (ru) "На подъёме направьте запал в один главный выбор." else "While energized, put that momentum into one main choice.")
            CalibrationStateTag.STEADY -> Triple("steady", CopySpeechForm.MICRO_ACTION,
                if (ru) "Пока фон ровный, закрепляйте начатое без лишней спешки." else "With things steady, reinforce what is already underway without rushing.")
            CalibrationStateTag.LOW_ENERGY -> Triple("low_energy", CopySpeechForm.MICRO_ACTION,
                if (ru) "При нехватке сил ограничьтесь самым посильным шагом." else "When energy runs low, keep to the single step you can genuinely carry.")
            CalibrationStateTag.STUCK -> Triple("stuck", CopySpeechForm.MICRO_ACTION,
                if (ru) "При застое начните с малого чернового действия." else "When stalled, break the freeze with one rough first action.")
            CalibrationStateTag.ANXIOUS -> Triple("anxious", CopySpeechForm.MICRO_ACTION,
                if (ru) "На фоне тревоги отделяйте твёрдые факты от домыслов." else "Amid anxiety, separate plain facts from worst-case assumptions.")
            CalibrationStateTag.CONFLICT -> Triple("conflict", CopySpeechForm.MICRO_ACTION,
                if (ru) "В разладе дайте эмоциям остыть до резких слов." else "In friction, let heated feelings cool before making sharp statements.")
            CalibrationStateTag.UNCERTAIN -> Triple("uncertain", CopySpeechForm.ANTI_ADVICE,
                if (ru) "Пока картина туманна, не спешите с необратимым решением." else "While the picture stays cloudy, hold off on any irreversible decision.")
        }
        return listOf(TarotCopyVariant("${prefix}_$suffix", CopyTags(form = form), text))
    }

    internal fun elementPhrase(reading: TarotSpreadReading, lang: AppLanguage): String {
        if (reading.mixedElements) return if (lang == AppLanguage.RU) "смешанные стихии" else "mixed elements"
        return if (lang == AppLanguage.RU) when (reading.dominantElement) {
            TarotElement.FIRE -> "стихия Огня"
            TarotElement.WATER -> "стихия Воды"
            TarotElement.AIR -> "стихия Воздуха"
            TarotElement.EARTH -> "стихия Земли"
        } else LunarTarotCopy.elementLabel(reading.dominantElement, AppLanguage.EN).lowercase()
    }

    internal fun waveParenLabel(reading: TarotSpreadReading, lang: AppLanguage): String {
        val slotKeys = reading.cards.mapTo(mutableSetOf()) { it.slotKey }
        val base = LunarTarotCopy.lunarWaveLabel(reading.lunarWave, lang).lowercase()
        return if (lang == AppLanguage.RU) when {
            reading.lunarWave == TarotLunarWave.WAXING_BUILDING && "threshold_growth" in slotKeys -> "прибывающая Луна"
            reading.lunarWave == TarotLunarWave.WANING_RELEASE && "threshold_release" in slotKeys -> "убывающая Луна"
            reading.lunarWave == TarotLunarWave.NEW_SEEDING && "threshold_seed" in slotKeys -> "новолуние"
            else -> base
        } else when {
            reading.lunarWave == TarotLunarWave.NEW_SEEDING && "threshold_seed" in slotKeys -> "new moon"
            else -> base
        }
    }

    internal fun appendLeadMeta(lead: String, meta: String, lang: AppLanguage): String {
        val turnedMarker = if (lang == AppLanguage.RU) " (обр.)" else " (turned)"
        val clean = lead.trimEnd()
        return if (clean.endsWith(turnedMarker)) {
            val inner = if (lang == AppLanguage.RU) "обр.; $meta" else "turned; $meta"
            "${clean.removeSuffix(turnedMarker)} ($inner)."
        } else "$clean ($meta)."
    }

    private fun cardLabel(reading: TarotSpreadReading, idx: Int, lang: AppLanguage): String {
        val drawn = reading.cards[idx]
        val title = LunarTarotCopy.arcana(drawn.arcanaIndex, lang).title
        return if (lang == AppLanguage.RU) "«$title»${if (drawn.isTurned) " (обр.)" else ""}"
        else "$title${if (drawn.isTurned) " (turned)" else ""}"
    }

    private fun crossLead(reading: TarotSpreadReading, lang: AppLanguage, includeMeta: Boolean, includeQuestion: Boolean): String {
        val q = if (includeQuestion) reading.question.trim().takeIf { it.isNotEmpty() }?.let {
            if (lang == AppLanguage.RU) "На вопрос «$it»: " else "On \"$it\": "
        }.orEmpty() else ""
        val items = reading.cards.indices.joinToString("; ") {
            "${LunarTarotCopy.slotLabel(reading.cards[it].slotKey, lang)} — ${cardLabel(reading, it, lang)}"
        }
        val lead = "$q$items"
        return if (includeMeta) appendLeadMeta(lead, "${waveParenLabel(reading, lang)}, ${elementPhrase(reading, lang)}", lang) else "$lead."
    }

    private fun assembleCompact(question: String?, body: String): String {
        val cleanQ = question?.trim().orEmpty()
        val qLine = if (cleanQ.isNotEmpty()) truncateWithEllipsis(cleanQ, MAX_COMPACT_QUESTION_CHARS) else ""
        val combined = if (qLine.isNotEmpty()) "$qLine\n$body" else body
        if (combined.length <= MAX_COMPACT_EXPORT_CHARS) return combined
        if (qLine.isNotEmpty()) {
            val budgetForQ = MAX_COMPACT_EXPORT_CHARS - body.length - 1
            if (budgetForQ >= 12) return "${truncateWithEllipsis(cleanQ, budgetForQ)}\n$body"
        }
        return truncateWithEllipsis(combined, MAX_COMPACT_EXPORT_CHARS)
    }

    internal fun truncateWithEllipsis(text: String, maxChars: Int): String {
        if (maxChars <= 0) return ""
        if (text.length <= maxChars) return text
        if (maxChars == 1) return "…"
        val slice = text.substring(0, maxChars - 1)
        val lastSpace = slice.lastIndexOf(' ')
        val cut = if (lastSpace >= maxChars / 2) slice.substring(0, lastSpace) else slice
        return "${cut.trimEnd(' ', ',', ';', ':', '—', '-')}…"
    }

    private fun threeCardAxisRu(kind: TarotSpreadKind): String = when (kind) {
        TarotSpreadKind.FORK_IN_PATH -> "По стихиям (Путь А и Путь Б)"
        TarotSpreadKind.DIALOGUE_BOUNDARIES -> "По стихиям (ваша сторона и другая сторона)"
        else -> "По стихиям (ось расклада)"
    }

    private fun threeCardAxisEn(kind: TarotSpreadKind): String = when (kind) {
        TarotSpreadKind.FORK_IN_PATH -> "By element (Path A vs Path B)"
        TarotSpreadKind.DIALOGUE_BOUNDARIES -> "By element (your side vs the other side)"
        else -> "By element (axis of the spread)"
    }
}
