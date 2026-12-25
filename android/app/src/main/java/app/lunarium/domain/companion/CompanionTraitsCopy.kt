package app.lunarium.domain.companion

import app.lunarium.domain.companion.memory.ClosenessTier
import app.lunarium.domain.companion.memory.CompanionQuietFindsEngine
import app.lunarium.domain.companion.memory.LearnedTraitKey
import app.lunarium.domain.companion.memory.TraitUserStatus

/**
 * Pure-Kotlin warm, human RU & EN copy for the Companion Memory screen, traits, Quiet Finds,
 * and 7 gradual growth stages. Zero clichés, zero `%`, zero grind, zero ellipses, lowercase «вы».
 */
object CompanionTraitsCopy {
    fun memoryButtonLabel(isRu: Boolean): String = if (isRu) "Память" else "Memory"
    fun memoryTitle(isRu: Boolean): String = if (isRu) "Память" else "Memory"
    fun memorySubtitle(isRu: Boolean): String =
        if (isRu) "Что я замечаю в вас" else "What I notice about you"
    fun learnedTraitsHeader(isRu: Boolean): String =
        if (isRu) "Что я о вас запомнил" else "What I remember about you"
    fun memoryCompanionIntro(isRu: Boolean): String =
        if (isRu) "Любую заметку можно поправить или скрыть."
        else "Any note can be adjusted or hidden."
    fun memoryUsageHint(isRu: Boolean): String =
        if (isRu) "Нажмите на раздел, чтобы раскрыть или поправить заметки."
        else "Tap a section to expand or adjust notes."
    fun memoryEmptyState(isRu: Boolean): String =
        if (isRu) "Пока здесь тихо. Со временем появятся первые наблюдения."
        else "It is quiet here for now. First notes will gather gently over time."

    fun quietFindsHeader(isRu: Boolean): String = if (isRu) "Тихие находки" else "Quiet finds"
    fun quietFindsEmpty(isRu: Boolean): String =
        if (isRu) "Находки появляются сами, когда рядом набирается несколько дней."
        else "Finds appear on their own after a few shared days."

    fun recentDaysHeader(isRu: Boolean): String = if (isRu) "Недавние встречи" else "Recent visits"
    fun recentDaysEmpty(isRu: Boolean): String =
        if (isRu) "Недавних встреч пока нет." else "No recent visits yet."

    fun actionConfirm(isRu: Boolean): String = if (isRu) "Подтвердить" else "Confirm"
    fun actionConfirmTrue(isRu: Boolean): String = if (isRu) "Верно" else "Right"
    fun actionChange(isRu: Boolean): String = if (isRu) "Изменить" else "Change"
    fun actionIgnoreForNow(isRu: Boolean): String = if (isRu) "Пока не учитывать" else "Not now"
    fun actionHide(isRu: Boolean): String = if (isRu) "Скрыть" else "Hide"
    fun actionReset(isRu: Boolean): String = if (isRu) "Сбросить" else "Reset"
    fun actionResetAll(isRu: Boolean): String = if (isRu) "Сбросить всё" else "Reset all"
    fun actionAcknowledge(isRu: Boolean): String = actionResonates(isRu)
    fun actionResonates(isRu: Boolean): String = if (isRu) "Откликается" else "Resonates"
    fun actionNotQuite(isRu: Boolean): String = if (isRu) "Не совсем" else "Not quite"
    fun actionCancel(isRu: Boolean): String = if (isRu) "Отмена" else "Cancel"

    fun resetAllConfirmTitle(isRu: Boolean): String =
        if (isRu) "Очистить наблюдения?" else "Clear observations?"
    fun resetAllConfirmBody(isRu: Boolean): String =
        if (isRu) "Все замеченные привычки исчезнут. История дней останется на месте."
        else "All noticed habits will be cleared. Your past days stay intact."

    fun closenessLabel(tier: ClosenessTier, isRu: Boolean): String = when (tier) {
        ClosenessTier.FIRST_MEETING -> if (isRu) "Первое знакомство" else "First meeting"
        ClosenessTier.EARLY_HABITS -> if (isRu) "Первые привычки" else "Early habits"
        ClosenessTier.CONNECTING_DOTS -> if (isRu) "Живая связь" else "Connecting dots"
        ClosenessTier.CLOSE_PRESENCE -> if (isRu) "Близкое присутствие" else "Close presence"
    }

    fun traitTitle(key: LearnedTraitKey, isRu: Boolean): String = when (key) {
        LearnedTraitKey.HARD_DAY_SUPPORT -> if (isRu) "В непростой день" else "On a tough day"
        LearnedTraitKey.FORECAST_RESILIENCE -> if (isRu) "В напряжённые дни" else "On tense days"
        LearnedTraitKey.PEAK_CLARITY_WINDOW -> if (isRu) "Когда легче сосредоточиться" else "Best focus window"
        LearnedTraitKey.DIALOGUE_PACE -> if (isRu) "Разговор" else "Conversation pace"
        LearnedTraitKey.DOMINANT_SENSITIVITY -> if (isRu) "От чего устаёте быстрее" else "What tires you first"
    }

    fun traitValueLabel(key: LearnedTraitKey, value: String, isRu: Boolean): String = when (key) {
        LearnedTraitKey.HARD_DAY_SUPPORT -> when (value) {
            "silence_first" -> if (isRu) "Тишина и пауза" else "Silence and a pause"
            "grounding_steps" -> if (isRu) "Разложить всё по полочкам" else "Sort things step by step"
            else -> if (isRu) "Короткая беседа" else "A brief talk"
        }
        LearnedTraitKey.FORECAST_RESILIENCE -> when (value) {
            "stays_steady" -> if (isRu) "Держитесь ровно" else "Stay steady"
            else -> if (isRu) "Лучше сбавлять темп" else "Better to slow down"
        }
        LearnedTraitKey.PEAK_CLARITY_WINDOW -> when (value) {
            CompanionDayWindow.MORNING.key -> if (isRu) "Утром" else "Morning"
            CompanionDayWindow.DAY.key -> if (isRu) "Днём" else "Daytime"
            CompanionDayWindow.EVENING.key -> if (isRu) "Вечером" else "Evening"
            CompanionDayWindow.MIDNIGHT.key -> if (isRu) "Поздним вечером" else "Late evening"
            else -> if (isRu) "По-разному" else "Varies"
        }
        LearnedTraitKey.DIALOGUE_PACE -> when (value) {
            "brief_quiet" -> if (isRu) "Коротко, без лишних слов" else "Brief and to the point"
            else -> if (isRu) "Спокойно и чуть подробнее" else "Unhurried, a bit more detail"
        }
        LearnedTraitKey.DOMINANT_SENSITIVITY -> when (value) {
            "physical" -> if (isRu) "Физическая нагрузка" else "Physical strain"
            "emotional" -> if (isRu) "Эмоции" else "Emotions"
            "mental" -> if (isRu) "Умственная нагрузка" else "Mental load"
            else -> if (isRu) "Всего понемногу" else "A bit of everything"
        }
    }

    fun traitOptions(key: LearnedTraitKey, isRu: Boolean): List<Pair<String, String>> =
        traitValuesFor(key).map { v -> v to traitValueLabel(key, v, isRu) }

    fun traitStatusLabel(status: TraitUserStatus, @Suppress("UNUSED_PARAMETER") isActive: Boolean, isRu: Boolean): String = when (status) {
        TraitUserStatus.PINNED -> if (isRu) "Вы подтвердили" else "Confirmed"
        TraitUserStatus.MUTED -> if (isRu) "Скрыто" else "Hidden"
        TraitUserStatus.AUTO -> if (isRu) "Заметил сам" else "Noticed"
    }

    fun stageName(archetype: CompanionArchetype, stage: Int, isRu: Boolean): String {
        val s = stage.coerceIn(1, 7) - 1
        return when (archetype) {
            CompanionArchetype.FLOWER -> (if (isRu) FLOWER_STAGES_RU else FLOWER_STAGES_EN)[s]
            CompanionArchetype.CRYSTAL -> (if (isRu) CRYSTAL_STAGES_RU else CRYSTAL_STAGES_EN)[s]
        }
    }

    fun stageHorizonHint(archetype: CompanionArchetype, stage: Int, daysLeft: Int, isRu: Boolean): String {
        val s = stage.coerceIn(1, 7) - 1
        val soon = daysLeft <= 1
        return when (archetype) {
            CompanionArchetype.FLOWER -> when { isRu && soon -> FLOWER_HORIZON_SOON_RU; isRu -> FLOWER_HORIZON_CALM_RU; soon -> FLOWER_HORIZON_SOON_EN; else -> FLOWER_HORIZON_CALM_EN }[s]
            CompanionArchetype.CRYSTAL -> when { isRu && soon -> CRYSTAL_HORIZON_SOON_RU; isRu -> CRYSTAL_HORIZON_CALM_RU; soon -> CRYSTAL_HORIZON_SOON_EN; else -> CRYSTAL_HORIZON_CALM_EN }[s]
        }
    }

    fun quietFindTitle(triggerKey: String?, isRu: Boolean): String = when (triggerKey) {
        CompanionQuietFindsEngine.TRIGGER_WARM_VISITS -> if (isRu) "Тёплый свет" else "Warm light"
        CompanionQuietFindsEngine.TRIGGER_MIDNIGHT_VISIT -> if (isRu) "Ночная отметка" else "Night note"
        CompanionQuietFindsEngine.TRIGGER_FULL_MOON -> if (isRu) "Полнолуние" else "Full Moon"
        CompanionQuietFindsEngine.TRIGGER_RESOLVED_ARC -> if (isRu) "Закрытая нить" else "Closed thread"
        CompanionQuietFindsEngine.TRIGGER_GENTLE_RETURN -> if (isRu) "Тихое возвращение" else "Quiet return"
        else -> if (isRu) "Тихая находка" else "Quiet find"
    }

    fun topicLabel(topicKey: String, isRu: Boolean): String = when (CompanionTopicKind.fromKey(topicKey)) {
        CompanionTopicKind.UNFINISHED_TASKS -> if (isRu) "Недоделанные дела" else "Unfinished tasks"
        CompanionTopicKind.HEAVY_TALK -> if (isRu) "Непростой разговор" else "Heavy talk"
        CompanionTopicKind.LOW_ENERGY -> if (isRu) "Мало сил" else "Low energy"
        CompanionTopicKind.RACING_MIND -> if (isRu) "Шумные мысли" else "Racing mind"
        CompanionTopicKind.QUIET_CALM -> if (isRu) "Спокойно" else "Quiet calm"
        CompanionTopicKind.UNEXPECTED_LIFT -> if (isRu) "Неожиданный подъём" else "Unexpected lift"
        CompanionTopicKind.HARD_CHOICE -> if (isRu) "Трудный выбор" else "Hard choice"
        CompanionTopicKind.NEED_SILENCE -> if (isRu) "Нужна тишина" else "Need silence"
        CompanionTopicKind.MIXED_WAVES -> if (isRu) "Смешанные волны" else "Mixed waves"
        CompanionTopicKind.SOCIAL_WARMTH -> if (isRu) "Тёплая встреча" else "Warm moment"
        CompanionTopicKind.UNKNOWN -> if (isRu) "Тихий день" else "Quiet day"
    }

    /** Exhaustive list of every static copy string for automated lint verification. */
    fun allCopyStrings(isRu: Boolean): List<Pair<String, String>> = buildList {
        add("memoryButtonLabel" to memoryButtonLabel(isRu))
        add("memoryTitle" to memoryTitle(isRu))
        add("memorySubtitle" to memorySubtitle(isRu))
        add("learnedTraitsHeader" to learnedTraitsHeader(isRu))
        add("memoryCompanionIntro" to memoryCompanionIntro(isRu))
        add("memoryUsageHint" to memoryUsageHint(isRu))
        add("memoryEmptyState" to memoryEmptyState(isRu))
        add("quietFindsHeader" to quietFindsHeader(isRu))
        add("quietFindsEmpty" to quietFindsEmpty(isRu))
        add("recentDaysHeader" to recentDaysHeader(isRu))
        add("recentDaysEmpty" to recentDaysEmpty(isRu))
        add("actionConfirm" to actionConfirm(isRu))
        add("actionConfirmTrue" to actionConfirmTrue(isRu))
        add("actionChange" to actionChange(isRu))
        add("actionIgnoreForNow" to actionIgnoreForNow(isRu))
        add("actionHide" to actionHide(isRu))
        add("actionReset" to actionReset(isRu))
        add("actionResetAll" to actionResetAll(isRu))
        add("actionAcknowledge" to actionAcknowledge(isRu))
        add("actionResonates" to actionResonates(isRu))
        add("actionNotQuite" to actionNotQuite(isRu))
        add("actionCancel" to actionCancel(isRu))
        add("resetAllConfirmTitle" to resetAllConfirmTitle(isRu))
        add("resetAllConfirmBody" to resetAllConfirmBody(isRu))
        ClosenessTier.entries.forEach { add("closeness.${it.key}" to closenessLabel(it, isRu)) }
        LearnedTraitKey.entries.forEach { key ->
            add("traitTitle.${key.key}" to traitTitle(key, isRu))
            traitOptions(key, isRu).forEach { (v, lbl) -> add("traitVal.${key.key}.$v" to lbl) }
        }
        TraitUserStatus.entries.forEach { st ->
            add("status.${st.key}.active" to traitStatusLabel(st, true, isRu))
            add("status.${st.key}.inactive" to traitStatusLabel(st, false, isRu))
        }
        CompanionArchetype.entries.forEach { arch ->
            for (s in 1..7) {
                add("stageName.${arch.key}.$s" to stageName(arch, s, isRu))
                add("stageSoon.${arch.key}.$s" to stageHorizonHint(arch, s, 0, isRu))
                add("stageCalm.${arch.key}.$s" to stageHorizonHint(arch, s, 5, isRu))
            }
        }
        CompanionQuietFindsEngine.ALL_TRIGGERS.forEach { tr -> add("quietFind.$tr" to quietFindTitle(tr, isRu)) }
        CompanionTopicKind.entries.forEach { t -> add("topic.${t.key}" to topicLabel(t.key, isRu)) }
    }

    private fun traitValuesFor(key: LearnedTraitKey): List<String> = when (key) {
        LearnedTraitKey.HARD_DAY_SUPPORT -> listOf("silence_first", "grounding_steps", "soft_presence")
        LearnedTraitKey.FORECAST_RESILIENCE -> listOf("stays_steady", "feels_pressure")
        LearnedTraitKey.PEAK_CLARITY_WINDOW -> listOf("morning", "day", "evening", "midnight")
        LearnedTraitKey.DIALOGUE_PACE -> listOf("brief_quiet", "reflective_open")
        LearnedTraitKey.DOMINANT_SENSITIVITY -> listOf("physical", "emotional", "mental")
    }

    private val FLOWER_STAGES_RU = listOf("Зерно", "Первый росток", "Молодой лист", "Живой стебель", "Собранный бутон", "Тихий цвет", "Полное цветение")
    private val FLOWER_STAGES_EN = listOf("Seed", "First sprout", "Young leaf", "Steady stem", "Gathered bud", "Quiet bloom", "Full bloom")
    private val CRYSTAL_STAGES_RU = listOf("Искра", "Тонкая грань", "Чистый осколок", "Светлый камень", "Собранный кварц", "Ровный свет", "Ясный кристалл")
    private val CRYSTAL_STAGES_EN = listOf("Spark", "Fine facet", "Clear shard", "Bright stone", "Clear quartz", "Steady light", "Clear crystal")

    private val FLOWER_HORIZON_SOON_RU = listOf(
        "Зерно вот-вот пробьётся первым ростком",
        "Первый росток скоро раскроет молодой лист",
        "Молодой лист вот-вот вытянет живой стебель",
        "Живой стебель скоро соберёт бутон",
        "Бутон вот-вот раскроется тихим цветом",
        "Тихий цвет близок к полному цветению",
        "Полное цветение — зрелая, спокойная сила",
    )
    private val FLOWER_HORIZON_CALM_RU = listOf(
        "Зерно набирает силу — впереди первый росток",
        "Первый росток крепнет — путь к молодому листу",
        "Молодой лист тянется к живому стеблю",
        "Живой стебель собирает силы для бутона",
        "Бутон набирает свет — впереди тихий цвет",
        "Тихий цвет раскрывается к полному цветению",
        "Полное цветение — зрелая, спокойная сила",
    )
    private val FLOWER_HORIZON_SOON_EN = listOf(
        "Almost ready to break into a first sprout",
        "The first sprout is close to a young leaf",
        "The young leaf is close to a steady stem",
        "The steady stem is ready to gather a bud",
        "The bud is almost ready for a quiet bloom",
        "The quiet bloom nears full bloom",
        "Full bloom — calm, steady maturity",
    )
    private val FLOWER_HORIZON_CALM_EN = listOf(
        "The seed gathers strength toward a first sprout",
        "The first sprout steadies toward a young leaf",
        "The young leaf reaches toward a steady stem",
        "The steady stem gathers strength for a bud",
        "The bud gathers light toward a quiet bloom",
        "The quiet bloom opens toward full bloom",
        "Full bloom — calm, steady maturity",
    )
    private val CRYSTAL_HORIZON_SOON_RU = listOf(
        "Искра вот-вот проявит тонкую грань",
        "Тонкая грань скоро станет чистым осколком",
        "Чистый осколок близок к светлому камню",
        "Светлый камень скоро станет собранным кварцем",
        "Собранный кварц вот-вот даст ровный свет",
        "Ровный свет близок к ясному кристаллу",
        "Ясный кристалл — тихая, цельная чистота",
    )
    private val CRYSTAL_HORIZON_CALM_RU = listOf(
        "Искра набирает свет — впереди тонкая грань",
        "Тонкая грань крепнет к чистому осколку",
        "Чистый осколок тянется к светлому камню",
        "Светлый камень складывается в собранный кварц",
        "Собранный кварц проясняет ровный свет",
        "Ровный свет переходит в ясный кристалл",
        "Ясный кристалл — тихая, цельная чистота",
    )
    private val CRYSTAL_HORIZON_SOON_EN = listOf(
        "The spark is almost ready to show a fine facet",
        "The fine facet nears a clear shard",
        "The clear shard is close to a bright stone",
        "The bright stone nearly forms clear quartz",
        "Clear quartz is close to steady light",
        "Steady light is nearly a clear crystal",
        "Clear crystal — quiet, whole clarity",
    )
    private val CRYSTAL_HORIZON_CALM_EN = listOf(
        "The spark gathers light toward a fine facet",
        "The fine facet shapes into a clear shard",
        "The clear shard clears toward a bright stone",
        "The bright stone settles into clear quartz",
        "Clear quartz refines toward steady light",
        "Steady light deepens into a clear crystal",
        "Clear crystal — quiet, whole clarity",
    )
}
