package app.lunarium.domain.copy

/**
 * Compact widget lines (`<= 36` chars) mirroring the 9 [SalienceRuleEngine] clusters
 * (18 lines per language, zero `%`, zero `дн.`, zero informal `ты`, zero diurnal words).
 */
object SalienceCompactLines {
    private val RU_CLUSTERS: Map<String, List<String>> = mapOf(
        "anx_emo_crisis" to listOf(
            "Сначала ровное дыхание, без спешки",
            "Меньше шума — опора вернётся",
        ),
        "fat_phys_wane" to listOf(
            "Сегодня мягкий темп и пауза",
            "Сберегите силы, без лишних рывков",
        ),
        "misses_3" to listOf(
            "Меняю тон под ваш текущий ритм",
            "Короче и проще, без шаблонов",
        ),
        "soft_ground" to listOf(
            "Бережный режим и тихие паузы",
            "Не нужно справляться идеально",
        ),
        "return_7d" to listOf(
            "С возвращением, всё на месте",
            "Начнём спокойно с этого дня",
        ),
        "sun_eve" to listOf(
            "Неделя тихо идёт к завершению",
            "Пауза перед новой неделей",
        ),
        "tens_mind_body" to listOf(
            "Голова спешит — дайте телу паузу",
            "Короткий перерыв без экрана",
        ),
        "arc_peak" to listOf(
            "Сильный знак — одно главное дело",
            "Ясный ориентир в одной точке",
        ),
        "clar_wax_up" to listOf(
            "Ясность и рост — точный шаг",
            "Свежий импульс, без суеты",
        ),
    )

    private val EN_CLUSTERS: Map<String, List<String>> = mapOf(
        "anx_emo_crisis" to listOf(
            "Steady your breath first today",
            "Less noise brings your footing back",
        ),
        "fat_phys_wane" to listOf(
            "Keep a gentle pace and pause often",
            "Save energy; skip heavy pushes",
        ),
        "misses_3" to listOf(
            "Adjusting tone to your current pace",
            "Shorter and simpler, no templates",
        ),
        "soft_ground" to listOf(
            "Gentle mode with quiet pauses",
            "No need to handle everything neatly",
        ),
        "return_7d" to listOf(
            "Welcome back; all is right here",
            "Start fresh from today, calmly",
        ),
        "sun_eve" to listOf(
            "Let the week close without pressure",
            "A quiet pause before a new week",
        ),
        "tens_mind_body" to listOf(
            "Head runs ahead; rest your body",
            "Take a brief break off screens",
        ),
        "arc_peak" to listOf(
            "Strong cue: focus on one main thing",
            "Clear momentum in one direction",
        ),
        "clar_wax_up" to listOf(
            "Clear mind and lift: one clean step",
            "Fresh momentum without the rush",
        ),
    )

    val allRuLines: List<String> get() = RU_CLUSTERS.values.flatten()
    val allEnLines: List<String> get() = EN_CLUSTERS.values.flatten()

    fun clusterIds(): Set<String> = RU_CLUSTERS.keys

    fun evaluateCompact(
        ctx: DailyPersonalContext,
        isRu: Boolean,
        recentIds: Set<String> = emptySet(),
        surface: CopySurface = CopySurface.WIDGET_BODY,
        minPriority: Int = 0,
    ): SalienceMatch? {
        val lens = LensManifest.forModeKey(ctx.perceptionModeKey)
        if (lens.showScienceMetrics) return null
        val match = SalienceRuleEngine.evaluate(ctx, isRu, recentIds, surface) ?: return null
        if (match.priority < minPriority) return null
        val cluster = match.ruleId.substringBeforeLast('_')
        val map = if (isRu) RU_CLUSTERS else EN_CLUSTERS
        val variants = map[cluster] ?: return null
        val candidates = variants.mapIndexed { idx, text -> "sc_${cluster}_${idx + 1}" to text }
        val pool = candidates.filterNot { it.first in recentIds }.ifEmpty { candidates }
        val seed = CopySeed.surfaceSeed(ctx.personSeed, surface, ctx.localEpochDay, extra = 0x5C11L)
        val pick = pool[CopyPermutation.bijectiveIndex(ctx.localEpochDay.toLong().and(Long.MAX_VALUE), pool.size, seed)]
        return SalienceMatch(
            ruleId = pick.first,
            text = pick.second,
            priority = match.priority,
            softened = match.softened,
        )
    }
}
