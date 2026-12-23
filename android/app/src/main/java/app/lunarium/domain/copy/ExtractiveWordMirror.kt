package app.lunarium.domain.copy

/** One recurring word or 2-word phrase quoted verbatim to prevent declension errors. */
data class MirrorSnippet(
    val raw: String,
    val quoted: String,
    val count: Int,
)

/**
 * Pure-Kotlin extractive mirror: surfaces recurring anchor words (`>= 4` chars) and frequent
 * 2-word phrases from user notes strictly inside quotes (`«...»` for RU, `"..."` for EN).
 */
object ExtractiveWordMirror {
    private const val MIN_WORD_LEN = 4
    private const val MIN_BIGRAM_PART_LEN = 3
    private val WORD_REGEX = Regex("[а-яёa-z]+")

    private val RU_STOP_WORDS = setOf(
        "быть", "было", "была", "были", "будет", "буду", "будем", "очень", "просто", "только",
        "сегодня", "вчера", "завтра", "потом", "после", "перед", "между", "через", "около",
        "меня", "тебя", "себя", "него", "нее", "них", "нами", "вами", "свой", "своя",
        "свое", "свои", "наш", "наша", "наше", "наши", "ваш", "ваша", "ваше", "ваши", "этот",
        "эта", "это", "эти", "этого", "этой", "этом", "того", "той", "том", "все", "всего",
        "всем", "всех", "как", "что", "чтобы", "если", "когда", "куда", "откуда", "почему",
        "зачем", "где", "здесь", "там", "тут", "уже", "еще", "даже", "тоже", "также", "либо",
        "или", "хотя", "пока", "ведь", "может", "нужно", "надо", "можно", "нельзя", "хочется",
        "кажется", "вроде", "почти", "совсем", "всегда", "никогда", "иногда", "часто", "мало",
        "много", "больше", "меньше", "снова", "опять", "сразу", "вдруг", "про", "при", "для",
        "под", "над", "без", "чтоб", "лишь", "чуть", "нибудь", "какой", "какая", "какое",
        "какие", "который", "которая", "которое", "которые", "сам", "сама", "само", "сами",
        "один", "одна", "одно", "одни", "день", "дня", "дней", "раз", "раза", "мне", "мной",
        "есть", "нет", "был", "так", "вот", "кто", "чем", "тем", "этих", "этим",
    )

    private val EN_STOP_WORDS = setOf(
        "the", "and", "for", "that", "this", "with", "from", "your", "have", "been", "were",
        "what", "when", "where", "which", "will", "would", "could", "should", "about", "there",
        "their", "they", "them", "then", "than", "into", "over", "under", "again", "after",
        "before", "just", "very", "also", "more", "most", "some", "such", "only", "even",
        "still", "back", "much", "many", "like", "make", "made", "feel", "felt", "feels",
        "today", "yesterday", "tomorrow", "always", "never", "sometimes", "really", "little",
        "because", "while", "being", "going", "need", "want", "know", "think", "time", "days",
        "things", "thing", "something", "nothing", "everything", "myself", "yourself", "ours",
    )

    fun extractTopMirrors(
        notes: List<String>,
        maxCount: Int = 3,
        minOccurrences: Int = 2,
        isRu: Boolean = true,
    ): List<MirrorSnippet> {
        if (maxCount <= 0 || minOccurrences <= 0 || notes.isEmpty()) return emptyList()
        val stops = if (isRu) RU_STOP_WORDS else EN_STOP_WORDS
        val singleGroups = LinkedHashMap<String, MutableMap<String, Int>>()
        val bigramGroups = LinkedHashMap<String, MutableMap<String, Int>>()
        val bigramStems = LinkedHashMap<String, Pair<String, String>>()

        for (note in notes) {
            if (note.isBlank()) continue
            val normalized = note.lowercase().replace('ё', 'е')
            val tokens = WORD_REGEX.findAll(normalized).map { it.value }.toList()
            for (i in tokens.indices) {
                val word = tokens[i]
                if (word.length >= MIN_WORD_LEN && word !in stops) {
                    val key = if (isRu) RuNoteSemanticAnalyzer.stemRu(word) else word
                    val forms = singleGroups.getOrPut(key) { LinkedHashMap() }
                    forms[word] = (forms[word] ?: 0) + 1
                }
                val next = tokens.getOrNull(i + 1) ?: continue
                if (isGoodBigram(word, next, stops)) {
                    val k1 = if (isRu) RuNoteSemanticAnalyzer.stemRu(word) else word
                    val k2 = if (isRu) RuNoteSemanticAnalyzer.stemRu(next) else next
                    val bKey = "$k1 $k2"
                    val phrase = "$word $next"
                    val forms = bigramGroups.getOrPut(bKey) { LinkedHashMap() }
                    forms[phrase] = (forms[phrase] ?: 0) + 1
                    bigramStems.putIfAbsent(bKey, k1 to k2)
                }
            }
        }

        val rankedBigrams = bigramGroups.entries
            .mapNotNull { (key, forms) ->
                val count = forms.values.sum()
                if (count < minOccurrences) return@mapNotNull null
                val raw = forms.maxByOrNull { it.value }?.key ?: return@mapNotNull null
                Triple(key, raw, count)
            }
            .sortedWith(compareByDescending<Triple<String, String, Int>> { it.third }.thenByDescending { it.second.length })

        val chosen = ArrayList<MirrorSnippet>(maxCount)
        val coveredStems = HashSet<String>()

        for ((key, raw, count) in rankedBigrams) {
            if (chosen.size >= maxCount) break
            chosen += MirrorSnippet(raw = raw, quoted = wrapQuotes(raw, isRu), count = count)
            bigramStems[key]?.let { (s1, s2) ->
                coveredStems += s1
                coveredStems += s2
            }
        }

        val rankedSingles = singleGroups.entries
            .filter { it.key !in coveredStems }
            .mapNotNull { (_, forms) ->
                val count = forms.values.sum()
                if (count < minOccurrences) return@mapNotNull null
                val raw = forms.maxByOrNull { it.value }?.key ?: return@mapNotNull null
                raw to count
            }
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenByDescending { it.first.length })

        for ((raw, count) in rankedSingles) {
            if (chosen.size >= maxCount) break
            chosen += MirrorSnippet(raw = raw, quoted = wrapQuotes(raw, isRu), count = count)
        }
        return chosen
    }

    /** Formats a short, declension-safe mirror sentence without «Вы/Ваш» or gendered pronouns. */
    fun formatMirrorLine(snippets: List<MirrorSnippet>, isRu: Boolean): String? {
        if (snippets.isEmpty()) return null
        val q = snippets.map { it.quoted }
        return if (isRu) {
            when (q.size) {
                1 -> "В ваших записях повторяется ${q[0]}."
                2 -> "В ваших записях чаще всего звучат ${q[0]} и ${q[1]}."
                else -> "В ваших записях повторяются ${q[0]}, ${q[1]} и ${q[2]}."
            }
        } else {
            when (q.size) {
                1 -> "Your notes keep returning to ${q[0]}."
                2 -> "Your notes keep returning to ${q[0]} and ${q[1]}."
                else -> "Your notes return to ${q[0]}, ${q[1]}, and ${q[2]}."
            }
        }
    }

    private fun isGoodBigram(w1: String, w2: String, stops: Set<String>): Boolean {
        if (w1.length < MIN_BIGRAM_PART_LEN || w2.length < MIN_BIGRAM_PART_LEN) return false
        if (w1.length < MIN_WORD_LEN && w2.length < MIN_WORD_LEN) return false
        return w1 !in stops && w2 !in stops && w1 != w2
    }

    private fun wrapQuotes(raw: String, isRu: Boolean): String =
        if (isRu) "«$raw»" else "\"$raw\""
}
