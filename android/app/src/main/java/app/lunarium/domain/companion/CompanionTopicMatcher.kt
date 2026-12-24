package app.lunarium.domain.companion

/**
 * Pure-Kotlin local lexical matcher (RU + EN) for Companion free-text replies, safe excerpt
 * sanitizer, and episodic recall scorer. Zero network calls, honest [CompanionTopicKind.UNKNOWN]
 * fallback when nothing matches cleanly.
 */
object CompanionTopicMatcher {
    const val MAX_EXCERPT_CHARS = 42
    private const val MIN_EXCERPT_CHARS = 2
    private val CONTROL_CHARS = Regex("[\\p{Cntrl}]+")
    private val QUOTE_CHARS = Regex("[«»\"'“”„`]+")
    private val MULTI_SPACE = Regex("\\s+")
    private val WORD_SPLIT = Regex("[^\\p{L}\\p{N}]+")

    private val TOPIC_STEMS: Map<CompanionTopicKind, List<String>> = linkedMapOf(
        CompanionTopicKind.NEED_SILENCE to listOf(
            "тишин", "помолча", "отстань", "не хочу говор", "уединени", "поко", "сам с собой", "одна", "один побы",
            "silence", "quiet", "mute", "alone", "no talk", "space", "stillness", "hush", "leave me",
        ),
        CompanionTopicKind.HEAVY_TALK to listOf(
            "разговор", "поссор", "конфликт", "обид", "спор", "крик", "руган", "непоним", "выясн", "переговор", "ссор", "злюсь", "злость", "раздраж",
            "argument", "argue", "fight", "conflict", "heavy talk", "tense talk", "disagree", "upset with", "hurt by", "angry", "annoyed", "clash",
        ),
        CompanionTopicKind.UNFINISHED_TASKS to listOf(
            "недодела", "не успе", "хвост", "дел ", "дела ", "задач", "отчет", "отчёт", "проект", "работ", "аврал", "список", "срочн", "перенос", "осталос",
            "unfinished", "backlog", "pending", "deadline", "tasks", "task", "work", "behind", "errand", "chore", "incomplete", "overdue", "todo", "to-do",
        ),
        CompanionTopicKind.LOW_ENERGY to listOf(
            "устал", "нет сил", "мало сил", "выжат", "вял", "сонн", "недосып", "выгор", "тяжел", "тяжёл", "разбит", "обесточ", "хочу спат", "слабост",
            "tired", "exhaust", "drained", "low energy", "sleepy", "fatigue", "worn out", "heavy", "burned", "burnt", "sluggish", "no energy", "weak",
        ),
        CompanionTopicKind.RACING_MIND to listOf(
            "мысл", "крутит", "крутят", "не могу уснут", "тревог", "тревож", "пережива", "сует", "голова кип", "шум в гол", "беспоко", "накруч", "нерв", "паник",
            "racing", "overthink", "anxious", "anxiety", "worry", "worried", "looping", "noisy mind", "restless", "stressed", "spinning", "mind won't",
        ),
        CompanionTopicKind.HARD_CHOICE to listOf(
            "выбор", "решен", "решит", "сомне", "колебл", "не знаю как", "развилка", "дилемм", "уйти или", "остаться", "думаю стоит", "как поступ",
            "choice", "decide", "decision", "dilemma", "unsure", "torn", "uncertain", "crossroad", "stuck between", "hesitat", "whether to",
        ),
        CompanionTopicKind.UNEXPECTED_LIFT to listOf(
            "вдруг лег", "подъем", "подъём", "вдохнов", "радост", "получилос", "удал", "отпустил", "легче стал", "прилив", "бодр", "приятн сюрп", "классно", "здорово", "счаст",
            "lift", "surge", "excited", "inspired", "better than", "relief", "relieved", "energized", "joy", "proud", "clicked", "great day", "lighter", "unexpectedly good",
        ),
        CompanionTopicKind.SOCIAL_WARMTH to listOf(
            "друг", "друзь", "подруг", "встреч", "обнял", "обним", "семь", "близк", "поддерж", "тепло с", "посидел", "мама", "папа", "любим", "поболтал", "благодар",
            "friend", "family", "warmth", "hug", "loved", "support", "coffee with", "dinner with", "caught up", "kindness", "grateful", "mom", "dad", "partner", "talked with",
        ),
        CompanionTopicKind.QUIET_CALM to listOf(
            "спокой", "ровн", "ясно", "ясн", "тихо и", "хорошо", "уют", "мирн", "неплох", "норм", "стабиль", "дышит", "легко", "отдохн", "светло",
            "calm", "steady", "peace", "clear", "serene", "fine", "okay", "good", "grounded", "cozy", "chill", "relaxed", "still", "content",
        ),
        CompanionTopicKind.MIXED_WAVES to listOf(
            "качел", "по-разн", "всего понемн", "то так", "смешан", "волн", "наполов", "двояк", "непонят", "перепад", "противореч", "и хорошо и",
            "mixed", "up and down", "rollercoaster", "half and half", "all over", "bit of both", "unclear", "shifting", "waves", "conflicting", "strange day",
        ),
    )

    fun matchTopic(raw: String?): CompanionTopicKind {
        val cleaned = raw?.lowercase()?.replace('ё', 'е')?.trim().orEmpty()
        if (cleaned.length < MIN_EXCERPT_CHARS) return CompanionTopicKind.UNKNOWN
        val normalized = MULTI_SPACE.replace(CONTROL_CHARS.replace(cleaned, " "), " ")
        val words = WORD_SPLIT.split(normalized).filter { it.isNotEmpty() }
        if (words.isEmpty()) return CompanionTopicKind.UNKNOWN

        var bestTopic = CompanionTopicKind.UNKNOWN
        var bestScore = 0
        for ((topic, stems) in TOPIC_STEMS) {
            var score = 0
            for (stem in stems) {
                val needle = stem.replace('ё', 'е')
                if (needle.contains(' ')) {
                    if (normalized.contains(needle.trimEnd())) score += 3
                } else {
                    val matched = words.any { w -> w.startsWith(needle) }
                    if (matched) score += if (needle.length >= 6) 2 else 1
                }
            }
            if (score > bestScore) {
                bestScore = score
                bestTopic = topic
            }
        }
        return if (bestScore > 0) bestTopic else CompanionTopicKind.UNKNOWN
    }

    fun inferMoodForTopic(topic: CompanionTopicKind): CompanionMoodChip = when (topic) {
        CompanionTopicKind.QUIET_CALM,
        CompanionTopicKind.UNEXPECTED_LIFT,
        CompanionTopicKind.SOCIAL_WARMTH,
        -> CompanionMoodChip.CLEAR_CALM

        CompanionTopicKind.LOW_ENERGY -> CompanionMoodChip.LOW_ENERGY

        CompanionTopicKind.UNFINISHED_TASKS,
        CompanionTopicKind.HEAVY_TALK,
        CompanionTopicKind.RACING_MIND,
        CompanionTopicKind.HARD_CHOICE,
        CompanionTopicKind.MIXED_WAVES,
        -> CompanionMoodChip.BUSY_MIND

        CompanionTopicKind.NEED_SILENCE -> CompanionMoodChip.NEED_QUIET

        CompanionTopicKind.UNKNOWN -> CompanionMoodChip.CLEAR_CALM
    }

    fun sanitizeUserExcerpt(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val noCtrl = CONTROL_CHARS.replace(raw, " ")
        val noQuotes = QUOTE_CHARS.replace(noCtrl, "")
        val collapsed = MULTI_SPACE.replace(noQuotes, " ").trim().trim('.', ',', '!', '?', ';', ':')
        if (collapsed.length < MIN_EXCERPT_CHARS) return null
        if (collapsed.length <= MAX_EXCERPT_CHARS) return collapsed
        val slice = collapsed.substring(0, MAX_EXCERPT_CHARS)
        val lastSpace = slice.lastIndexOf(' ')
        val cut = if (lastSpace >= MAX_EXCERPT_CHARS / 2) slice.substring(0, lastSpace) else slice
        return cut.trimEnd(',', ';', ':', '-', '—', '.').takeIf { it.length >= MIN_EXCERPT_CHARS }
    }

    fun findBestRecallEpisode(
        episodes: List<CompanionEpisodeMemory>,
        todayEpochDay: Int,
        lunarPhaseBucket: Int,
        window: CompanionDayWindow,
        recentDialogueIds: List<String>,
        topicAffinityScores: Map<String, Int>,
    ): CompanionEpisodeMemory? {
        if (episodes.isEmpty()) return null
        val recentSet = recentDialogueIds.toSet()
        val scored = episodes.mapNotNull { ep ->
            val age = todayEpochDay - ep.epochDay
            if (age < 1 || age > 21) return@mapNotNull null
            if (age > 7 && ep.lunarPhaseBucket != lunarPhaseBucket) return@mapNotNull null
            val topic = CompanionTopicKind.fromKey(ep.topicKey)
            if (topic == CompanionTopicKind.UNKNOWN && ep.userNote.isNullOrBlank()) return@mapNotNull null
            if (ep.closed && age > 5) return@mapNotNull null

            var score = 0
            if (!ep.closed) score += 40
            score += when (age) {
                1, 2 -> 30
                3, 4 -> 24
                in 5..7 -> 16
                else -> 10
            }
            if (!ep.userNote.isNullOrBlank()) score += 12
            if (ep.windowKey == window.key) score += 6
            if (ep.lunarPhaseBucket == lunarPhaseBucket) score += 8
            if (topic == CompanionTopicKind.UNKNOWN) score -= 18
            score += (topicAffinityScores[ep.topicKey] ?: 0).coerceIn(
                CompanionEpisodeCodecCompat.MIN_AFF,
                CompanionEpisodeCodecCompat.MAX_AFF,
            )
            val alreadyShown = ep.id in recentSet || "rec_${ep.id}" in recentSet ||
                (ep.bridgePromptKey != null && "rec_${ep.id}_${ep.bridgePromptKey}" in recentSet)
            if (alreadyShown) score -= 50
            if (score <= 0) null else (ep to score)
        }
        return scored.maxWithOrNull(compareBy<Pair<CompanionEpisodeMemory, Int>> { it.second }.thenBy { it.first.epochDay })?.first
    }

    private object CompanionEpisodeCodecCompat {
        const val MIN_AFF = -6
        const val MAX_AFF = 12
    }
}
