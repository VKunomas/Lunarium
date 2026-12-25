package app.lunarium

import app.lunarium.domain.companion.*
import app.lunarium.domain.companion.memory.*
import org.junit.Assert.*
import org.junit.Test

/**
 * Tests Wave 8C Polish P1-B: varied moment headers, Quiet Finds polish, trait override,
 * CompanionTraitsCopy updates & 7 gradual stages, CompanionAskEngine, and full D-13/RU lint.
 */
class CompanionAskAndPolishCopyTest {
    private val ellipsis = Regex("""(\.\.\.|…)""")
    private val guilt = Regex("""(?iu)(дней\s+без|пропустил\p{L}*|days?\s+missed|days?\s+away|скучал|пропал)""")
    private val capVy = Regex("""(?<![\p{L}])(Вы|Ваш|Вашего|Ваше|Вашим|Вам|Вас|Ваши|Ваших|Вашу|Вашей)(?![\p{L}])""")
    private val cliche = Regex(
        """(?iu)(сумерк\p{L}*|послевкуси\p{L}*|эмоциональн\p{L}*\s+фон\p{L}*|перезагрузк\p{L}*|ресурс\p{L}*|фокус\p{L}*|чек-?ин|инсайт|фидб[эе]к|считыва\p{L}*|таро|аркан\p{L}*|гороскоп\p{L}*|зодиак\p{L}*|оффлайн|стрик|уровень|плотные\s+перемены|на\s+душе|в\s+голове\s+шумно|уже\s+шумно|внутри\s+шумно|вопреки\s+всему\s+легко|внутри\s+долго\s+дрожит\s+эхо|тяжёлое\s+за\s+порогом|просто\s+держу\s+для\s+вас\s+тишину|\bxp\b|\bstreak\b|\blevel\b|\bgrind\b|tarot|arcana)""",
    )
    private val office = Regex("""(?iu)((?<![\p{L}])чат\p{L}*|созвон\p{L}*|почт\p{L}*|вкладк\p{L}*|письм\p{L}*|дедлайн\p{L}*|мессенджер\p{L}*)""")
    private val dupWord = Regex("""(?iu)(?<![\p{L}])(\p{L}{3,})\s+\1(?![\p{L}])""")
    private val digit = Regex("""\d""")

    private fun lintString(tag: String, isRu: Boolean, text: String, maxLen: Int, violations: MutableList<String>) {
        if (text.isBlank()) violations += "BLANK [$tag]"
        if (text.length > maxLen) violations += "LEN [$tag] (${text.length}>$maxLen): $text"
        if (text.contains('%')) violations += "PERCENT [$tag]: $text"
        if (ellipsis.containsMatchIn(text)) violations += "ELLIPSIS [$tag]: $text"
        if (guilt.containsMatchIn(text)) violations += "GUILT [$tag]: $text"
        if (cliche.containsMatchIn(text)) violations += "CLICHE [$tag]: $text"
        if (digit.containsMatchIn(text)) violations += "DIGIT [$tag]: $text"
        if (dupWord.containsMatchIn(text)) violations += "DUP_WORD [$tag]: $text"
        if (isRu) {
            if (office.containsMatchIn(text)) violations += "OFFICE [$tag]: $text"
            capVy.findAll(text).firstOrNull { m ->
                val before = text.substring(0, m.range.first).trimEnd()
                before.isNotEmpty() && before.last() !in setOf('.', '!', '?', '«', '"', '—', ':', '\n')
            }?.let { violations += "CAP_VY(${it.value}) [$tag]: $text" }
            if (Regex("""(?i)[a-z]""").containsMatchIn(text)) violations += "LATIN_IN_RU [$tag]: $text"
        }
    }

    private fun makeSnapshot(
        arch: CompanionArchetype, traits: List<LearnedTrait> = emptyList(),
        episodes: List<MemoryEpisode> = emptyList(), warmAfterglow: Boolean = false,
        tier: ClosenessTier = if (episodes.isEmpty()) ClosenessTier.FIRST_MEETING else ClosenessTier.CONNECTING_DOTS,
    ) = Wave8RoomSnapshot(
        CompanionState(awakened = true, archetype = arch, stage = 2),
        CompanionRoomMicroState(warmthAfterglowActive = warmAfterglow, closenessTier = tier),
        tier, traits, traits, emptyList(), episodes, "Анна",
    )

    private fun sampleEpisode() = MemoryEpisode(
        "ep_1", 20_100L, "2025-01-12", 7, CompanionDayWindow.EVENING.key, 13, 3, 1,
        "pb=1|ph=mid|em=mid|in=mid|w=evening", forecastTense = false, topicKind = "quiet_calm",
        moodChip = "clear_calm", archetypeKey = "flower", createdMillis = 1000L,
    )

    @Test
    fun variedMomentHeadersAreWarmConciseAndNeverSaySNovymUtrom() {
        val ruLabels = CompanionConversationOpeningsRu.POOL.timeLabels
        val enLabels = CompanionConversationOpeningsEn.POOL.timeLabels
        val violations = mutableListOf<String>()

        assertTrue(ruLabels[CompanionDayWindow.MORNING]!!.containsAll(listOf("Доброе утро", "Тихое утро", "На это утро", "Для этого утра")))
        assertTrue(ruLabels[CompanionDayWindow.DAY]!!.containsAll(listOf("Для этого момента", "Тихая пауза", "Сейчас", "На паузе дня")))
        assertTrue(ruLabels[CompanionDayWindow.EVENING]!!.containsAll(listOf("На этот вечер", "Тихий вечер", "Для этого момента", "К концу дня")))
        assertTrue(ruLabels[CompanionDayWindow.MIDNIGHT]!!.containsAll(listOf("Перед сном", "Для этой ночи", "Тишина ночи", "Поздний момент")))

        for ((isRu, map) in listOf(true to ruLabels, false to enLabels)) {
            val lang = if (isRu) "ru" else "en"
            for (window in CompanionDayWindow.entries) {
                val list = map[window].orEmpty()
                assertTrue("Need >= 4 headers for $lang.$window", list.size >= 4)
                assertEquals("Duplicate header in $lang.$window", list.size, list.toSet().size)
                list.forEachIndexed { i, h ->
                    assertFalse("Forbidden 'С новым утром'", h.contains("С новым утром", ignoreCase = true))
                    lintString("$lang.time.$window.$i", isRu, h, 24, violations)
                }
            }
        }
        assertEquals("Header lint violations:\n" + violations.joinToString("\n"), 0, violations.size)
    }

    @Test
    fun quietFindsFullMoonCopyUpdatedAndAllNotesPassLint() {
        val expectedRu = "В полнолуние ритм дня часто ощущается острее — и подъём, и усталость заметнее обычного."
        assertEquals(expectedRu, CompanionQuietFindsEngine.noteForTrigger(CompanionQuietFindsEngine.TRIGGER_FULL_MOON, "ru"))
        val violations = mutableListOf<String>()
        for (trigger in CompanionQuietFindsEngine.ALL_TRIGGERS) {
            lintString("qf.ru.$trigger", true, CompanionQuietFindsEngine.noteForTrigger(trigger, "ru"), 140, violations)
            lintString("qf.en.$trigger", false, CompanionQuietFindsEngine.noteForTrigger(trigger, "en"), 140, violations)
        }
        assertEquals("Quiet finds lint violations:\n" + violations.joinToString("\n"), 0, violations.size)
    }

    @Test
    fun overrideTraitValuePinsWithFullConfidenceAndFloorEvidence() {
        val repo = InMemoryCompanionMemoryRepository()
        val created = CompanionTraitLearner.overrideTraitValue(repo, LearnedTraitKey.HARD_DAY_SUPPORT, "silence_first", 100L)
        assertEquals(TraitUserStatus.PINNED, created.userStatus); assertEquals(1.0, created.confidence, 0.0)
        assertEquals(4, created.evidenceCount); assertEquals(0, created.counterEvidenceCount)
        assertEquals(-1L, created.mutedUntilDay); assertEquals("silence_first", created.traitValue)
        assertTrue(created.isActiveForSpeech(100L))
        repo.upsertTrait(LearnedTrait(LearnedTraitKey.DOMINANT_SENSITIVITY, "mental", 0.55, 7, 3, TraitUserStatus.MUTED, mutedUntilDay = 150L, firstLearnedDay = 20L, updatedDay = 90L, lastReferencedDay = 80L))
        val overridden = CompanionTraitLearner.overrideTraitValue(repo, LearnedTraitKey.DOMINANT_SENSITIVITY, "physical", 105L)
        assertEquals(TraitUserStatus.PINNED, overridden.userStatus); assertEquals(1.0, overridden.confidence, 0.0)
        assertEquals(7, overridden.evidenceCount); assertEquals(0, overridden.counterEvidenceCount)
        assertEquals(-1L, overridden.mutedUntilDay); assertEquals(20L, overridden.firstLearnedDay); assertEquals(80L, overridden.lastReferencedDay)
        assertEquals("physical", repo.getTrait(LearnedTraitKey.DOMINANT_SENSITIVITY)!!.traitValue)
        assertTrue(overridden.isActiveForSpeech(105L))
    }

    @Test
    fun traitsCopyPolishActionsOptionsAndSevenStagesPassFullLint() {
        val violations = mutableListOf<String>()
        val forbiddenAwkward = listOf(
            "Что отзывается сильнее", "Тяжелее даются плотные перемены", "Острее отзывается тело и усталость",
            "Как удобнее общаться", "Что устаёт раньше", "Голова и внимание", "Как даются напряжённые дни",
            "Спокойно проходите непростые дни", "Подтверждено", "Наблюдение", "Недавние дни",
            "Побыть в тишине", "Спокойный разбор по шагам", "Коротко, в пару слов", "Тело и силы",
            "Настроение", "В своё спокойное время", "Понемногу со всех сторон",
        )
        for (isRu in listOf(true, false)) {
            val lang = if (isRu) "ru" else "en"
            for ((k, text) in CompanionTraitsCopy.allCopyStrings(isRu)) {
                forbiddenAwkward.forEach { bad -> assertFalse("Awkward copy kept [$lang.$k]: $text", text.contains(bad)) }
                lintString("$lang.traits.$k", isRu, text, 140, violations)
            }
            LearnedTraitKey.entries.forEach { key ->
                val opts = CompanionTraitsCopy.traitOptions(key, isRu)
                assertTrue("Expected options for $key", opts.size >= 2)
                assertEquals(opts.size, opts.map { it.first }.toSet().size)
            }
            for (arch in CompanionArchetype.entries) {
                val names = (1..7).map { CompanionTraitsCopy.stageName(arch, it, isRu) }
                assertEquals("Duplicate stage name for $lang.$arch", 7, names.toSet().size)
            }
        }
        assertEquals("Верно", CompanionTraitsCopy.actionConfirmTrue(true))
        assertEquals("Right", CompanionTraitsCopy.actionConfirmTrue(false))
        assertEquals("Изменить", CompanionTraitsCopy.actionChange(true))
        assertEquals("Change", CompanionTraitsCopy.actionChange(false))
        assertEquals("Пока не учитывать", CompanionTraitsCopy.actionIgnoreForNow(true))
        assertEquals("Not now", CompanionTraitsCopy.actionIgnoreForNow(false))
        assertEquals("Зерно", CompanionTraitsCopy.stageName(CompanionArchetype.FLOWER, 1, true))
        assertEquals("Зерно вот-вот пробьётся первым ростком", CompanionTraitsCopy.stageHorizonHint(CompanionArchetype.FLOWER, 1, 1, true))
        assertEquals("Зерно набирает силу — впереди первый росток", CompanionTraitsCopy.stageHorizonHint(CompanionArchetype.FLOWER, 1, 5, true))
        assertEquals("Искра набирает свет — впереди тонкая грань", CompanionTraitsCopy.stageHorizonHint(CompanionArchetype.CRYSTAL, 1, 5, true))
        assertEquals("Ясный кристалл — тихая, цельная чистота", CompanionTraitsCopy.stageHorizonHint(CompanionArchetype.CRYSTAL, 7, 5, true))
        assertEquals("Что я о вас запомнил", CompanionTraitsCopy.learnedTraitsHeader(true))
        assertEquals("What I remember about you", CompanionTraitsCopy.learnedTraitsHeader(false))
        assertEquals("Недавние встречи", CompanionTraitsCopy.recentDaysHeader(true))
        assertEquals("Разговор", CompanionTraitsCopy.traitTitle(LearnedTraitKey.DIALOGUE_PACE, true))
        assertEquals("В непростой день", CompanionTraitsCopy.traitTitle(LearnedTraitKey.HARD_DAY_SUPPORT, true))
        assertEquals("В напряжённые дни", CompanionTraitsCopy.traitTitle(LearnedTraitKey.FORECAST_RESILIENCE, true))
        assertEquals("Когда легче сосредоточиться", CompanionTraitsCopy.traitTitle(LearnedTraitKey.PEAK_CLARITY_WINDOW, true))
        assertEquals("От чего устаёте быстрее", CompanionTraitsCopy.traitTitle(LearnedTraitKey.DOMINANT_SENSITIVITY, true))
        assertEquals("Вы подтвердили", CompanionTraitsCopy.traitStatusLabel(TraitUserStatus.PINNED, true, true))
        assertEquals("Заметил сам", CompanionTraitsCopy.traitStatusLabel(TraitUserStatus.AUTO, true, true))
        assertEquals("Скрыто", CompanionTraitsCopy.traitStatusLabel(TraitUserStatus.MUTED, false, true))
        assertEquals("Держитесь ровно", CompanionTraitsCopy.traitValueLabel(LearnedTraitKey.FORECAST_RESILIENCE, "stays_steady", true))
        assertEquals("Физическая нагрузка", CompanionTraitsCopy.traitValueLabel(LearnedTraitKey.DOMINANT_SENSITIVITY, "physical", true))
        assertEquals("Умственная нагрузка", CompanionTraitsCopy.traitValueLabel(LearnedTraitKey.DOMINANT_SENSITIVITY, "mental", true))
        assertEquals("Traits copy lint violations:\n" + violations.joinToString("\n"), 0, violations.size)
    }

    @Test
    fun askEngineCoversAllQuestionsArchetypesMemoryStatesAndLint() {
        val violations = mutableListOf<String>()
        val traitSupport = LearnedTrait(LearnedTraitKey.HARD_DAY_SUPPORT, "silence_first", 0.9, 6, 0, TraitUserStatus.PINNED, firstLearnedDay = 10L, updatedDay = 20L)
        val traitSens = LearnedTrait(LearnedTraitKey.DOMINANT_SENSITIVITY, "physical", 0.9, 6, 0, TraitUserStatus.PINNED, firstLearnedDay = 10L, updatedDay = 20L)
        val ep = sampleEpisode()

        for (isRu in listOf(true, false)) {
            val lang = if (isRu) "ru" else "en"
            lintString("$lang.ask.btn", isRu, CompanionAskEngine.askButtonLabel(isRu), 24, violations)
            lintString("$lang.ask.exit", isRu, CompanionAskEngine.quietExitLabel(isRu), 30, violations)
            CompanionAskQuestion.entries.forEach { q ->
                lintString("$lang.ask.q.${q.key}", isRu, CompanionAskEngine.questionLabel(q, isRu), 34, violations)
            }
            for (arch in CompanionArchetype.entries) {
                val snaps = listOf(
                    "empty" to makeSnapshot(arch),
                    "episodes" to makeSnapshot(arch, episodes = listOf(ep), warmAfterglow = true, tier = ClosenessTier.CLOSE_PRESENCE),
                    "trait" to makeSnapshot(arch, traits = listOf(traitSupport, traitSens), episodes = listOf(ep)),
                )
                for ((snapTag, snap) in snaps) {
                    for (tense in listOf(false, true)) {
                        for (fullMoon in listOf(false, true)) {
                            for (mystic in listOf(false, true)) {
                                for (q in CompanionAskQuestion.entries) {
                                    val ans = CompanionAskEngine.answerQuestion(q, snap, tense, fullMoon, mystic, isRu)
                                    lintString("$lang.$arch.$snapTag.$tense.$fullMoon.$mystic.${q.key}", isRu, ans, 140, violations)
                                }
                            }
                        }
                    }
                }
            }
            val flEmpty = CompanionAskEngine.answerQuestion(CompanionAskQuestion.HOW_ARE_YOU, makeSnapshot(CompanionArchetype.FLOWER), false, false, false, isRu)
            val crEmpty = CompanionAskEngine.answerQuestion(CompanionAskQuestion.HOW_ARE_YOU, makeSnapshot(CompanionArchetype.CRYSTAL), false, false, false, isRu)
            assertNotEquals(flEmpty, crEmpty)
            val noticed = CompanionAskEngine.answerQuestion(CompanionAskQuestion.WHAT_YOU_NOTICED, makeSnapshot(CompanionArchetype.FLOWER, traits = listOf(traitSupport)), false, false, false, isRu)
            assertTrue(noticed.contains(CompanionTraitsCopy.traitValueLabel(LearnedTraitKey.HARD_DAY_SUPPORT, "silence_first", isRu)))
        }
        assertEquals(21, CompanionAskQuestion.entries.size)
        assertTrue(CompanionAskQuestion.entries.containsAll(listOf(CompanionAskQuestion.HOW_ARE_YOU, CompanionAskQuestion.WHAT_TO_LEAN_ON, CompanionAskQuestion.WHAT_YOU_NOTICED)))
        assertEquals("Ask engine lint violations:\n" + violations.joinToString("\n"), 0, violations.size)
    }

    @Test
    fun pickFreshQuestionsReturnsThreeDistinctRotatedAndRespectsMysticAndExclude() {
        val p1 = CompanionAskEngine.pickFreshQuestions(10L, 0, false, false, false)
        assertEquals(3, p1.size)
        assertEquals(3, p1.toSet().size)
        assertTrue(p1.none { it.isMysticOnly })

        val p2 = CompanionAskEngine.pickFreshQuestions(10L, 1, false, false, false, p1.mapTo(HashSet()) { it.key })
        assertEquals(3, p2.size)
        assertEquals(3, p2.toSet().size)
        assertTrue(p2.none { it in p1 })
        assertTrue(p2.none { it.isMysticOnly })

        val seenMystic = mutableSetOf<CompanionAskQuestion>()
        for (d in 1L..30L) {
            val nonM = CompanionAskEngine.pickFreshQuestions(d, (d % 5).toInt(), d % 7 == 0L, d % 3 == 0L, false)
            assertEquals(3, nonM.toSet().size)
            assertTrue(nonM.none { it.isMysticOnly })
            seenMystic += CompanionAskEngine.pickFreshQuestions(d, (d % 5).toInt(), d % 7 == 0L, d % 3 == 0L, true)
        }
        assertTrue(seenMystic.size >= 15)
        assertTrue(seenMystic.any { it.isMysticOnly })
    }

    @Test
    fun contextualBridgeIsContextualAndNeverReturnsTarotOutsideMystic() {
        val violations = mutableListOf<String>()
        for (isRu in listOf(true, false)) {
            assertEquals(CompanionBridgeTarget.SKY, CompanionAskEngine.pickContextualBridge(10L, 1, false, true, false, isRu).target)
            assertEquals(CompanionBridgeTarget.BIORHYTHMS, CompanionAskEngine.pickContextualBridge(10L, 1, true, false, false, isRu).target)

            val nonMysticTargets = mutableSetOf<CompanionBridgeTarget>()
            val mysticTargets = mutableSetOf<CompanionBridgeTarget>()
            for (day in 1L..40L) {
                for (visit in 0..8) {
                    val bOff = CompanionAskEngine.pickContextualBridge(day, visit, false, false, false, isRu)
                    assertNotEquals("TAROT leaked when !allowMystic", CompanionBridgeTarget.TAROT, bOff.target)
                    nonMysticTargets += bOff.target
                    lintString("bridge.off.$isRu.$day.$visit", isRu, bOff.label, CompanionAskEngine.MAX_BRIDGE_LABEL_CHARS, violations)
                    lintString("bridge.off.p.$isRu.$day.$visit", isRu, bOff.prompt, CompanionAskEngine.MAX_BRIDGE_PROMPT_CHARS, violations)

                    val bOn = CompanionAskEngine.pickContextualBridge(day, visit, false, false, true, isRu)
                    mysticTargets += bOn.target
                    lintString("bridge.on.$isRu.$day.$visit", isRu, bOn.label, CompanionAskEngine.MAX_BRIDGE_LABEL_CHARS, violations)
                    lintString("bridge.on.p.$isRu.$day.$visit", isRu, bOn.prompt, CompanionAskEngine.MAX_BRIDGE_PROMPT_CHARS, violations)
                }
            }
            assertEquals(setOf(CompanionBridgeTarget.MY_MOON, CompanionBridgeTarget.SKY, CompanionBridgeTarget.BIORHYTHMS), nonMysticTargets)
            assertEquals(CompanionBridgeTarget.entries.toSet(), mysticTargets)
        }
        assertEquals("Bridge lint violations:\n" + violations.joinToString("\n"), 0, violations.size)
    }

    @Test
    fun discoveryTipsPassLintRotateDeterministicallyAndFilterMystic() {
        val violations = mutableListOf<String>()
        assertEquals(6, CompanionDiscoveryTips.ALL_TIPS.size)
        assertEquals("Знаете ли вы?", CompanionDiscoveryTips.kicker(true))
        assertEquals("Did you know?", CompanionDiscoveryTips.kicker(false))
        assertEquals("Попробовать", CompanionDiscoveryTips.actionLabel(true))
        assertEquals("Try it", CompanionDiscoveryTips.actionLabel(false))
        val forbiddenRu = mapOf(CompanionBridgeTarget.MY_MOON to listOf("моя луна", "моей луне"), CompanionBridgeTarget.BIORHYTHMS to listOf("биоритм"), CompanionBridgeTarget.SKY to listOf("небо", "небе"), CompanionBridgeTarget.TAROT to listOf("карта дня", "карту дня"))
        val forbiddenEn = mapOf(CompanionBridgeTarget.MY_MOON to listOf("my moon"), CompanionBridgeTarget.BIORHYTHMS to listOf("biorhythm"), CompanionBridgeTarget.SKY to listOf("sky"), CompanionBridgeTarget.TAROT to listOf("daily card"))
        for (isRu in listOf(true, false)) {
            lintString("disc.kicker.$isRu", isRu, CompanionDiscoveryTips.kicker(isRu), 24, violations)
            lintString("disc.action.$isRu", isRu, CompanionDiscoveryTips.actionLabel(isRu), 24, violations)
            CompanionBridgeTarget.entries.forEach { t -> lintString("disc.sec.$isRu.$t", isRu, CompanionDiscoveryTips.sectionLabel(t, isRu), 24, violations) }
            CompanionDiscoveryTips.ALL_TIPS.forEach { tip ->
                val body = tip.body(isRu)
                lintString("disc.${tip.id}.$isRu", isRu, body, CompanionDiscoveryTips.MAX_TIP_CHARS, violations)
                (if (isRu) forbiddenRu else forbiddenEn).getValue(tip.target).forEach { term ->
                    assertFalse("Tautology [$isRu.${tip.id}] contains '$term': $body", body.lowercase().contains(term))
                }
            }
        }
        assertEquals(6, CompanionDiscoveryTips.ALL_TIPS.map { it.id }.toSet().size)
        assertEquals(CompanionBridgeTarget.entries.toSet(), CompanionDiscoveryTips.ALL_TIPS.map { it.target }.toSet())
        val nonMysticPool = CompanionDiscoveryTips.pool(allowMystic = false)
        assertTrue(nonMysticPool.none { it.target == CompanionBridgeTarget.TAROT })
        assertEquals(5, nonMysticPool.size)
        val seenNonMystic = (0..19).map { CompanionDiscoveryTips.tipForDay(it, false) }
        assertTrue(seenNonMystic.none { it.target == CompanionBridgeTarget.TAROT })
        assertEquals(nonMysticPool.toSet(), seenNonMystic.toSet())
        val seenAll = (0..11).map { CompanionDiscoveryTips.tipForDay(it, true) }
        assertEquals(CompanionDiscoveryTips.ALL_TIPS.toSet(), seenAll.toSet())
        assertEquals(CompanionDiscoveryTips.tipForDay(42, true), CompanionDiscoveryTips.tipForDay(42, true))
        assertEquals(CompanionDiscoveryTips.tipForDay(-1, true), CompanionDiscoveryTips.tipForDay(5, true))
        assertEquals("Discovery tips lint violations:\n" + violations.joinToString("\n"), 0, violations.size)
    }
}
