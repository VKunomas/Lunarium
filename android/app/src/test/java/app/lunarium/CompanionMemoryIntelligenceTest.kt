package app.lunarium

import app.lunarium.domain.companion.CompanionDayWindow
import app.lunarium.domain.companion.CompanionMoodChip
import app.lunarium.domain.companion.CompanionState
import app.lunarium.domain.companion.CompanionTopicKind
import app.lunarium.domain.companion.MatchVerdict
import app.lunarium.domain.companion.memory.ClosenessTier
import app.lunarium.domain.companion.memory.CompanionMemoryLimits
import app.lunarium.domain.companion.memory.CompanionMicroLifeState
import app.lunarium.domain.companion.memory.CompanionPatternMiner
import app.lunarium.domain.companion.memory.CompanionQuietFindsEngine
import app.lunarium.domain.companion.memory.CompanionRecallRanker
import app.lunarium.domain.companion.memory.CompanionTraitLearner
import app.lunarium.domain.companion.memory.CooldownUnitKind
import app.lunarium.domain.companion.memory.InMemoryCompanionMemoryRepository
import app.lunarium.domain.companion.memory.LearnedTrait
import app.lunarium.domain.companion.memory.LearnedTraitKey
import app.lunarium.domain.companion.memory.MemoryEpisode
import app.lunarium.domain.companion.memory.RecallSourceKind
import app.lunarium.domain.companion.memory.RecurringPatternKind
import app.lunarium.domain.companion.memory.SharedMilestone
import app.lunarium.domain.companion.memory.SharedMilestoneKind
import app.lunarium.domain.companion.memory.TraitUserStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanionMemoryIntelligenceTest {
    private fun ep(
        id: String,
        day: Long,
        dow: Int = 2,
        window: String = CompanionDayWindow.EVENING.key,
        bucket: Int = 1,
        bio: String = "p1_e0_i1",
        phys: Int? = 20,
        emo: Int? = -15,
        intel: Int? = 60,
        tense: Boolean = false,
        topic: String = CompanionTopicKind.UNFINISHED_TASKS.key,
        mood: String = CompanionMoodChip.BUSY_MIND.key,
        note: String? = null,
        openBridge: String? = null,
        silence: Boolean = false,
    ): MemoryEpisode {
        val kws = CompanionPatternMiner.extractEpisodeKeywords(note, id, day)
        return MemoryEpisode(
            episodeId = id, epochDay = day, ymd = "2026-12-${((day.mod(28L)) + 1L).toString().padStart(2, '0')}",
            dayOfWeek = dow, windowKey = window, lunarDay = ((day.mod(29L)) + 1L).toInt(),
            phaseIndex = (bucket * 2) % 8, lunarPhaseBucket = bucket, bioSignature = bio,
            physPct = phys, emoPct = emo, intelPct = intel, forecastTense = tense,
            topicKind = topic, moodChip = mood, userNote = note,
            extractedKeywords = kws.map { it.stem }, openBridge = openBridge,
            archetypeKey = "flower", silenceRequested = silence, createdMillis = day * 86_400_000L,
        )
    }

    @Test
    fun stemmerFiltersStopWordsShortTokensAndNormalizesRuEn() {
        val ru = CompanionPatternMiner.extractKeywords("сегодня после тяжёлой встречи стало очень спокойно 2026")
        assertTrue(ru.none { it.surfaceWord in setOf("сегодня", "после", "стало", "очень", "2026") })
        assertTrue(ru.any { it.stem.startsWith("встреч") })
        assertTrue(ru.all { it.stem.length >= CompanionPatternMiner.MIN_KEYWORD_LENGTH })

        val en = CompanionPatternMiner.extractKeywords("after meeting there were morning deadlines and running thoughts")
        assertTrue(en.none { it.surfaceWord in setOf("after", "there", "were", "and") })
        assertTrue(en.any { it.stem.startsWith("meet") })
        assertTrue(en.any { it.stem.startsWith("deadline") })
    }

    @Test
    fun patternMinerBuildsAllFourKindsPreservesFeedbackAndRespectsCap() {
        val repo = InMemoryCompanionMemoryRepository()
        val days = listOf(10L, 17L, 24L)
        days.forEachIndexed { idx, d ->
            val e1 = ep("t-$idx", d, dow = 1, window = "evening", bucket = 2, bio = "p0_e-1_i1",
                topic = CompanionTopicKind.UNFINISHED_TASKS.key, note = "deadline встреча проект отчёт")
            repo.upsertEpisode(e1, CompanionPatternMiner.extractEpisodeKeywords(e1.userNote, e1.episodeId, d))
            val e2 = ep("r-$idx", d + 1L, dow = 2, window = "morning", bucket = 2, bio = "p1_e1_i1",
                topic = CompanionTopicKind.QUIET_CALM.key, mood = CompanionMoodChip.CLEAR_CALM.key, note = "спокойное утро")
            repo.upsertEpisode(e2, CompanionPatternMiner.extractEpisodeKeywords(e2.userNote, e2.episodeId, d + 1L))
        }
        val threads = CompanionPatternMiner.rebuildThreads(repo, todayEpochDay = 26L)
        val kinds = threads.map { it.patternKind }.toSet()
        assertTrue(RecurringPatternKind.TEMPORAL_CLUSTER in kinds)
        assertTrue(RecurringPatternKind.TOPIC_SEQUENCE in kinds)
        assertTrue(RecurringPatternKind.PHASE_BIO_MOTIF in kinds)
        assertTrue(RecurringPatternKind.ANCHOR_WORD in kinds)
        assertTrue(threads.all { it.salienceScore in 0.0..100.0 && it.evidenceEpisodeIds.size <= 3 })

        val cluster = threads.first {
            it.patternKind == RecurringPatternKind.TEMPORAL_CLUSTER &&
                it.primaryTopic == CompanionTopicKind.UNFINISHED_TASKS.key
        }
        assertTrue(cluster.resolutionRate > 0.99)
        CompanionPatternMiner.applyThreadFeedback(repo, cluster.threadId, MatchVerdict.HIT, 26L)
        CompanionPatternMiner.applyThreadFeedback(repo, cluster.threadId, MatchVerdict.MISS, 26L)
        repo.upsertThread(repo.getThread(cluster.threadId)!!.copy(lastSurfacedDay = 25L))

        val rebuilt = CompanionPatternMiner.rebuildThreads(repo, todayEpochDay = 27L)
        val kept = rebuilt.first { it.threadId == cluster.threadId }
        assertEquals(1, kept.hitCount)
        assertEquals(1, kept.missCount)
        assertEquals(25L, kept.lastSurfacedDay)

        for (i in 0..80) {
            val d = 28L + (i % 20)
            val e = ep("cap-$i", d, topic = CompanionTopicKind.entries[i % 10].key, bucket = i % 8, bio = "b$i", note = "token${i}alpha")
            repo.upsertEpisode(e, CompanionPatternMiner.extractEpisodeKeywords(e.userNote, e.episodeId, d))
        }
        val capped = CompanionPatternMiner.rebuildThreads(repo, todayEpochDay = 48L)
        assertTrue(capped.size <= CompanionMemoryLimits.MAX_RECURRING_THREADS)
    }

    @Test
    fun traitLearnerCoversFiveAxesLaplaceMissDecayAndUserControls() {
        val repo = InMemoryCompanionMemoryRepository()
        for (d in 1L..6L) {
            repo.upsertEpisode(
                ep(
                    "tr-$d", d, window = "morning", phys = 30, emo = -40, intel = 70, tense = true,
                    topic = CompanionTopicKind.NEED_SILENCE.key, mood = CompanionMoodChip.NEED_QUIET.key,
                    note = "quiet", silence = true,
                ),
            )
        }
        val traits = CompanionTraitLearner.recomputeTraits(repo, todayEpochDay = 10L)
        assertEquals(LearnedTraitKey.entries.toSet(), traits.map { it.traitKey }.toSet())

        val hard = repo.getTrait(LearnedTraitKey.HARD_DAY_SUPPORT)!!
        assertEquals("silence_first", hard.traitValue)
        assertEquals(LearnedTrait.computeLaplaceConfidence(6, 0), hard.confidence, 1e-9)
        assertTrue(hard.isActiveForSpeech(10L))

        CompanionTraitLearner.pinTrait(repo, LearnedTraitKey.DIALOGUE_PACE, 10L)
        repo.markTraitReferenced(LearnedTraitKey.DIALOGUE_PACE, 9L)
        val afterMiss = CompanionTraitLearner.applyMatchFeedback(repo, LearnedTraitKey.HARD_DAY_SUPPORT, MatchVerdict.MISS, 11L)!!
        assertEquals(2, afterMiss.counterEvidenceCount)
        assertEquals(LearnedTrait.computeLaplaceConfidence(6, 2), afterMiss.confidence, 1e-9)
        CompanionTraitLearner.applyMatchFeedback(repo, LearnedTraitKey.HARD_DAY_SUPPORT, MatchVerdict.HIT, 11L)
        assertEquals(7, repo.getTrait(LearnedTraitKey.HARD_DAY_SUPPORT)!!.evidenceCount)

        CompanionTraitLearner.muteTrait(repo, LearnedTraitKey.PEAK_CLARITY_WINDOW, 10L, permanent = false, muteDays = 5L)
        assertFalse(repo.getTrait(LearnedTraitKey.PEAK_CLARITY_WINDOW)!!.isActiveForSpeech(15L))
        assertTrue(repo.getTrait(LearnedTraitKey.PEAK_CLARITY_WINDOW)!!.isActiveForSpeech(16L))

        CompanionTraitLearner.recomputeTraits(repo, todayEpochDay = 12L)
        assertEquals(TraitUserStatus.PINNED, repo.getTrait(LearnedTraitKey.DIALOGUE_PACE)!!.userStatus)
        assertEquals(9L, repo.getTrait(LearnedTraitKey.DIALOGUE_PACE)!!.lastReferencedDay)
        assertEquals(2, repo.getTrait(LearnedTraitKey.HARD_DAY_SUPPORT)!!.counterEvidenceCount)

        CompanionTraitLearner.muteTrait(repo, LearnedTraitKey.FORECAST_RESILIENCE, 12L, permanent = true)
        assertFalse(repo.getTrait(LearnedTraitKey.FORECAST_RESILIENCE)!!.isActiveForSpeech(200L))
        CompanionTraitLearner.resetTrait(repo, LearnedTraitKey.FORECAST_RESILIENCE)
        assertNull(repo.getTrait(LearnedTraitKey.FORECAST_RESILIENCE))
        CompanionTraitLearner.resetAllTraits(repo)
        assertTrue(repo.listTraits().isEmpty())
    }

    @Test
    fun recallRankerEnforcesPacingSynodicPeakAndHypothesisCooldown() {
        val repo = InMemoryCompanionMemoryRepository()
        // Recent deep reference blocks deep candidates but allows fresh open bridge (1..2d, score >= 72)
        repo.recordCooldown(CooldownUnitKind.THREAD_REC, "old-t", 49L, "evening")
        repo.upsertEpisode(ep("bridge-1", 49L, openBridge = "unfinished_tasks", note = "finish slides"))
        val bridgeRes = CompanionRecallRanker.rankTopRecall(repo, 50L, 1, CompanionDayWindow.EVENING)
        assertEquals(RecallSourceKind.OPEN_BRIDGE, bridgeRes.candidate?.sourceKind)
        assertTrue(bridgeRes.candidate!!.score >= CompanionRecallRanker.FRESH_BRIDGE_MIN_SCORE)
        assertFalse(bridgeRes.isNewPatternHypothesis)

        // Block bridge via cooldown; deep ref still blocks synodic/thread/milestone
        CompanionRecallRanker.recordRecallSurfaced(repo, bridgeRes, 50L, "evening")
        repo.upsertEpisode(ep("syn-29", 21L, bucket = 3, topic = CompanionTopicKind.QUIET_CALM.key, note = "calm moon"))
        repo.upsertEpisode(ep("syn-7", 43L, bucket = 3, topic = CompanionTopicKind.QUIET_CALM.key, note = "calm week"))
        assertNull(CompanionRecallRanker.selectTopRecall(repo, 50L, 3, CompanionDayWindow.EVENING))

        // Once deep pacing clears (today = 52, 52 - 49 = 3 > 2), synodic peak ~29d beats day 7
        val synRes = CompanionRecallRanker.rankTopRecall(repo, 52L, 3, CompanionDayWindow.EVENING)
        assertEquals(RecallSourceKind.SYNODIC_PARALLEL, synRes.candidate?.sourceKind)
        assertEquals("syn-29", synRes.candidate?.sourceId)

        // Hypothesis flag allowed only when lastHypothesisPromptDay < today - 3
        val tRepo = InMemoryCompanionMemoryRepository()
        for (d in listOf(40L, 45L, 48L)) {
            tRepo.upsertEpisode(ep("th-$d", d, dow = 1, window = "evening", topic = CompanionTopicKind.RACING_MIND.key))
        }
        CompanionPatternMiner.rebuildThreads(tRepo, 50L)
        tRepo.saveMicroLifeState(CompanionMicroLifeState(lastHypothesisPromptDay = 47L))
        assertFalse(CompanionRecallRanker.rankTopRecall(tRepo, 50L, 0, CompanionDayWindow.EVENING).isNewPatternHypothesis)
        tRepo.saveMicroLifeState(CompanionMicroLifeState(lastHypothesisPromptDay = 46L))
        val hyp = CompanionRecallRanker.rankTopRecall(tRepo, 50L, 0, CompanionDayWindow.EVENING)
        assertEquals(RecallSourceKind.RECURRING_THREAD, hyp.candidate?.sourceKind)
        assertTrue(hyp.isNewPatternHypothesis)
    }

    @Test
    fun quietFindsCopyRulesCadenceAndRoomMicroState() {
        val bannedRu = listOf("вселенная", "магия", "судьба", "скучал", "пропал", "забыл", "давно не", "где ты", "...", "…")
        val bannedEn = listOf("universe", "magic", "destiny", "missed you", "where were you", "forgot", "haven't seen", "...", "…")
        val digit = Regex("\\d")
        for (trigger in CompanionQuietFindsEngine.ALL_TRIGGERS) {
            val ru = CompanionQuietFindsEngine.noteForTrigger(trigger, "ru")
            val en = CompanionQuietFindsEngine.noteForTrigger(trigger, "en")
            assertTrue("RU too long: $trigger", ru.length <= CompanionQuietFindsEngine.MAX_NOTE_CHARS)
            assertTrue("EN too long: $trigger", en.length <= CompanionQuietFindsEngine.MAX_NOTE_CHARS)
            assertFalse("Digits in RU $trigger: $ru", digit.containsMatchIn(ru))
            assertFalse("Digits in EN $trigger: $en", digit.containsMatchIn(en))
            bannedRu.forEach { assertFalse("RU banned '$it' in $trigger", ru.lowercase().contains(it)) }
            bannedEn.forEach { assertFalse("EN banned '$it' in $trigger", en.lowercase().contains(it)) }
        }

        val repo = InMemoryCompanionMemoryRepository()
        repo.saveCoreState(CompanionState(awakened = true, lastContactEpochDay = 10))
        val first = CompanionQuietFindsEngine.evaluateAndCreate(repo, 18L, "2026-12-18", 10, 2, CompanionDayWindow.MORNING, false, "ru")
        assertNotNull(first)
        assertEquals(CompanionQuietFindsEngine.TRIGGER_GENTLE_RETURN, first!!.topicKey)
        assertNull(CompanionQuietFindsEngine.evaluateAndCreate(repo, 22L, "2026-12-22", 14, 4, CompanionDayWindow.MIDNIGHT, true, "en"))

        repo.saveMicroLifeState(repo.loadMicroLifeState().copy(lastWarmthEpochDay = 18L, totalEpisodesRecorded = 12))
        val room = CompanionQuietFindsEngine.computeRoomMicroState(repo, 18L, CompanionDayWindow.MORNING, false, true, true)
        assertTrue(room.warmthAfterglowActive)
        assertTrue(room.showMorningDewOrRay)
        assertTrue(room.isFullMoonGlow)
        assertTrue(room.isPeakWindowGlow)
        assertTrue(room.hasUnreadQuietFind)
        assertEquals(first.milestoneId, room.unreadQuietFindId)
        assertEquals(ClosenessTier.CLOSE_PRESENCE, room.closenessTier)

        CompanionQuietFindsEngine.acknowledgeQuietFind(repo, first.milestoneId)
        assertNull(CompanionQuietFindsEngine.evaluateAndCreate(repo, 20L, "2026-12-20", 12, 3, CompanionDayWindow.EVENING, true, "en"))
        val second = CompanionQuietFindsEngine.evaluateAndCreate(repo, 21L, "2026-12-21", 14, 4, CompanionDayWindow.EVENING, true, "en")
        assertEquals(CompanionQuietFindsEngine.TRIGGER_FULL_MOON, second?.topicKey)
    }

    @Test
    fun ninetyAndThreeHundredSixtyFiveDaySimulationsStayBoundedAndCalm() {
        for (horizon in listOf(90L, 365L)) {
            val repo = InMemoryCompanionMemoryRepository()
            repo.upsertMilestone(SharedMilestone("ms-awaken", SharedMilestoneKind.AWAKENING, 1, 1L, "2026-01-01", 1, 0, sourceEpisodeId = "sim-1"))
            var lastDeepDay = -100L
            for (day in 1L..horizon) {
                val bucket = ((day % 29L) * 8L / 29L).toInt().coerceIn(0, 7)
                val isPause = day in 120L..128L
                if (!isPause) {
                    val topic = when ((day % 7L).toInt()) {
                        0, 3 -> CompanionTopicKind.UNFINISHED_TASKS
                        1, 4 -> CompanionTopicKind.QUIET_CALM
                        2 -> CompanionTopicKind.LOW_ENERGY
                        5 -> CompanionTopicKind.RACING_MIND
                        else -> CompanionTopicKind.SOCIAL_WARMTH
                    }
                    val mood = if (topic == CompanionTopicKind.QUIET_CALM || topic == CompanionTopicKind.SOCIAL_WARMTH) {
                        CompanionMoodChip.CLEAR_CALM.key
                    } else CompanionMoodChip.BUSY_MIND.key
                    val e = ep(
                        "sim-$day", day, dow = ((day + 3).mod(7L) + 1L).toInt(),
                        window = if (day % 9L == 0L) "midnight" else if (day % 2L == 0L) "morning" else "evening",
                        bucket = bucket, bio = "p${day % 2}_e${day % 3}_i${day % 2}",
                        phys = if (day % 3L == 0L) -30 else 45, emo = if (day % 2L == 0L) 20 else -25, intel = 60,
                        tense = day % 4L == 0L, topic = topic.key, mood = mood,
                        note = if (day % 2L == 0L) "встреча проект спокойно" else "tasks calm focus",
                        openBridge = if (day % 11L == 0L) topic.key else null,
                    )
                    repo.upsertEpisode(e, CompanionPatternMiner.extractEpisodeKeywords(e.userNote, e.episodeId, day))
                    repo.saveCoreState(repo.loadCoreState().copy(awakened = true, lastContactEpochDay = day.toInt()))
                }
                if (day % 7L == 0L) {
                    assertTrue(CompanionPatternMiner.rebuildThreads(repo, day).size <= CompanionMemoryLimits.MAX_RECURRING_THREADS)
                    CompanionTraitLearner.recomputeTraits(repo, day)
                }
                val recall = CompanionRecallRanker.rankTopRecall(repo, day, bucket, CompanionDayWindow.EVENING)
                if (recall.candidate?.isDeepReference == true) {
                    assertTrue("Deep ref pacing violated on day $day", day - lastDeepDay > CompanionMemoryLimits.DEEP_REF_PACING_DAYS)
                    lastDeepDay = day
                }
                CompanionRecallRanker.recordRecallSurfaced(repo, recall, day, "evening")
                CompanionQuietFindsEngine.evaluateAndCreate(repo, day, "2026-01-01", ((day % 29L) + 1L).toInt(), bucket * 2, CompanionDayWindow.EVENING, day % 29L == 15L)
                    ?.let { if (day % 5L == 0L) CompanionQuietFindsEngine.acknowledgeQuietFind(repo, it.milestoneId) }
                if (day % 30L == 0L) {
                    repo.pruneEpisodesOverCap(maxEpisodes = 200)
                    repo.pruneOldCooldowns(day - CompanionMemoryLimits.COOLDOWN_RETENTION_DAYS)
                }
            }
            repo.pruneEpisodesOverCap(maxEpisodes = 200)
            assertTrue(repo.countEpisodes() <= 200)
            assertNotNull(repo.getEpisode("sim-1"))
            assertTrue(repo.listThreads().size <= CompanionMemoryLimits.MAX_RECURRING_THREADS)
            assertTrue(repo.listTraits().all { it.confidence in 0.0..1.0 })
        }
    }
}
