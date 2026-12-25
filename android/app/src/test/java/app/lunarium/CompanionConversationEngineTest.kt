package app.lunarium

import app.lunarium.data.CompanionBackupCodec
import app.lunarium.data.CompanionEpisodeCodec
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.astronomy.MoonPhaseName
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.companion.CompanionActionHint
import app.lunarium.domain.companion.CompanionArchetype
import app.lunarium.domain.companion.CompanionConversationBranchesEn
import app.lunarium.domain.companion.CompanionConversationBranchesRu
import app.lunarium.domain.companion.CompanionConversationEngine
import app.lunarium.domain.companion.CompanionConversationOpeningsEn
import app.lunarium.domain.companion.CompanionConversationOpeningsRu
import app.lunarium.domain.companion.CompanionDayWindow
import app.lunarium.domain.companion.CompanionDialogueEngine
import app.lunarium.domain.companion.CompanionEngine
import app.lunarium.domain.companion.CompanionEpisodeMemory
import app.lunarium.domain.companion.CompanionMoodChip
import app.lunarium.domain.companion.CompanionState
import app.lunarium.domain.companion.CompanionTopicKind
import app.lunarium.domain.companion.CompanionTopicMatcher
import app.lunarium.domain.companion.MatchVerdict
import app.lunarium.domain.copy.CycleTrigger
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.EnergyPolarity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanionConversationEngineTest {
    private val moon = MoonInfo(
        phase = 0.25, illum = 0.5, age = 7.4, nameIndex = 2,
        phaseName = MoonPhaseName.FIRST_QUARTER, waxing = true,
        prevNewMillis = 0L, nextNewMillis = 2_551_443_000L, nextFullMillis = 640_000_000L,
    )

    private fun ctx(
        day: Int,
        mode: PerceptionMode = PerceptionMode.RHYTHM,
        polarity: EnergyPolarity = EnergyPolarity.STEADY,
        phys: Int = 10,
        emo: Int = 10,
    ) = DailyPersonalContext(
        personSeed = 999L, birthEpochDay = 9_000, localEpochDay = day,
        phaseIndex = 2, lunarDay = 8, illumination = 0.5, daysToReturn = 12,
        physicalPct = phys, emotionalPct = emo, intellectualPct = 15,
        physicalRising = true, emotionalRising = true, intellectualRising = true,
        criticalChannels = emptySet(), dominantTrigger = CycleTrigger.SKY_PHASE,
        polarity = polarity, windowKey = "evening",
        perceptionModeKey = mode.key, voiceKey = GuidanceVoice.WARM.key,
        calibrationStateKey = null, dailyArcanaIndex = if (mode == PerceptionMode.MYSTIC) 5 else null,
        dailyArcanaIsCrisis = false,
    )

    private fun awakened(arch: CompanionArchetype = CompanionArchetype.FLOWER): CompanionState =
        CompanionEngine.awaken(CompanionState(), arch, 20_400, "2026-11-08", 8, 2, 10, 10, 15)

    private fun start(
        state: CompanionState,
        day: Int,
        window: CompanionDayWindow,
        isRu: Boolean = true,
        mode: PerceptionMode = PerceptionMode.RHYTHM,
        polarity: EnergyPolarity = EnergyPolarity.STEADY,
        phys: Int = 10,
    ) = CompanionConversationEngine.startConversation(
        state = state, ctx = ctx(day, mode, polarity, phys), moon = moon, window = window,
        isRu = isRu, yesterdayMirrorWord = null, wakingFromSleep = false, newStageMilestone = null,
        baseSelection = CompanionDialogueEngine.selectDialogue(state, ctx(day, mode, polarity, phys), moon, window, isRu, null, false, null),
    )

    @Test
    fun poolSizesAndArchetypeDistinctnessMeetWave7AContracts() {
        assertTrue(CompanionConversationOpeningsRu.POOL.freshHooks.size >= 32)
        assertTrue(CompanionConversationOpeningsEn.POOL.freshHooks.size >= 32)
        assertTrue(CompanionConversationBranchesRu.POOL.turn3Closures.size >= 40)
        assertTrue(CompanionConversationBranchesEn.POOL.turn3Closures.size >= 40)
        assertEquals(10, CompanionConversationOpeningsRu.POOL.recallTemplates.filter { it.archetype == CompanionArchetype.FLOWER }.size)
        assertEquals(10, CompanionConversationOpeningsRu.POOL.recallTemplates.filter { it.archetype == CompanionArchetype.CRYSTAL }.size)
        assertEquals(10, CompanionConversationOpeningsEn.POOL.recallTemplates.filter { it.archetype == CompanionArchetype.FLOWER }.size)
        assertEquals(10, CompanionConversationOpeningsEn.POOL.recallTemplates.filter { it.archetype == CompanionArchetype.CRYSTAL }.size)

        // Flower vs Crystal Turn-1 / Turn-2 / contrast / silence are distinct.
        val fl = start(awakened(CompanionArchetype.FLOWER), 20_410, CompanionDayWindow.EVENING)
        val cr = start(awakened(CompanionArchetype.CRYSTAL), 20_410, CompanionDayWindow.EVENING)
        assertNotEquals(fl.currentTurn.text, cr.currentTurn.text)
        assertNotEquals(CompanionConversationBranchesRu.POOL.contrastFlower, CompanionConversationBranchesRu.POOL.contrastCrystal)
        assertNotEquals(CompanionConversationBranchesRu.POOL.silenceCloseFlower, CompanionConversationBranchesRu.POOL.silenceCloseCrystal)
    }

    @Test
    fun fourteenConsecutiveDaysHaveZeroRepeatedTurn1PromptIds_rotatingAndPinnedWindow() {
        val windows = CompanionDayWindow.entries
        for (isRu in listOf(true, false)) {
            var rotating = awakened(CompanionArchetype.FLOWER)
            val seenRotating = mutableSetOf<String>()
            for (d in 0 until 14) {
                val day = 20_500 + d
                val session = start(rotating, day, windows[d % windows.size], isRu = isRu)
                assertTrue("Repeated Turn-1 ID (rotating isRu=$isRu day=$d): ${session.currentTurn.promptId}", seenRotating.add(session.currentTurn.promptId))
                rotating = rotating.copy(recentDialogueIds = CompanionEpisodeCodec.appendUsedPromptIds(rotating.recentDialogueIds, listOf(session.currentTurn.promptId)))
            }
            assertEquals(14, seenRotating.size)

            // Even pinned to a single window for 14 straight days with allowArcanaBridge=false!
            var pinned = awakened(CompanionArchetype.CRYSTAL)
            val seenPinned = mutableSetOf<String>()
            for (d in 0 until 14) {
                val day = 20_600 + d
                val session = start(pinned, day, CompanionDayWindow.EVENING, isRu = isRu, mode = PerceptionMode.SCIENCE)
                assertTrue("Repeated Turn-1 ID (pinned isRu=$isRu day=$d): ${session.currentTurn.promptId}", seenPinned.add(session.currentTurn.promptId))
                pinned = pinned.copy(recentDialogueIds = CompanionEpisodeCodec.appendUsedPromptIds(pinned.recentDialogueIds, listOf(session.currentTurn.promptId)))
            }
            assertEquals(14, seenPinned.size)
        }
    }

    @Test
    fun episodicRecallWorksFor1_2_And4DaysAgoIncludingUserNoteWeaving() {
        val today = 20_520
        val phaseBucket = CompanionConversationEngine.lunarPhaseBucket(moon.nameIndex)
        for ((age, expectedPrefixRu, expectedPrefixEn) in listOf(
            Triple(1, "Вчера", "Yesterday"),
            Triple(2, "Позавчера", "Two days ago"),
            Triple(4, "Пару дней назад", "A couple days ago"),
        )) {
            val ep = CompanionEpisodeMemory(
                id = "ep_age_$age", epochDay = today - age, ymd = "2026-12-20", windowKey = "evening",
                lunarPhaseBucket = phaseBucket, topicKey = CompanionTopicKind.HEAVY_TALK.key,
                moodKey = CompanionMoodChip.BUSY_MIND.key, archetypeKey = CompanionArchetype.FLOWER.key,
                userNote = "непростой звонок", bridgePromptKey = "heavy_talk", closed = false,
            )
            val st = awakened(CompanionArchetype.FLOWER).copy(recentEpisodes = listOf(ep))
            val ruSess = start(st, today, CompanionDayWindow.EVENING, isRu = true)
            assertEquals(ep.id, ruSess.recalledEpisode?.id)
            assertTrue("Expected '$expectedPrefixRu' in '${ruSess.currentTurn.text}'", ruSess.currentTurn.text.startsWith(expectedPrefixRu))
            assertTrue(ruSess.currentTurn.text.contains("«непростой звонок»"))

            val enSess = start(st, today, CompanionDayWindow.EVENING, isRu = false)
            assertTrue("Expected '$expectedPrefixEn' in '${enSess.currentTurn.text}'", enSess.currentTurn.text.startsWith(expectedPrefixEn))
            assertTrue(enSess.currentTurn.text.contains("\"непростой звонок\""))
        }

        // 8..21 day recall only triggers on matching lunar phase bucket.
        val oldMismatch = CompanionEpisodeMemory("ep_old_m", today - 12, "2026-12-01", "evening", (phaseBucket + 2) % 4, "hard_choice", "busy_mind", "flower", closed = false)
        assertNull(CompanionTopicMatcher.findBestRecallEpisode(listOf(oldMismatch), today, phaseBucket, CompanionDayWindow.EVENING, emptyList(), emptyMap()))
        val oldMatch = oldMismatch.copy(id = "ep_old_ok", lunarPhaseBucket = phaseBucket)
        assertNotNull(CompanionTopicMatcher.findBestRecallEpisode(listOf(oldMatch), today, phaseBucket, CompanionDayWindow.EVENING, emptyList(), emptyMap()))
    }

    @Test
    fun ruAndEnTopicMatcher_matchesAll10Topics_andFallsBackHonestly() {
        val samples = mapOf(
            CompanionTopicKind.UNFINISHED_TASKS to listOf("недоделанные дела висят", "too many unfinished tasks"),
            CompanionTopicKind.HEAVY_TALK to listOf("тяжелый разговор утром", "had a tense argument today"),
            CompanionTopicKind.LOW_ENERGY to listOf("совсем нет сил и устал", "feeling drained and exhausted"),
            CompanionTopicKind.RACING_MIND to listOf("мысли крутятся тревожно", "mind is racing and anxious"),
            CompanionTopicKind.QUIET_CALM to listOf("сегодня спокойно и ровно", "calm and steady evening"),
            CompanionTopicKind.UNEXPECTED_LIFT to listOf("вдруг легко и прилив сил", "unexpected surge and relieved"),
            CompanionTopicKind.HARD_CHOICE to listOf("непростое решение и сомнения", "torn by a hard decision"),
            CompanionTopicKind.NEED_SILENCE to listOf("хочется тишины и покоя", "just need quiet stillness"),
            CompanionTopicKind.MIXED_WAVES to listOf("день идет волнами и качели", "mixed up and down day"),
            CompanionTopicKind.SOCIAL_WARMTH to listOf("встреча с друзьями и поддержка", "warm dinner with close friends"),
        )
        samples.forEach { (expected, inputs) ->
            inputs.forEach { raw ->
                assertEquals("Failed matching '$raw'", expected, CompanionTopicMatcher.matchTopic(raw))
            }
        }
        assertEquals(CompanionTopicKind.UNKNOWN, CompanionTopicMatcher.matchTopic("абвгд 12345 xyz"))
        assertEquals(CompanionTopicKind.UNKNOWN, CompanionTopicMatcher.matchTopic("   "))

        val excerpt = CompanionTopicMatcher.sanitizeUserExcerpt("  «очень\nдлинная   цитата про вчерашний вечерний дождь и зонт на полке»  ")
        assertNotNull(excerpt)
        assertTrue(excerpt!!.length <= CompanionTopicMatcher.MAX_EXCERPT_CHARS)
        assertFalse(excerpt.contains('«') || excerpt.contains('»') || excerpt.contains('\n'))

        // Honest Turn-2 fallback on unknown free input.
        val st = awakened(CompanionArchetype.CRYSTAL)
        val s1 = start(st, 20_530, CompanionDayWindow.EVENING, isRu = true)
        val s2 = CompanionConversationEngine.advanceWithFreeInput(s1, "хрмф 777", st, ctx(20_530), moon, isRu = true)
        assertEquals(1, s2.currentTurn.turnIndex)
        assertFalse(s2.currentTurn.isTerminal)
        assertEquals(CompanionConversationBranchesRu.POOL.unknownFallbackCrystal, s2.currentTurn.text)
    }

    @Test
    fun silenceClosesInTwoTurns_normalAndContrastCloseInThree_andTarotIsGated() {
        val st = awakened(CompanionArchetype.FLOWER)
        val s1 = start(st, 20_540, CompanionDayWindow.EVENING, polarity = EnergyPolarity.RESTORE, phys = -30)
        assertTrue(s1.forecastTense)

        val silBase = (20_540..20_546).map { start(st, it, CompanionDayWindow.EVENING, polarity = EnergyPolarity.RESTORE, phys = -30) }
            .first { it.currentTurn.options.any { opt -> opt.closesImmediately } }
        val silOpt = silBase.currentTurn.options.first { it.closesImmediately }
        val silEnd = CompanionConversationEngine.advanceWithOption(silBase, silOpt, st, ctx(20_540), moon, isRu = true)
        assertTrue(silEnd.currentTurn.isTerminal)
        assertEquals(1, silEnd.currentTurn.turnIndex)
        assertEquals(CompanionActionHint.SILENCE, silEnd.currentTurn.recommendedAction)
        assertTrue(silEnd.currentTurn.showMatchBar)

        // Contrast Turn-2 when user feels bright against tense forecast, then Turn-3 terminal closure.
        val liftBase = (20_540..20_546).map { start(st, it, CompanionDayWindow.EVENING, polarity = EnergyPolarity.RESTORE, phys = -30) }
            .first { it.currentTurn.options.any { opt -> opt.contrastWithForecast } }
        val liftOpt = liftBase.currentTurn.options.first { it.contrastWithForecast }
        val s2 = CompanionConversationEngine.advanceWithOption(liftBase, liftOpt, st, ctx(20_540, polarity = EnergyPolarity.RESTORE), moon, isRu = true)
        assertEquals(CompanionConversationBranchesRu.POOL.contrastFlower, s2.currentTurn.text)
        assertFalse(s2.currentTurn.isTerminal)
        val s3 = CompanionConversationEngine.advanceWithOption(s2, s2.currentTurn.options.first(), st, ctx(20_540, mode = PerceptionMode.RHYTHM), moon, isRu = true)
        assertTrue(s3.currentTurn.isTerminal)
        assertEquals(2, s3.currentTurn.turnIndex)
        assertTrue(s3.currentTurn.showMatchBar)

        // allowArcanaBridge == false NEVER recommends TAROT even for HARD_CHOICE across all modes & seeds.
        val hardOpt = s1.currentTurn.options.first().copy(topic = CompanionTopicKind.HARD_CHOICE, contrastWithForecast = false)
        for (mode in listOf(PerceptionMode.SCIENCE, PerceptionMode.RHYTHM)) {
            for (d in 20_550..20_590) {
                val base = start(awakened(CompanionArchetype.FLOWER), d, CompanionDayWindow.EVENING, mode = mode)
                val mid = CompanionConversationEngine.advanceWithOption(base, hardOpt, st, ctx(d, mode), moon, isRu = true)
                val end = CompanionConversationEngine.advanceWithOption(mid, mid.currentTurn.options.first().copy(topic = CompanionTopicKind.HARD_CHOICE), st, ctx(d, mode), moon, isRu = true)
                assertNotEquals("TAROT leaked in mode=$mode day=$d", CompanionActionHint.TAROT, end.currentTurn.recommendedAction)
            }
        }
    }

    @Test
    fun episodePersistenceCap_topicAffinityClamp_andJsonRoundTrip() {
        var scores = mapOf<String, Int>()
        repeat(10) { scores = CompanionEpisodeCodec.nudgeTopicAffinity(scores, "heavy_talk", MatchVerdict.HIT) }
        assertEquals(CompanionEpisodeCodec.MAX_TOPIC_AFFINITY, scores["heavy_talk"])
        repeat(20) { scores = CompanionEpisodeCodec.nudgeTopicAffinity(scores, "low_energy", MatchVerdict.MISS) }
        assertEquals(CompanionEpisodeCodec.MIN_TOPIC_AFFINITY, scores["low_energy"])
        scores = CompanionEpisodeCodec.nudgeTopicAffinity(scores, "quiet_calm", MatchVerdict.PARTIAL)
        assertEquals(1, scores["quiet_calm"])

        val st = awakened(CompanionArchetype.CRYSTAL)
        val s1 = start(st, 20_600, CompanionDayWindow.EVENING)
        val s2 = CompanionConversationEngine.advanceWithFreeInput(s1, "устал и нет сил", st, ctx(20_600), moon, isRu = true)
        val s3 = CompanionConversationEngine.advanceWithOption(s2, s2.currentTurn.options.first(), st, ctx(20_600), moon, isRu = true)
        val ep = CompanionConversationEngine.buildEpisodeToPersist(s3, 20_600, 1, "2026-12-24")
        assertEquals(CompanionTopicKind.LOW_ENERGY.key, ep.topicKey)
        assertEquals("устал и нет сил", ep.userNote)

        var list = emptyList<CompanionEpisodeMemory>()
        for (i in 1..65) {
            list = CompanionEpisodeCodec.appendEpisode(list, ep.copy(id = "e_$i", epochDay = 20_600 + i), resolvedEpisodeId = if (i == 2) "e_1" else null)
        }
        assertEquals(CompanionState.MAX_RECENT_EPISODES, list.size)
        assertEquals("e_6", list.first().id)
        assertEquals("e_65", list.last().id)

        val encoded = CompanionBackupCodec.encodeJson(st.copy(recentEpisodes = list, topicAffinityScores = scores))
        val decoded = CompanionBackupCodec.decodeJson(encoded)!!
        assertEquals(list, decoded.recentEpisodes)
        assertEquals(scores, decoded.topicAffinityScores)
    }

    @Test
    fun sixLinkedScenariosRotateAndMatchQuestionsWithoutQuietRoomClaims() {
        val bannedQuietClaims = listOf(
            "в этой комнате сейчас тихо и неторопливо",
            "this room feels unhurried and calm right now",
            "ночью вокруг тише",
            "everything is quieter at night",
            "ночь тихая",
            "night is quiet",
        )
        for (isRu in listOf(true, false)) {
            val scenarios = app.lunarium.domain.companion.CompanionOpeningScenarios.all(isRu)
            assertEquals(6, scenarios.size)
            assertEquals(6, scenarios.map { it.id }.toSet().size)
            assertEquals(6, scenarios.map { it.question }.toSet().size)
            assertEquals(6, scenarios.map { it.options.map { o -> o.label } }.toSet().size)
            scenarios.forEach { sc ->
                assertEquals(4, sc.options.size)
                assertEquals(4, sc.options.map { it.label }.toSet().size)
                sc.options.forEach { opt -> assertTrue("Chip > 28 chars: ${opt.label}", opt.label.length <= 28) }
            }
            val seenIds = mutableSetOf<String>()
            val seenOptionLists = mutableSetOf<List<String>>()
            for (win in CompanionDayWindow.entries) {
                for (tense in listOf(false, true)) {
                    for (fullMoon in listOf(false, true)) {
                        for (day in 20_700..20_704) {
                            val sc = app.lunarium.domain.companion.CompanionOpeningScenarios.pick(win, tense, fullMoon, day, isRu)
                            seenIds += sc.id
                            seenOptionLists += sc.options.map { it.label }
                            val st = awakened(CompanionArchetype.FLOWER)
                            val sess = start(
                                st, day, win, isRu = isRu,
                                polarity = if (tense) EnergyPolarity.RESTORE else EnergyPolarity.STEADY,
                                phys = if (tense) -30 else 10,
                            )
                            val textLower = sess.currentTurn.text.lowercase()
                            bannedQuietClaims.forEach { bad -> assertFalse("Found '$bad' in '${sess.currentTurn.text}'", textLower.contains(bad)) }
                            assertTrue(sess.currentTurn.text.endsWith("?"))
                            assertEquals(4, sess.currentTurn.options.size)
                        }
                    }
                }
            }
            assertEquals("Expected all 6 scenarios reachable for isRu=$isRu", 6, seenIds.size)
            assertEquals("Expected 6 distinct chip sets for isRu=$isRu", 6, seenOptionLists.size)
        }
        val allRuBeats = app.lunarium.domain.companion.CompanionBeatPoolsRu.BEATS.map { it.text.lowercase() } +
            CompanionConversationOpeningsRu.POOL.freshHooks.map { it.text.lowercase() }
        val allEnBeats = app.lunarium.domain.companion.CompanionBeatPoolsEn.BEATS.map { it.text.lowercase() } +
            CompanionConversationOpeningsEn.POOL.freshHooks.map { it.text.lowercase() }
        (allRuBeats + allEnBeats).forEach { line ->
            bannedQuietClaims.forEach { bad -> assertFalse("Banned quiet-room copy leaked: $line", line.contains(bad)) }
        }
    }
}
