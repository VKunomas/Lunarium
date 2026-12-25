package app.lunarium

import app.lunarium.domain.companion.BeatSlotKind
import app.lunarium.domain.companion.BeatToneTag
import app.lunarium.domain.companion.CompanionActionHint
import app.lunarium.domain.companion.CompanionArchetype
import app.lunarium.domain.companion.CompanionBeatComposer
import app.lunarium.domain.companion.CompanionBeatLimits
import app.lunarium.domain.companion.CompanionDayWindow
import app.lunarium.domain.companion.CompanionTopicKind
import app.lunarium.domain.companion.CompanionTurnContext
import app.lunarium.domain.companion.QuietFinaleKind
import app.lunarium.domain.companion.Turn2ReplyFamily
import app.lunarium.domain.companion.memory.ClosenessTier
import app.lunarium.domain.companion.memory.CooldownUnitKind
import app.lunarium.domain.companion.memory.InMemoryCompanionMemoryRepository
import app.lunarium.domain.companion.memory.RecallCandidate
import app.lunarium.domain.companion.memory.RecallSourceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Exhaustive matrix lint over ALL compatible (Slot A, Slot B) beat pairs in RU & EN,
 * Turn-2 semantic families / finale / hypothesis labels, composer invariants,
 * and 90-day consecutive zero-repeat simulations for both archetypes and languages.
 */
class CompanionBeatMatrixLintTest {
    private val worstQuoteRu = "Долгий вечер после спора" // 24 chars
    private val worstQuoteEn = "Heavy talk late at night" // 24 chars
    private val worstWordRu = "тёплый вечерний свет" // 20 chars
    private val worstWordEn = "calm breathing pause" // 20 chars
    private val worstNameRu = "Александра Волкова" // 18 chars
    private val worstNameEn = "Alexander Sterling" // 18 chars

    private val ellipsisRegex = Regex("""(\.\.\.|…)""")
    private val guiltRegex = Regex("""(?iu)(дней\s+без|пропустил\p{L}*|days?\s+missed|days?\s+away)""")
    private val quietRoomRegex = Regex("""(?iu)(в\s+этой\s+комнате\s+сейчас\s+тихо|this\s+room\s+feels\s+unhurried|ночью\s+вокруг\s+тише|everything\s+is\s+quieter\s+at\s+night)""")
    private val clicheRegex = Regex("""(?iu)(сумерк\p{L}*|послевкуси\p{L}*|эмоциональн\p{L}*\s+фон\p{L}*|перезагрузк\p{L}*|ресурс\p{L}*|фокус\p{L}*|чек-?ин|считыва\p{L}*|таро|аркан\p{L}*|гороскоп\p{L}*|зодиак\p{L}*|на\s+душе|в\s+голове\s+шумно|уже\s+шумно|внутри\s+шумно|вопреки\s+всему\s+легко|внутри\s+долго\s+дрожит\s+эхо|тяжёлое\s+за\s+порогом|просто\s+держу\s+для\s+вас\s+тишину|tarot|arcana)""")
    private val unexpandedSlotRegex = Regex("""\{[a-zA-Z_][a-zA-Z0-9_]*\}""")
    private val taskIdLeakRegex = Regex("""(?<![A-Za-z0-9])K-\d{1,2}[a-z]?(?![A-Za-z0-9])""")
    private val dupWordRegex = Regex("""(?iu)(?<![\p{L}])(\p{L}{3,})\s+\1(?![\p{L}])""")

    // RussianCopyLintTest + RussianCopyStyleAndMatrixLintTest regexes
    private val dveNonFemRegex = Regex("""(?iu)(?<![\p{L}])две\s+(?:обычных\s+недели|дня|раза|шага|часа|года|расклада|цикла|пункта|случая|месяца|вечера|утра|момента)(?![\p{L}])""")
    private val badLunarDay3Regex = Regex("""(?iu)(?<![\p{L}\d])(?:3|23)-е\s+(?:лунн\p{L}*\s+)?сут\p{L}*""")
    private val decimalDotRegex = Regex("""(?<!\d)\d+\.\d+(?!\.\d)""")
    private val dateDotRegex = Regex("""\b\d{2}\.\d{2}\.\d{4}\b""")
    private val prepBeforeDateRegex = Regex("""(?iu)(?<![\p{L}])в\s+\d{2}[-.]\d{2}[-.]\d{4}\b""")
    private val nastupitZaRegex = Regex("""(?iu)наступит\s+за\s+""")
    private val capPoliteVyRegex = Regex("""(?<![\p{L}])(Вы|Ваш|Вашего|Ваше|Вашим|Вам|Вас|Ваши|Ваших|Вашу|Вашей)(?![\p{L}])""")
    private val offlineTypoRegex = Regex("""(?iu)оффлайн""")
    private val mascOnVyRegex = Regex("""(?iu)(самому\s+себе|должен\s+успеть|вы\s+сам(?![\p{L}])|вы\s+готов(?![\p{L}])|вы\s+устал(?![\p{L}])|вы\s+уверен(?![\p{L}]))""")
    private val officeJargonRegex = Regex("""(?iu)((?<![\p{L}])чат\p{L}*|созвон\p{L}*|почт\p{L}*|вкладк\p{L}*|письм\p{L}*|дедлайн\p{L}*|мессенджер\p{L}*)""")
    private val intuitionRegex = Regex("""(?iu)(чутьё|чутье|чутья|чутьём|интуици\p{L}*)""")
    private val enRuCalqueRegex = Regex("""(?iu)(работает\s+на\s+\p{L}+|работает\s+как|(?<![\p{L}])считыва\p{L}*|эмоциональн\p{L}*\s+фон\p{L}*|физическ\p{L}*\s+запас\p{L}*|запас\p{L}*\s+(бодрост|движен|выносливост|энерги)\p{L}*|реальн\p{L}*\s+запас\p{L}*|ровн\p{L}*\s+подач\p{L}*\s+нагрузк\p{L}*|(?<![\p{L}])перезагрузк\p{L}*|инсайт|фидб[эе]к|майндсет|воркфлоу|чек-?ин|блок\p{L}*\s+работ\p{L}*|рабоч\p{L}*\s+контур\p{L}*|смен\p{L}*\s+картинк\p{L}*)""")
    private val bureaucrateseRegex = Regex("""(?iu)(способству|обеспечива|осуществля|функциониру|триггер|ресурс|сфокусир|в\s+рамках\s+\p{L}+|без\s+потери\s+качества|ключев\p{L}*\s+задач\p{L}*\s+периода|данн(ый|ая|ое|ые|ого|ому|ым|ом)\s+(период|этап|цикл|день|режим|момент|случа|шаг))""")
    private val coachingFocusRegex = Regex("""(?iu)(?<![\p{L}])фокус\p{L}*""")
    private val lowercaseAfterNewlineRegex = Regex("""(?<!—)\n[а-яёa-z]""")
    private val arcanaLeakRegex = Regex("""(?iu)(?<![\p{L}])(аркан\p{L}*|таро|arcana|tarot)(?![\p{L}])""")
    private val badCombos = listOf("заметнее крупнее", "увеличенное стекло")
    private val brokenRussianIdioms = listOf(
        "зашёл в круг", "зашел в круг", "на одной руке", "встают в порядок",
        "задаёт начало", "задает начало", "пройдитесь неспешно свежим воздухом",
        "смещение сдвигает", "контрастнее полнолуния", "итоговые выводы", "формальных обменов",
    )

    private fun checkCommonLint(tag: String, lang: String, text: String, violations: MutableList<String>) {
        if (ellipsisRegex.containsMatchIn(text)) violations += "ELLIPSIS [$tag]: $text"
        if (guiltRegex.containsMatchIn(text)) violations += "GUILT [$tag]: $text"
        if (quietRoomRegex.containsMatchIn(text)) violations += "QUIET_ROOM [$tag]: $text"
        if (clicheRegex.containsMatchIn(text)) violations += "CLICHE [$tag]: $text"
        if (unexpandedSlotRegex.containsMatchIn(text)) violations += "UNEXPANDED_SLOT [$tag]: $text"
        if (taskIdLeakRegex.containsMatchIn(text)) violations += "TASK_ID [$tag]: $text"
        if (dupWordRegex.containsMatchIn(text)) violations += "DUP_WORD [$tag]: $text"
        if (arcanaLeakRegex.containsMatchIn(text)) violations += "ARCANA [$tag]: $text"
        if (lang == "ru") {
            val noDates = dateDotRegex.replace(text, "")
            val lower = text.lowercase()
            if (dveNonFemRegex.containsMatchIn(text)) violations += "DVE_NON_FEM [$tag]: $text"
            if (badLunarDay3Regex.containsMatchIn(text)) violations += "ORD3 [$tag]: $text"
            if (decimalDotRegex.containsMatchIn(noDates)) violations += "DEC_DOT [$tag]: $text"
            if (prepBeforeDateRegex.containsMatchIn(text)) violations += "PREP_DATE [$tag]: $text"
            if (nastupitZaRegex.containsMatchIn(text)) violations += "NASTUPIT_ZA [$tag]: $text"
            capPoliteVyRegex.findAll(text).firstOrNull { m ->
                val before = text.substring(0, m.range.first).trimEnd()
                before.isNotEmpty() && before.last() !in setOf('.', '!', '?', '«', '"', '—', ':', '\n')
            }?.let { violations += "CAP_VY(${it.value}) [$tag]: $text" }
            if (offlineTypoRegex.containsMatchIn(text)) violations += "OFFLAIN [$tag]: $text"
            if (mascOnVyRegex.containsMatchIn(text)) violations += "MASC_ON_VY [$tag]: $text"
            if (officeJargonRegex.containsMatchIn(text)) violations += "OFFICE [$tag]: $text"
            if (intuitionRegex.containsMatchIn(text)) violations += "INTUITION [$tag]: $text"
            enRuCalqueRegex.find(text)?.let { violations += "CALQUE(${it.value}) [$tag]: $text" }
            bureaucrateseRegex.find(text)?.let { violations += "BUREAU(${it.value}) [$tag]: $text" }
            if (coachingFocusRegex.containsMatchIn(text)) violations += "FOCUS [$tag]: $text"
            if (lowercaseAfterNewlineRegex.containsMatchIn(text)) violations += "LOWER_NL [$tag]: $text"
            badCombos.forEach { if (lower.contains(it)) violations += "BAD_COMBO($it) [$tag]: $text" }
            brokenRussianIdioms.forEach { if (lower.contains(it)) violations += "IDIOM($it) [$tag]: $text" }
        }
    }

    @Test
    fun turn2FamiliesFinaleAndHypothesisLabelsPassBudgetsAndLint() {
        val violations = mutableListOf<String>()
        for (lang in listOf("ru", "en")) {
            val pool = CompanionBeatComposer.familiesFor(lang)
            assertEquals("Expected 3 families for $lang", Turn2ReplyFamily.entries.toSet(), pool.families.keys)
            Turn2ReplyFamily.entries.forEach { fam ->
                val opts = pool.families.getValue(fam)
                assertTrue("Family $lang.$fam should have >= 3 options", opts.size >= 3)
                opts.forEach { opt ->
                    if (opt.label.length > 44) violations += "OPT_TOO_LONG [$lang.$fam.${opt.id}] (${opt.label.length}): ${opt.label}"
                    checkCommonLint("$lang.opt.${opt.id}", lang, opt.label, violations)
                }
            }
            assertEquals("Expected 3 finale kinds for $lang", QuietFinaleKind.entries.toSet(), pool.quietFinaleLabels.keys)
            pool.quietFinaleLabels.forEach { (k, lbl) ->
                if (lbl.length > 44) violations += "FINALE_TOO_LONG [$lang.$k]: $lbl"
                checkCommonLint("$lang.finale.$k", lang, lbl, violations)
            }
            val hyp = pool.hypothesisLabels
            listOf("prompt" to hyp.prompt, "confirm" to hyp.confirmLabel, "reject" to hyp.rejectLabel).forEach { (k, v) ->
                if (v.length > 44) violations += "HYP_TOO_LONG [$lang.$k]: $v"
                checkCommonLint("$lang.hyp.$k", lang, v, violations)
            }
        }
        val ruHyp = CompanionBeatComposer.hypothesisLabelsFor("ru")
        assertEquals("Похоже на вас?", ruHyp.prompt)
        assertEquals("Да, точно", ruHyp.confirmLabel)
        assertEquals("Сегодня иначе", ruHyp.rejectLabel)
        assertEquals("Violations:\n" + violations.joinToString("\n"), 0, violations.size)
    }

    @Test
    fun exhaustiveAllCompatibleBeatPairsPassBudgetsAndFullLint_ruAndEn() {
        assertEquals(24, worstQuoteRu.length)
        assertEquals(24, worstQuoteEn.length)
        assertEquals(20, worstWordRu.length)
        assertEquals(20, worstWordEn.length)
        assertEquals(18, worstNameRu.length)
        assertEquals(18, worstNameEn.length)

        val violations = mutableListOf<String>()
        val slotPairs = listOf(
            BeatSlotKind.OPEN_A to BeatSlotKind.OPEN_B,
            BeatSlotKind.REACT_A to BeatSlotKind.CLAR_B,
            BeatSlotKind.CLOSE_A to BeatSlotKind.BRIDGE_B,
        )
        var totalRenderedPairs = 0

        for (lang in listOf("ru", "en")) {
            val pool = CompanionBeatComposer.poolsFor(lang)
            val quote = if (lang == "ru") worstQuoteRu else worstQuoteEn
            val word = if (lang == "ru") worstWordRu else worstWordEn
            val name = if (lang == "ru") worstNameRu else worstNameEn

            // Structural coverage: both archetypes, all 3 tones, all 6 slot kinds
            for (arch in CompanionArchetype.entries) {
                for (kind in BeatSlotKind.entries) {
                    for (tone in BeatToneTag.entries) {
                        assertTrue(
                            "Missing beats for $lang/$arch/$kind/$tone",
                            pool.any { it.archetype == arch && it.slotKind == kind && it.toneTag == tone },
                        )
                    }
                }
            }
            // Individual beat checks with worst-case slots
            pool.forEach { beat ->
                val rendered = CompanionBeatComposer.renderBeatText(beat, quote, word, name)
                val maxLen = when (beat.slotKind) {
                    BeatSlotKind.OPEN_A, BeatSlotKind.REACT_A, BeatSlotKind.CLOSE_A -> CompanionBeatLimits.MAX_SLOT_A_CHARS
                    BeatSlotKind.OPEN_B, BeatSlotKind.CLAR_B, BeatSlotKind.BRIDGE_B -> CompanionBeatLimits.MAX_SLOT_B_CHARS
                }
                if (rendered.length > maxLen) violations += "BEAT_LEN [$lang.${beat.id}] (${rendered.length}>$maxLen): $rendered"
                if (rendered.isEmpty() || rendered.last() !in setOf('.', '!', '?')) {
                    violations += "SENTENCE_END [$lang.${beat.id}]: $rendered"
                }
                checkCommonLint("$lang.${beat.id}", lang, rendered, violations)
            }
            // Exhaustive compatible (Slot A, Slot B) matrix
            for (arch in CompanionArchetype.entries) {
                for ((kindA, kindB) in slotPairs) {
                    val asList = pool.filter { it.archetype == arch && it.slotKind == kindA }
                    val bsList = pool.filter { it.archetype == arch && it.slotKind == kindB }
                    for (a in asList) {
                        val aText = CompanionBeatComposer.renderBeatText(a, quote, word, name)
                        for (b in bsList) {
                            if (!CompanionBeatComposer.tonesCompatible(a.toneTag, b.toneTag)) continue
                            val bText = CompanionBeatComposer.renderBeatText(b, quote, word, name)
                            val composed = "$aText $bText"
                            totalRenderedPairs++
                            val tag = "$lang.${a.id}+${b.id}"
                            if (composed.length > CompanionBeatLimits.MAX_COMPOSED_CHARS) {
                                violations += "COMPOSED_LEN [$tag] (${composed.length}): $composed"
                            }
                            if (bText.firstOrNull()?.isUpperCase() != true) {
                                violations += "SLOT_B_LOWER [$tag]: $bText"
                            }
                            checkCommonLint(tag, lang, composed, violations)
                        }
                    }
                }
            }
        }
        assertTrue("Expected exhaustive pair matrix > 1000, got $totalRenderedPairs", totalRenderedPairs > 1000)
        assertEquals("Matrix lint violations (${violations.size}):\n" + violations.take(50).joinToString("\n"), 0, violations.size)
        println("BEAT_MATRIX_LINT_OK renderedPairs=$totalRenderedPairs violations=0")
    }

    @Test
    fun ninetyDayConsecutiveSimulation_zeroVerbatimRepeats_bothArchetypesAndLanguages() {
        for (lang in listOf("ru", "en")) {
            for (arch in CompanionArchetype.entries) {
                // Worst-case: fixed window (EVENING), fixed tense forecast (SOFT_RESTORE), no mystic, no recall, no name
                val fixedMemory = InMemoryCompanionMemoryRepository()
                val fixedTexts = HashSet<String>()
                val fixedHashes = HashSet<String>()
                for (day in 1L..90L) {
                    val ctx = CompanionTurnContext(
                        epochDay = day,
                        window = CompanionDayWindow.EVENING,
                        archetype = arch,
                        forecastTense = true,
                        closenessTier = ClosenessTier.EARLY_HABITS,
                        isMysticAllowed = false,
                        languageTag = lang,
                        surfaceSeed = 42L,
                    )
                    val pair = CompanionBeatComposer.composeTurn1(ctx, fixedMemory)
                    assertTrue("Repeated pairHash on day $day ($lang/$arch fixed): ${pair.pairHash}", fixedHashes.add(pair.pairHash))
                    assertTrue("Repeated text on day $day ($lang/$arch fixed): ${pair.text}", fixedTexts.add(pair.text))
                    assertTrue(pair.text.length <= CompanionBeatLimits.MAX_COMPOSED_CHARS)
                }
                assertEquals(90, fixedTexts.size)

                // Full 3-turn rotating simulation across 90 consecutive days
                val rotMemory = InMemoryCompanionMemoryRepository()
                val t1Texts = HashSet<String>()
                val t2Texts = HashSet<String>()
                val t3Texts = HashSet<String>()
                val topics = CompanionTopicKind.entries.filter { it != CompanionTopicKind.UNKNOWN }
                for (day in 1L..90L) {
                    val window = CompanionDayWindow.entries[(day % 4).toInt()]
                    val topic = topics[(day % topics.size).toInt()]
                    val ctx = CompanionTurnContext(
                        epochDay = day,
                        window = window,
                        archetype = arch,
                        forecastTense = day % 3L == 0L,
                        closenessTier = ClosenessTier.CLOSE_PRESENCE,
                        isPeakWindow = day % 5L == 0L,
                        isMysticAllowed = day % 7L == 0L,
                        languageTag = lang,
                        surfaceSeed = 99L,
                    )
                    val p1 = CompanionBeatComposer.composeTurn1(ctx, rotMemory)
                    val p2 = CompanionBeatComposer.composeTurn2(ctx, topic, memory = rotMemory)
                    val p3 = CompanionBeatComposer.composeTurn3(ctx, topic, memory = rotMemory)
                    assertTrue("T1 repeat day $day ($lang/$arch): ${p1.text}", t1Texts.add(p1.text))
                    assertTrue("T2 repeat day $day ($lang/$arch): ${p2.text}", t2Texts.add(p2.text))
                    assertTrue("T3 repeat day $day ($lang/$arch): ${p3.text}", t3Texts.add(p3.text))
                }
            }
        }
    }

    @Test
    fun composerEnforcesSanitizationGatesCooldownsAndQuietFinale() {
        assertEquals(24, CompanionBeatComposer.sanitizeQuote("  «${"а".repeat(40)}»\n\t ")!!.length)
        assertEquals(20, CompanionBeatComposer.sanitizeMirrorWord("{${"б".repeat(35)}}")!!.length)
        assertEquals(18, CompanionBeatComposer.sanitizeName("\"${"в".repeat(30)}\"")!!.length)

        val mem = InMemoryCompanionMemoryRepository()
        val recall = RecallCandidate(RecallSourceKind.OPEN_BRIDGE, "ep1", 1.0, 1L, anchorQuote = "спокойный вечер")
        val ctx = CompanionTurnContext(10L, CompanionDayWindow.MORNING, CompanionArchetype.FLOWER, false, ClosenessTier.CONNECTING_DOTS, activeRecall = recall, languageTag = "ru")
        val p1 = CompanionBeatComposer.composeTurn1(ctx, mem)
        val p1Again = CompanionBeatComposer.composeTurn1(ctx, InMemoryCompanionMemoryRepository())
        assertEquals(p1.pairHash, p1Again.pairHash)
        assertTrue(p1.usedQuote && p1.text.contains("«спокойный вечер»"))
        assertTrue(mem.getCooldown(CooldownUnitKind.OPEN_A, p1.slotAId) != null)
        assertTrue(mem.getCooldown(CooldownUnitKind.OPEN_B, p1.slotBId) != null)
        assertTrue(mem.getCooldown(CooldownUnitKind.PAIR_HASH, p1.pairHash) != null)

        val contrast = CompanionBeatComposer.composeTurn2(ctx, CompanionTopicKind.UNEXPECTED_LIFT, isContrast = true, memory = mem)
        assertFalse(contrast.text.contains("{"))
        val mirrored = CompanionBeatComposer.composeTurn2(ctx, CompanionTopicKind.LOW_ENERGY, mirrorWord = "усталость", memory = mem)
        assertTrue(mirrored.usedQuote && mirrored.text.contains("«усталость»"))

        assertEquals(CompanionActionHint.BREATHING, CompanionBeatComposer.chooseQuietFinaleAction(CompanionTopicKind.RACING_MIND, null, "ru").action)
        assertEquals(QuietFinaleKind.STAY_IN_SILENCE, CompanionBeatComposer.chooseQuietFinaleKind(CompanionTopicKind.NEED_SILENCE, "breathing"))
        assertEquals(QuietFinaleKind.SAVE_WARMTH, CompanionBeatComposer.chooseQuietFinaleKind(CompanionTopicKind.LOW_ENERGY, "warmth"))
        assertEquals(QuietFinaleKind.BREATHE_MINUTE, CompanionBeatComposer.chooseQuietFinaleKind(CompanionTopicKind.LOW_ENERGY, "breath"))
    }
}
