package app.lunarium

import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.astronomy.MoonPhaseName
import app.lunarium.domain.companion.*
import app.lunarium.domain.companion.memory.*
import app.lunarium.domain.copy.CycleTrigger
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.EnergyPolarity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * End-to-end pure-JVM tests for [CompanionWave8Bridge] and exhaustive lint over [CompanionTraitsCopy].
 */
class CompanionWave8BridgeTest {
    private val waxingMoon = MoonInfo(
        phase = 0.25, illum = 0.5, age = 7.4, nameIndex = 2,
        phaseName = MoonPhaseName.FIRST_QUARTER, waxing = true,
        prevNewMillis = 0L, nextNewMillis = 2_551_443_000L, nextFullMillis = 640_000_000L,
    )

    private fun makeCtx(
        epochDay: Int = 20_100, polarity: EnergyPolarity = EnergyPolarity.STEADY,
        phys: Int = 10, emo: Int = 10, intel: Int = 20, critical: Set<CycleTrigger> = emptySet(),
    ): DailyPersonalContext = DailyPersonalContext(
        12345L, 10_000, epochDay, 2, 8, 0.5, 14, phys, emo, intel, phys >= 0, emo >= 0, intel >= 0,
        critical, CycleTrigger.SKY_PHASE, polarity, "evening", "science", "calm", null, null, false,
    )

    private fun seedRepo(arch: CompanionArchetype = CompanionArchetype.FLOWER) = InMemoryCompanionMemoryRepository().apply {
        saveCoreState(CompanionState(awakened = true, archetype = arch, stage = 2, carePoints = 4))
    }

    private fun seedEpisode(
        id: String, day: Long, topic: String = CompanionTopicKind.UNFINISHED_TASKS.key,
        mood: String = CompanionMoodChip.BUSY_MIND.key, note: String? = null, openBridge: String? = null,
        windowKey: String = CompanionDayWindow.EVENING.key, forecastTense: Boolean = false,
    ) = MemoryEpisode(
        id, day, "2025-01-10", 5, windowKey, 10, 2, 1, "pb=1|ph=mid|em=mid|in=mid|w=$windowKey",
        0, 0, 0, forecastTense, topic, null, mood, note, emptyList(), openBridge, null, null, null, null, "flower", false, day * 1000L,
    )

    @Test
    fun turn1WeavesYesterdayMirrorWordAndOpenBridgeRecallWithoutLegacyMatchBar() {
        val repo = seedRepo()
        val ctx = makeCtx()
        val sMirror = CompanionWave8Bridge.startWave8Conversation(
            repo, ctx, waxingMoon, CompanionDayWindow.EVENING, isRu = true,
            userName = "Анна", yesterdayMirrorWord = "тишина", recordCooldowns = false,
        )
        assertTrue("Expected mirror word in Turn 1: ${sMirror.baseSession.currentTurn.text}", sMirror.baseSession.currentTurn.text.contains("тишина"))
        assertFalse(sMirror.baseSession.currentTurn.showMatchBar)
        assertNull(sMirror.activeRecall)

        repo.upsertEpisode(seedEpisode("ep_open", 20_099L, note = "долгий вечер", openBridge = "unfinished_tasks"))
        val sRecall = CompanionWave8Bridge.startWave8Conversation(
            repo, ctx, waxingMoon, CompanionDayWindow.EVENING, isRu = true, userName = "Анна", recordCooldowns = true,
        )
        assertEquals(RecallSourceKind.OPEN_BRIDGE, sRecall.activeRecall?.sourceKind)
        assertEquals("ep_open", sRecall.activeRecall?.sourceId)
        assertTrue(sRecall.baseSession.currentTurn.text.contains("долгий вечер"))
        assertFalse(sRecall.baseSession.currentTurn.showMatchBar)
    }

    @Test
    fun shortOneTwoTurnRhythm_calmClosesImmediatelyAndNuancedUsesFollowUpFamily() {
        val repo = seedRepo()
        val ctx = makeCtx()
        val s0 = CompanionWave8Bridge.startWave8Conversation(repo, ctx, waxingMoon, CompanionDayWindow.MORNING, isRu = true)

        val sCalm = CompanionWave8Bridge.advanceWave8WithOption(
            s0, CompanionReplyOption("c1", "Спокойно", CompanionMoodChip.CLEAR_CALM, CompanionTopicKind.QUIET_CALM),
            repo, ctx, waxingMoon, isRu = true,
        )
        assertTrue(sCalm.baseSession.currentTurn.isTerminal)
        assertEquals(1, sCalm.baseSession.currentTurn.turnIndex)
        assertTrue(sCalm.baseSession.currentTurn.options.isEmpty())
        assertFalse(sCalm.baseSession.currentTurn.allowFreeInput)
        assertTrue(CompanionBeatComposer.turn2OptionsForFamily(Turn2ReplyFamily.LIGHT_SUPPORT, "ru").none { it.mood == CompanionMoodChip.LOW_ENERGY })

        val sNoise = CompanionWave8Bridge.advanceWave8WithOption(
            s0, CompanionReplyOption("n1", "Дела", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.UNFINISHED_TASKS),
            repo, ctx, waxingMoon, isRu = true,
        )
        assertFalse(sNoise.baseSession.currentTurn.isTerminal)
        assertEquals(1, sNoise.baseSession.currentTurn.turnIndex)
        assertEquals(Turn2ReplyFamily.NOISE_TASKS, sNoise.turn2Family)
        assertTrue(sNoise.baseSession.currentTurn.options.all { it.id.startsWith("ru_f_noise_") })
        val sNoiseEnd = CompanionWave8Bridge.advanceWave8WithOption(sNoise, sNoise.baseSession.currentTurn.options.first(), repo, ctx, waxingMoon, isRu = true)
        assertTrue(sNoiseEnd.baseSession.currentTurn.isTerminal)
        assertEquals(2, sNoiseEnd.baseSession.currentTurn.turnIndex)

        val sFatigue = CompanionWave8Bridge.advanceWave8WithOption(
            s0, CompanionReplyOption("f1", "Усталость", CompanionMoodChip.LOW_ENERGY, CompanionTopicKind.LOW_ENERGY),
            repo, ctx, waxingMoon, isRu = true,
        )
        assertFalse(sFatigue.baseSession.currentTurn.isTerminal)
        assertEquals(Turn2ReplyFamily.FATIGUE_RESIDUE, sFatigue.turn2Family)
        assertTrue(sFatigue.baseSession.currentTurn.options.all { it.id.startsWith("ru_f_fatig_") })
    }

    @Test
    fun freeInputAlwaysReturnsOneLivingReplyTerminalWithoutStarterChips() {
        val repo = seedRepo()
        val ctx = makeCtx()
        val s0 = CompanionWave8Bridge.startWave8Conversation(repo, ctx, waxingMoon, CompanionDayWindow.EVENING, isRu = true)

        val matched = CompanionWave8Bridge.advanceWave8WithFreeInput(s0, "устал сегодня очень", repo, ctx, waxingMoon, isRu = true)
        assertTrue(matched.baseSession.currentTurn.isTerminal)
        assertEquals(1, matched.baseSession.currentTurn.turnIndex)
        assertTrue(matched.baseSession.currentTurn.options.isEmpty())
        assertFalse(matched.baseSession.currentTurn.allowFreeInput)
        assertNotNull(matched.quietFinaleAction)
        assertTrue(matched.baseSession.currentTurn.text.isNotBlank())

        val unknown = CompanionWave8Bridge.advanceWave8WithFreeInput(s0, "абракадабра странный вечер", repo, ctx, waxingMoon, isRu = true)
        assertTrue(unknown.baseSession.currentTurn.isTerminal)
        assertEquals(1, unknown.baseSession.currentTurn.turnIndex)
        assertTrue(unknown.baseSession.currentTurn.options.isEmpty())
        assertFalse(unknown.baseSession.currentTurn.allowFreeInput)
        assertNotNull(unknown.quietFinaleAction)
        assertTrue(unknown.baseSession.currentTurn.text.isNotBlank())
        assertFalse(unknown.baseSession.currentTurn.text.contains("уточнить"))

        val unkNoWord = CompanionWave8Bridge.advanceWave8WithFreeInput(s0, "?!", repo, ctx, waxingMoon, isRu = false)
        assertTrue(unkNoWord.baseSession.currentTurn.isTerminal)
        assertTrue(unkNoWord.baseSession.currentTurn.options.isEmpty())
        assertFalse(unkNoWord.baseSession.currentTurn.allowFreeInput)
    }

    @Test
    fun turn3EmitsOneQuietFinaleAndGatesHypothesisStrictlyToNewPatterns() {
        val repo = seedRepo()
        val ctx = makeCtx()
        val s0 = CompanionWave8Bridge.startWave8Conversation(repo, ctx, waxingMoon, CompanionDayWindow.EVENING, isRu = true)
        val s1 = CompanionWave8Bridge.advanceWave8WithOption(
            s0, CompanionReplyOption("t1", "Шумные мысли", CompanionMoodChip.BUSY_MIND, CompanionTopicKind.RACING_MIND),
            repo, ctx, waxingMoon, isRu = true,
        )
        val s2 = CompanionWave8Bridge.advanceWave8WithOption(s1, s1.baseSession.currentTurn.options.first(), repo, ctx, waxingMoon, isRu = true)
        assertTrue(s2.baseSession.currentTurn.isTerminal)
        assertFalse(s2.baseSession.currentTurn.showMatchBar)
        assertFalse(s2.showHypothesisCheck)
        assertEquals(CompanionActionHint.BREATHING, s2.quietFinaleAction?.action)
        assertEquals(s2.quietFinaleAction?.label, s2.quietFinaleLabel)

        val repo2 = seedRepo()
        repo2.upsertTrait(LearnedTrait(LearnedTraitKey.HARD_DAY_SUPPORT, "silence_first", 0.8, 6, 0, TraitUserStatus.AUTO, firstLearnedDay = 20_080L, updatedDay = 20_098L))
        val h0 = CompanionWave8Bridge.startWave8Conversation(repo2, ctx, waxingMoon, CompanionDayWindow.EVENING, isRu = true)
        assertEquals(RecallSourceKind.LEARNED_TRAIT, h0.activeRecall?.sourceKind)
        assertTrue(h0.isNewPatternHypothesis)
        assertFalse(h0.showHypothesisCheck)
        val h1 = CompanionWave8Bridge.advanceWave8WithFreeInput(h0, "устал сегодня очень", repo2, ctx, waxingMoon, isRu = true)
        assertTrue(h1.baseSession.currentTurn.isTerminal)
        assertTrue(h1.showHypothesisCheck)
        assertNotNull(h1.hypothesisLabels)
        assertFalse(h1.baseSession.currentTurn.showMatchBar)

        val resolved = CompanionWave8Bridge.recordHypothesisFeedback(repo2, h1, MatchVerdict.HIT, 20_100L)
        assertTrue(resolved.hypothesisResolved)
        assertEquals(20_100L, repo2.loadMicroLifeState().lastHypothesisPromptDay)
        assertEquals(7, repo2.getTrait(LearnedTraitKey.HARD_DAY_SUPPORT)!!.evidenceCount)
    }

    @Test
    fun episodePersistenceResolvesBridgesUpdatesTraitsAndSyncsCoreState() {
        val repo = seedRepo()
        for (d in 20_090L..20_094L) {
            repo.upsertEpisode(seedEpisode("ep_seed_$d", d, CompanionTopicKind.NEED_SILENCE.key, CompanionMoodChip.NEED_QUIET.key, forecastTense = true))
        }
        repo.upsertEpisode(seedEpisode("ep_bridge", 20_099L, CompanionTopicKind.UNFINISHED_TASKS.key, openBridge = "unfinished_tasks"))

        val ctx = makeCtx(polarity = EnergyPolarity.RESTORE, phys = -25)
        val s0 = CompanionWave8Bridge.startWave8Conversation(repo, ctx, waxingMoon, CompanionDayWindow.EVENING, isRu = true)
        val s1 = CompanionWave8Bridge.advanceWave8WithFreeInput(s0, "спокойно закончил проект", repo, ctx, waxingMoon, isRu = true)
        assertTrue(s1.baseSession.currentTurn.isTerminal)
        val res = CompanionWave8Bridge.recordWave8Episode(repo, s1, "2025-01-12", waxingMoon, 20_100L, CompanionDayWindow.EVENING, -25, 0, 10, isRu = true)

        assertEquals(20_100L, repo.getEpisode("ep_bridge")!!.resolvedAtEpochDay)
        assertTrue(res.state.recentEpisodes.isNotEmpty())
        assertTrue(20_100 in res.state.activeDays)
        assertEquals(6, res.state.carePoints)
        assertNotNull(repo.getTrait(LearnedTraitKey.HARD_DAY_SUPPORT))
        assertTrue(repo.countEpisodes() >= 7)
    }

    @Test
    fun warmthAfterglowGrantsQuietCareOncePerDayAndEvaluatesQuietFind() {
        val repo = seedRepo()
        repo.upsertEpisode(seedEpisode("ep_w1", 20_098L, CompanionTopicKind.SOCIAL_WARMTH.key, CompanionMoodChip.CLEAR_CALM.key))
        repo.upsertEpisode(seedEpisode("ep_w2", 20_099L, CompanionTopicKind.QUIET_CALM.key, CompanionMoodChip.CLEAR_CALM.key))

        assertEquals(5, CompanionWave8Bridge.recordWave8WarmthAfterglow(repo, 20_100L, "2025-01-12", 15, 4, CompanionDayWindow.EVENING, isFullMoon = true).carePoints)
        assertEquals(5, CompanionWave8Bridge.recordWave8WarmthAfterglow(repo, 20_100L, "2025-01-12", 15, 4, CompanionDayWindow.EVENING, isFullMoon = true).carePoints)
        assertEquals(20_100L, repo.loadMicroLifeState().lastWarmthEpochDay)

        val finds = repo.listMilestones(SharedMilestoneKind.QUIET_FIND)
        assertEquals(1, finds.size)
        val snap = CompanionWave8Bridge.buildRoomSnapshot(repo, 20_100L, CompanionDayWindow.EVENING, false, true, false, userName = "Мария")
        assertTrue(snap.microState.warmthAfterglowActive && snap.microState.hasUnreadQuietFind)
        assertEquals(ClosenessTier.FIRST_MEETING, snap.closenessTier)
        assertEquals("Мария", snap.userName)

        CompanionWave8Bridge.recordQuietFindFeedback(repo, finds.first().milestoneId, resonates = true, todayEpochDay = 20_100L)
        assertTrue(repo.getMilestone(finds.first().milestoneId)!!.acknowledged)
        assertNull(repo.loadMicroLifeState().unreadQuietFindId)
    }

    @Test
    fun recordQuietFindFeedbackUpdatesTraitConfidenceForResonatesTrueAndFalse() {
        val repo = seedRepo()
        repo.upsertTrait(LearnedTrait(LearnedTraitKey.DOMINANT_SENSITIVITY, "physical", 0.7, 5, 1, firstLearnedDay = 20_080L, updatedDay = 20_099L))
        repo.upsertMilestone(SharedMilestone(milestoneId = "qf_fm_1", kind = SharedMilestoneKind.QUIET_FIND, epochDay = 20_100L, ymd = "2025-01-12", lunarDay = 15, phaseIndex = 4, topicKey = CompanionQuietFindsEngine.TRIGGER_FULL_MOON, summaryNote = "note", acknowledged = false))
        repo.upsertMilestone(SharedMilestone(milestoneId = "qf_fm_2", kind = SharedMilestoneKind.QUIET_FIND, epochDay = 20_104L, ymd = "2025-01-16", lunarDay = 19, phaseIndex = 5, topicKey = CompanionQuietFindsEngine.TRIGGER_FULL_MOON, summaryNote = "note", acknowledged = false))

        CompanionWave8Bridge.recordQuietFindFeedback(repo, "qf_fm_1", resonates = true, todayEpochDay = 20_100L)
        assertTrue(repo.getMilestone("qf_fm_1")!!.acknowledged)
        assertEquals(6, repo.getTrait(LearnedTraitKey.DOMINANT_SENSITIVITY)!!.evidenceCount)

        CompanionWave8Bridge.recordQuietFindFeedback(repo, "qf_fm_2", resonates = false, todayEpochDay = 20_104L)
        assertTrue(repo.getMilestone("qf_fm_2")!!.acknowledged)
        assertEquals(3, repo.getTrait(LearnedTraitKey.DOMINANT_SENSITIVITY)!!.counterEvidenceCount)
    }

    @Test
    fun traitControlsConfirmHideResetAndResetAll() {
        val repo = seedRepo()
        repo.upsertTrait(LearnedTrait(LearnedTraitKey.HARD_DAY_SUPPORT, "silence_first", 0.7, 5, 1, firstLearnedDay = 20_080L, updatedDay = 20_099L))
        repo.upsertTrait(LearnedTrait(LearnedTraitKey.DIALOGUE_PACE, "brief_quiet", 0.72, 6, 1, firstLearnedDay = 20_080L, updatedDay = 20_099L))

        assertEquals(TraitUserStatus.PINNED, CompanionWave8Bridge.confirmTrait(repo, LearnedTraitKey.HARD_DAY_SUPPORT, 20_100L)!!.userStatus)
        val overridden = CompanionWave8Bridge.overrideTraitValue(repo, LearnedTraitKey.HARD_DAY_SUPPORT, "grounding_steps", 20_101L)
        assertEquals("grounding_steps", overridden.traitValue)
        assertEquals(TraitUserStatus.PINNED, overridden.userStatus)
        assertEquals(1.0, overridden.confidence, 0.0)
        assertEquals("grounding_steps", repo.getTrait(LearnedTraitKey.HARD_DAY_SUPPORT)!!.traitValue)
        val hidden = CompanionWave8Bridge.hideTrait(repo, LearnedTraitKey.DIALOGUE_PACE, 20_100L)!!
        assertEquals(TraitUserStatus.MUTED, hidden.userStatus)
        assertFalse(hidden.isActiveForSpeech(20_100L))

        CompanionWave8Bridge.resetTrait(repo, LearnedTraitKey.HARD_DAY_SUPPORT)
        assertNull(repo.getTrait(LearnedTraitKey.HARD_DAY_SUPPORT))
        assertNotNull(repo.getTrait(LearnedTraitKey.DIALOGUE_PACE))
        CompanionWave8Bridge.resetAllTraits(repo)
        assertTrue(repo.listTraits().isEmpty())
    }

    @Test
    fun traitsCopyPassesD13AndRussianStyleLint() {
        val ellipsis = Regex("""(\.\.\.|…)""")
        val capVy = Regex("""(?<![\p{L}])(Вы|Ваш|Вашего|Ваше|Вашим|Вам|Вас|Ваши|Ваших|Вашу|Вашей)(?![\p{L}])""")
        val cliche = Regex("""(?iu)(сумерк\p{L}*|послевкуси\p{L}*|эмоциональн\p{L}*\s+фон\p{L}*|перезагрузк\p{L}*|ресурс\p{L}*|фокус\p{L}*|чек-?ин|инсайт|фидб[эе]к|считыва\p{L}*|таро|аркан\p{L}*|оффлайн|стрик|уровень|\bxp\b|\bstreak\b|\blevel\b|\bgrind\b)""")
        val violations = mutableListOf<String>()

        for (isRu in listOf(true, false)) {
            val lang = if (isRu) "ru" else "en"
            for ((k, text) in CompanionTraitsCopy.allCopyStrings(isRu)) {
                if (text.isBlank()) violations += "BLANK [$lang.$k]"
                if (text.contains('%')) violations += "PERCENT [$lang.$k]: $text"
                if (ellipsis.containsMatchIn(text)) violations += "ELLIPSIS [$lang.$k]: $text"
                if (cliche.containsMatchIn(text)) violations += "CLICHE [$lang.$k]: $text"
                if (isRu) capVy.findAll(text).firstOrNull { m ->
                    val before = text.substring(0, m.range.first).trimEnd()
                    before.isNotEmpty() && before.last() !in setOf('.', '!', '?', '«', '"', '—', ':', '\n')
                }?.let { violations += "CAP_VY(${it.value}) [$lang.$k]: $text" }
            }
        }
        assertEquals("Память", CompanionTraitsCopy.memoryTitle(true))
        assertEquals("Memory", CompanionTraitsCopy.memoryTitle(false))
        assertEquals("Что я замечаю в вас", CompanionTraitsCopy.memorySubtitle(true))
        assertEquals("What I notice about you", CompanionTraitsCopy.memorySubtitle(false))
        assertEquals(CompanionQuietFindsEngine.ALL_TRIGGERS.size, CompanionQuietFindsEngine.ALL_TRIGGERS.map { CompanionTraitsCopy.quietFindTitle(it, true) }.distinct().size)
        assertEquals("Copy lint violations:\n" + violations.joinToString("\n"), 0, violations.size)
    }

    @Test
    fun roomSnapshotExposesSevenStageProgressAndWarmthDoesNotLeapOnDayOne() {
        val repo = InMemoryCompanionMemoryRepository().apply {
            saveCoreState(CompanionState(awakened = true, archetype = CompanionArchetype.FLOWER, stage = 1, carePoints = 5, activeDays = emptySet()))
        }
        val afterWarmth = CompanionWave8Bridge.recordWave8WarmthAfterglow(
            repo, 20_100L, "2025-01-12", 15, 4, CompanionDayWindow.EVENING, isFullMoon = false,
        )
        assertEquals(6, afterWarmth.carePoints)
        assertEquals(1, afterWarmth.stage)
        val snap = CompanionWave8Bridge.buildRoomSnapshot(repo, 20_100L, CompanionDayWindow.EVENING, false, false, false)
        assertEquals(CompanionEngine.stageProgressFraction(afterWarmth), snap.stageProgressFraction, 1e-5f)
        assertEquals(CompanionEngine.daysLeftForNextStageHint(afterWarmth), snap.daysLeftForNextStage)
        assertEquals(3, snap.daysLeftForNextStage)
        assertTrue(snap.stageProgressFraction > 0.5f && snap.stageProgressFraction < 1f)
    }

    @Test
    fun startWave8PairsLinkedScenarioQuestionAndMatchingChipsAcrossVisits() {
        val fullMoon = waxingMoon.copy(nameIndex = 4, illum = 0.99, age = 14.8, phaseName = MoonPhaseName.FULL_MOON)
        val repo = seedRepo()
        for (isRu in listOf(true, false)) {
            val seenQuestions = mutableSetOf<String>()
            val seenChipSets = mutableSetOf<List<String>>()
            val windows = listOf(CompanionDayWindow.MORNING, CompanionDayWindow.DAY, CompanionDayWindow.EVENING, CompanionDayWindow.MIDNIGHT)
            for (win in windows) {
                for (tense in listOf(false, true)) {
                    for (isFull in listOf(false, true)) {
                        for (day in 20_200..20_203) {
                            val ctx = makeCtx(
                                epochDay = day,
                                polarity = if (tense) EnergyPolarity.RESTORE else EnergyPolarity.STEADY,
                                phys = if (tense) -30 else 10,
                            )
                            val moon = if (isFull) fullMoon else waxingMoon
                            val expected = CompanionOpeningScenarios.pick(win, tense, isFull, day + 0, isRu)
                            val s = CompanionWave8Bridge.startWave8Conversation(repo, ctx, moon, win, isRu = isRu, recordCooldowns = false)
                            val turn = s.baseSession.currentTurn
                            assertTrue("Expected '${expected.question}' at end of '${turn.text}'", turn.text.endsWith(expected.question))
                            assertEquals(expected.options, turn.options)
                            assertTrue("Turn 1 exceeded max chars: ${turn.text.length}", turn.text.length <= CompanionBeatLimits.MAX_COMPOSED_CHARS)
                            assertFalse(turn.text.lowercase().contains("в этой комнате сейчас тихо"))
                            assertFalse(turn.text.lowercase().contains("this room feels unhurried"))
                            seenQuestions += expected.question
                            seenChipSets += turn.options.map { it.label }
                        }
                    }
                }
            }
            assertEquals("Expected all 6 linked questions in Wave 8 (isRu=$isRu)", 6, seenQuestions.size)
            assertEquals("Expected 6 distinct chip sets in Wave 8 (isRu=$isRu)", 6, seenChipSets.size)
        }
    }
}
