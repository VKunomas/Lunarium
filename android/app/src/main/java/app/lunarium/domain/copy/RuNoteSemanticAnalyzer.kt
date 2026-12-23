package app.lunarium.domain.copy

/** Aggregated semantic profile extracted deterministically from user notes. */
data class NoteSemanticSummary(
    val axisScores: Map<LifeAxis, Double>,
    val stateScores: Map<NoteEmotionalState, Double>,
    val dominantAxis: LifeAxis?,
    val dominantState: NoteEmotionalState?,
    val shouldSoftenVoice: Boolean,
    val analyzedNotesCount: Int,
) {
    companion object {
        val EMPTY = NoteSemanticSummary(
            axisScores = emptyMap(),
            stateScores = emptyMap(),
            dominantAxis = null,
            dominantState = null,
            shouldSoftenVoice = false,
            analyzedNotesCount = 0,
        )
    }
}

/**
 * Pure-Kotlin deterministic Russian stemmer and note semantic analyzer.
 * Maps journal and Tarot notes onto the 6 [LifeAxis] domains and 5 [NoteEmotionalState] categories
 * and decides when copy tone should soften (`FATIGUE` or `ANXIETY` present/dominant).
 */
object RuNoteSemanticAnalyzer {
    private const val SOFTEN_THRESHOLD = 1.5
    private const val MIN_STEM_LENGTH = 3
    private val WORD_REGEX = Regex("[а-яёa-z]+")
    private val NEGATION_WORDS = setOf("не", "ни", "без")

    private val RU_SUFFIXES = listOf(
        "иями", "ями", "ами", "ого", "его", "ому", "ему", "ими", "ыми",
        "ение", "ание", "ость", "еств", "оват", "еват", "ация", "иция",
        "ую", "юю", "ая", "яя", "ое", "ее", "ие", "ые", "ый", "ий", "ой",
        "ом", "ем", "ам", "ям", "ах", "ях", "ов", "ев", "ей", "ых", "их",
        "ть", "ти", "ся", "сь", "ил", "ал", "ел", "ол", "ул", "ют", "ут",
        "ят", "ат", "ет", "ит", "ешь", "ишь", "ем", "им", "ете", "ите",
        "ой", "ей", "а", "я", "о", "е", "и", "ы", "у", "ю", "ь",
    )

    private val AXIS_LOOKUP: List<Pair<String, LifeAxis>> = RuNoteLexicon.axisRoots.entries
        .flatMap { (axis, stems) -> stems.map { it to axis } }
        .sortedByDescending { it.first.length }

    private val STATE_LOOKUP: List<Pair<String, NoteEmotionalState>> = RuNoteLexicon.stateRoots.entries
        .flatMap { (state, stems) -> stems.map { it to state } }
        .sortedByDescending { it.first.length }

    fun normalizeRu(text: String): String = text.lowercase().replace('ё', 'е')

    fun tokenize(text: String): List<String> =
        WORD_REGEX.findAll(normalizeRu(text)).map { it.value }.filter { it.length >= 2 }.toList()

    /** Deterministic suffix stripper preserving at least [MIN_STEM_LENGTH] chars. */
    fun stemRu(word: String): String {
        val clean = normalizeRu(word).trim()
        if (clean.length <= MIN_STEM_LENGTH) return clean
        for (suffix in RU_SUFFIXES) {
            if (clean.endsWith(suffix) && clean.length - suffix.length >= MIN_STEM_LENGTH) {
                return clean.dropLast(suffix.length)
            }
        }
        return clean
    }

    fun analyzeSingleNote(note: String): NoteSemanticSummary = analyzeNotes(listOf(note))

    fun analyzeNotes(notes: List<String>): NoteSemanticSummary {
        val cleanNotes = notes.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanNotes.isEmpty()) return NoteSemanticSummary.EMPTY

        val axisScores = LinkedHashMap<LifeAxis, Double>()
        val stateScores = LinkedHashMap<NoteEmotionalState, Double>()
        val lastIdx = (cleanNotes.size - 1).coerceAtLeast(1)

        cleanNotes.forEachIndexed { idx, note ->
            val recencyWeight = if (cleanNotes.size == 1) 1.0 else 1.0 + 0.25 * (idx.toDouble() / lastIdx)
            val tokens = tokenize(note)
            for (i in tokens.indices) {
                val tok = tokens[i]
                val stem = stemRu(tok)
                val prev = tokens.getOrNull(i - 1)
                val negated = prev != null && prev in NEGATION_WORDS

                if (prev == "нет" && RuNoteLexicon.exhaustionAfterNo.any { tok.startsWith(it) || stem.startsWith(it) }) {
                    stateScores.addScore(NoteEmotionalState.FATIGUE, 1.5 * recencyWeight)
                    continue
                }
                if (negated && (tok.startsWith("спл") || tok.startsWith("высп") || tok.startsWith("отдох") || tok.startsWith("усну"))) {
                    stateScores.addScore(NoteEmotionalState.FATIGUE, 1.2 * recencyWeight)
                    continue
                }

                matchAxis(tok, stem)?.let { axis ->
                    axisScores.addScore(axis, (if (negated) 0.5 else 1.0) * recencyWeight)
                }

                matchState(tok, stem)?.let { state ->
                    if (!negated) {
                        stateScores.addScore(state, 1.0 * recencyWeight)
                    } else if (state == NoteEmotionalState.CLARITY || state == NoteEmotionalState.UPLIFT_BOUNDARIES) {
                        stateScores.addScore(NoteEmotionalState.TENSION, 0.7 * recencyWeight)
                    }
                }
            }
        }

        val dominantAxis = axisScores.entries
            .filter { it.value > 0.0 }
            .maxWithOrNull(compareBy<Map.Entry<LifeAxis, Double>> { it.value }.thenByDescending { it.key.ordinal })
            ?.key
        val dominantState = stateScores.entries
            .filter { it.value > 0.0 }
            .maxWithOrNull(compareBy<Map.Entry<NoteEmotionalState, Double>> { it.value }.thenByDescending { it.key.ordinal })
            ?.key

        val softLoad = (stateScores[NoteEmotionalState.FATIGUE] ?: 0.0) +
            (stateScores[NoteEmotionalState.ANXIETY] ?: 0.0)
        val calmLoad = (stateScores[NoteEmotionalState.CLARITY] ?: 0.0) +
            (stateScores[NoteEmotionalState.UPLIFT_BOUNDARIES] ?: 0.0)
        val soften = dominantState == NoteEmotionalState.FATIGUE ||
            dominantState == NoteEmotionalState.ANXIETY ||
            (softLoad >= SOFTEN_THRESHOLD && softLoad >= calmLoad)

        return NoteSemanticSummary(
            axisScores = axisScores.toMap(),
            stateScores = stateScores.toMap(),
            dominantAxis = dominantAxis,
            dominantState = dominantState,
            shouldSoftenVoice = soften,
            analyzedNotesCount = cleanNotes.size,
        )
    }

    private fun matchAxis(token: String, stem: String): LifeAxis? =
        AXIS_LOOKUP.firstOrNull { (root, _) -> token.startsWith(root) || stem.startsWith(root) }?.second

    private fun matchState(token: String, stem: String): NoteEmotionalState? =
        STATE_LOOKUP.firstOrNull { (root, _) -> token.startsWith(root) || stem.startsWith(root) }?.second

    private fun <K> MutableMap<K, Double>.addScore(key: K, delta: Double) {
        this[key] = (this[key] ?: 0.0) + delta
    }
}
