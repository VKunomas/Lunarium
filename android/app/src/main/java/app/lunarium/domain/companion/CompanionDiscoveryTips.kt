package app.lunarium.domain.companion

/**
 * Pure-Kotlin curated rotating discovery tips for the warm-leather Memory screen («Знаете ли вы?»).
 * Zero Android imports, zero ellipses, zero digits/%, zero AI clichés, polite lowercase «вы».
 */
data class CompanionDiscoveryTip(
    val id: String,
    val target: CompanionBridgeTarget,
    val bodyRu: String,
    val bodyEn: String,
    val isMysticOnly: Boolean = false,
) {
    fun body(isRu: Boolean): String = if (isRu) bodyRu else bodyEn
}

object CompanionDiscoveryTips {
    const val MAX_TIP_CHARS = 120

    val ALL_TIPS: List<CompanionDiscoveryTip> = listOf(
        CompanionDiscoveryTip(
            id = "my_moon_rhythm",
            target = CompanionBridgeTarget.MY_MOON,
            bodyRu = "Сводка дня помогает сразу понять, когда проще действовать, а когда лучше сбавить темп.",
            bodyEn = "A brief daily summary helps you see at a glance when to move forward and when to ease your pace.",
        ),
        CompanionDiscoveryTip(
            id = "bio_waves",
            target = CompanionBridgeTarget.BIORHYTHMS,
            bodyRu = "Физическую, эмоциональную и умственную волны удобно сравнить, чтобы выбрать комфортный темп.",
            bodyEn = "Compare your physical, emotional, and mental waves side by side to choose a comfortable pace.",
        ),
        CompanionDiscoveryTip(
            id = "sky_live",
            target = CompanionBridgeTarget.SKY,
            bodyRu = "Фазу Луны, время восхода и положение светил над вашим горизонтом можно увидеть в любой момент.",
            bodyEn = "Check the Moon phase, rising times, and where the celestial lights rest above your horizon anytime.",
        ),
        CompanionDiscoveryTip(
            id = "my_moon_breath",
            target = CompanionBridgeTarget.MY_MOON,
            bodyRu = "Пара минут спокойного дыхания помогает выровнять ритм, когда день становится слишком плотным.",
            bodyEn = "A couple of minutes of calm breathing helps steady your rhythm when the day starts feeling crowded.",
        ),
        CompanionDiscoveryTip(
            id = "bio_ahead",
            target = CompanionBridgeTarget.BIORHYTHMS,
            bodyRu = "Кривые на ближайшие дни подсказывают, как распределятся силы и куда лучше ставить важные дела.",
            bodyEn = "Looking at the curves for the coming days shows how your energy shifts and where key plans fit best.",
        ),
        CompanionDiscoveryTip(
            id = "daily_card",
            target = CompanionBridgeTarget.TAROT,
            bodyRu = "Один спокойный образ помогает взглянуть на привычную ситуацию под новым углом.",
            bodyEn = "A single quiet image can help you look at a familiar situation from a fresh angle.",
            isMysticOnly = true,
        ),
    )

    fun kicker(isRu: Boolean): String = if (isRu) "Знаете ли вы?" else "Did you know?"

    fun actionLabel(isRu: Boolean): String = if (isRu) "Попробовать" else "Try it"

    fun sectionLabel(target: CompanionBridgeTarget, isRu: Boolean): String = when (target) {
        CompanionBridgeTarget.MY_MOON -> if (isRu) "Моя Луна" else "My Moon"
        CompanionBridgeTarget.BIORHYTHMS -> if (isRu) "Биоритмы" else "Biorhythms"
        CompanionBridgeTarget.SKY -> if (isRu) "Небо" else "Sky"
        CompanionBridgeTarget.TAROT -> if (isRu) "Карта дня" else "Daily card"
    }

    fun pool(allowMystic: Boolean): List<CompanionDiscoveryTip> =
        if (allowMystic) ALL_TIPS else ALL_TIPS.filterNot { it.isMysticOnly }

    fun tipForDay(todayEpochDay: Int, allowMystic: Boolean): CompanionDiscoveryTip {
        val eligible = pool(allowMystic)
        val idx = ((todayEpochDay % eligible.size) + eligible.size) % eligible.size
        return eligible[idx]
    }
}
