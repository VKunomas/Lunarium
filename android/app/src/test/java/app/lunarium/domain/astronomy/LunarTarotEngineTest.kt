package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarTarotEngineTest {
    private val sampleBio = BiorhythmSnapshot(
        daysLived = 10_000, physical = 0.5f, emotional = 0.2f, intellectual = -0.1f,
        physicalPercent = 50, emotionalPercent = 20, intellectualPercent = -10, averagePercent = 20,
        physicalCurve = listOf(0.5f), emotionalCurve = listOf(0.2f), intellectualCurve = listOf(-0.1f),
    )

    private fun makeSynthesis(arcanaIndex: Int = 2, resonance: Int = 60): PersonalDailySynthesis =
        PersonalDailySynthesis(
            arcanaIndex = arcanaIndex, horoscopeIndex = 0, lunarDay = 15,
            birthPhaseIndex = 4, todayPhaseIndex = 4, biorhythm = sampleBio,
            resonanceScorePercent = resonance,
        )

    private fun makeMoonInfo(
        phase: Double,
        nameIndex: Int,
        waxing: Boolean = phase < 0.5,
        prevNewMillis: Long = 1_750_000_000_000L,
        nextNewMillis: Long = 1_752_551_400_000L,
    ): MoonInfo = MoonInfo(
        phase = phase,
        illum = if (phase <= 0.5) phase * 2.0 else (1.0 - phase) * 2.0,
        age = phase * 29.53,
        nameIndex = nameIndex,
        phaseName = MoonPhaseName.fromIndex(nameIndex),
        waxing = waxing,
        prevNewMillis = prevNewMillis,
        nextNewMillis = nextNewMillis,
        nextFullMillis = (prevNewMillis + nextNewMillis) / 2L,
    )

    private fun makeCalibration(
        state: CalibrationStateTag,
        aim: CalibrationAimTag = CalibrationAimTag.MOVE_WORK,
        emotionalGrounding: Int = 75,
    ): LunarCalibrationSnapshot = LunarCalibrationSnapshot(
        id = "cal-1", epochMillis = 1_751_000_000_000L, dayYmd = "2026-06-20",
        lunarDay = 15, phaseIndex = 4, window = IntradayLunarWindow.MORNING_VECTOR,
        stateTag = state, aimTag = aim, bodyEnergy = 75, emotionalGrounding = emotionalGrounding,
    )

    @Test
    fun all22CardsAndAll4LunarWavesRefractCleanlyWithValidHarmonyBounds() {
        val waves = listOf(
            makeMoonInfo(0.02, 0, waxing = true) to TarotLunarWave.NEW_SEEDING,
            makeMoonInfo(0.25, 2, waxing = true) to TarotLunarWave.WAXING_BUILDING,
            makeMoonInfo(0.50, 4, waxing = false) to TarotLunarWave.FULL_ILLUMINATION,
            makeMoonInfo(0.75, 6, waxing = false) to TarotLunarWave.WANING_RELEASE,
        )
        for ((moon, expectedWave) in waves) {
            assertEquals(expectedWave, TarotDeckCatalog.lunarWaveFor(moon.phase, moon.nameIndex))
            for (idx in 0 until TarotDeckCatalog.MAJOR_ARCANA_COUNT) {
                val res = LunarTarotEngine.computeDailyRefraction(
                    makeSynthesis(0, 55), moon, TarotReadingStyle.ARCHETYPAL, true,
                    GuidanceVoice.WARM, ProfileGender.UNSPECIFIED, overrideArcanaIndex = idx,
                )
                assertEquals(idx, res.card.index)
                assertEquals(expectedWave, res.lunarWave)
                assertTrue(res.lunarHarmonyScore in 35..98)
                assertEquals(res.card.lunarAffinity == expectedWave, res.waveMatchesAffinity)
            }
        }
        assertEquals(21, TarotDeckCatalog.metaFor(-1).index)
        assertEquals(0, TarotDeckCatalog.metaFor(22).index)
        assertEquals(TarotLunarWave.WAXING_BUILDING, TarotDeckCatalog.metaFor(10).lunarAffinity)
        assertEquals(TarotLunarWave.FULL_ILLUMINATION, TarotDeckCatalog.metaFor(16).lunarAffinity)
    }

    @Test
    fun dailyRefractionReflectsResonanceWaveAffinityCalibrationAndForceTurned() {
        val fullMoon = makeMoonInfo(0.50, 4, waxing = false)
        val lowRes = LunarTarotEngine.computeDailyRefraction(
            makeSynthesis(resonance = 10), fullMoon, TarotReadingStyle.CLASSICAL, false,
            GuidanceVoice.PRECISE, ProfileGender.MALE, overrideArcanaIndex = 2, forceTurned = true,
        )
        val highRes = LunarTarotEngine.computeDailyRefraction(
            makeSynthesis(resonance = 90), fullMoon, TarotReadingStyle.CLASSICAL, true,
            GuidanceVoice.PRECISE, ProfileGender.MALE, overrideArcanaIndex = 2, forceTurned = false,
        )
        assertTrue(lowRes.isTurned)
        assertFalse(highRes.isTurned)
        assertTrue(highRes.lunarHarmonyScore > lowRes.lunarHarmonyScore)

        val mismatched = LunarTarotEngine.computeDailyRefraction(
            makeSynthesis(resonance = 60), fullMoon, TarotReadingStyle.ARCHETYPAL, false,
            GuidanceVoice.WARM, ProfileGender.FEMALE, overrideArcanaIndex = 0,
        )
        val matched = LunarTarotEngine.computeDailyRefraction(
            makeSynthesis(resonance = 60), fullMoon, TarotReadingStyle.ARCHETYPAL, false,
            GuidanceVoice.WARM, ProfileGender.FEMALE, overrideArcanaIndex = 2,
        )
        assertTrue(matched.lunarHarmonyScore > mismatched.lunarHarmonyScore)

        val harmonyCal = LunarTarotEngine.computeDailyRefraction(
            makeSynthesis(resonance = 60), fullMoon, TarotReadingStyle.ARCHETYPAL, false,
            GuidanceVoice.FOCUSED, ProfileGender.UNSPECIFIED,
            activeCalibration = makeCalibration(CalibrationStateTag.STEADY), overrideArcanaIndex = 2,
        )
        val frictionCal = LunarTarotEngine.computeDailyRefraction(
            makeSynthesis(resonance = 60), fullMoon, TarotReadingStyle.ARCHETYPAL, false,
            GuidanceVoice.FOCUSED, ProfileGender.UNSPECIFIED,
            activeCalibration = makeCalibration(CalibrationStateTag.ANXIOUS, emotionalGrounding = 20),
            overrideArcanaIndex = 2,
        )
        assertTrue(harmonyCal.lunarHarmonyScore > frictionCal.lunarHarmonyScore)
    }

    @Test
    fun turnedFlagIsDisabledWhenToggleOffAndDeterministicNear30PercentWhenOn() {
        var turnedCount = 0
        val total = TarotDeckCatalog.MAJOR_ARCANA_COUNT * 30
        for (idx in 0 until TarotDeckCatalog.MAJOR_ARCANA_COUNT) {
            for (day in 1..30) {
                assertFalse(LunarTarotEngine.computeDailyTurnedFlag(idx, day, 50, turnedAspectEnabled = false))
                if (LunarTarotEngine.computeDailyTurnedFlag(idx, day, 50, turnedAspectEnabled = true)) turnedCount++
            }
        }
        val ratio = turnedCount.toDouble() / total
        assertTrue("Expected ~30% turned rate, got $ratio", ratio in 0.25..0.35)
    }

    @Test
    fun all5SpreadsAndPhaseAdaptiveLunarThresholdAndSelectionNormalization() {
        val waxingMoon = makeMoonInfo(0.25, 2, waxing = true)
        val fullMoon = makeMoonInfo(0.50, 4, waxing = false)
        val waningMoon = makeMoonInfo(0.75, 6, waxing = false)

        for (kind in TarotSpreadKind.entries) {
            val reading = LunarTarotEngine.createSpreadReading(
                kind, listOf(4, 4, -1, 25), 1_751_000_000_000L, "2026-06-20", waxingMoon, false,
                GuidanceVoice.FOCUSED, TarotReadingStyle.CLASSICAL,
                makeCalibration(CalibrationStateTag.ENERGIZED, CalibrationAimTag.DECIDE), seedSalt = 42L,
            )
            assertEquals(kind.cardCount, reading.cards.size)
            assertEquals(kind.cardCount, reading.cards.map { it.arcanaIndex }.distinct().size)
            assertTrue(reading.cards.all { it.arcanaIndex in 0..21 && !it.isTurned })
            assertEquals(TarotDeckCatalog.slotKeysFor(kind, TarotLunarWave.WAXING_BUILDING), reading.cards.map { it.slotKey })
            assertEquals(CalibrationStateTag.ENERGIZED, reading.calibrationState)
            assertEquals(CalibrationAimTag.DECIDE, reading.calibrationAim)
        }

        assertEquals(
            listOf("threshold_seed", "threshold_support", "threshold_growth"),
            TarotDeckCatalog.slotKeysFor(TarotSpreadKind.LUNAR_THRESHOLD, TarotLunarWave.WAXING_BUILDING),
        )
        assertEquals(
            listOf("threshold_peak", "threshold_truth", "threshold_harvest"),
            LunarTarotEngine.createSpreadReading(
                TarotSpreadKind.LUNAR_THRESHOLD, emptyList(), 100L, "2026-06-20", fullMoon, false,
                GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL,
            ).cards.map { it.slotKey },
        )
        assertEquals(
            listOf("threshold_release", "threshold_keep", "threshold_rest"),
            LunarTarotEngine.createSpreadReading(
                TarotSpreadKind.LUNAR_THRESHOLD, emptyList(), 100L, "2026-06-20", waningMoon, false,
                GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL,
            ).cards.map { it.slotKey },
        )
    }

    @Test
    fun all5SpreadPatternsAreReachableAndDeterministic() {
        val fullMoon = makeMoonInfo(0.50, 4, waxing = false)
        assertEquals(
            TarotSpreadPattern.SINGLE_ANCHOR,
            LunarTarotEngine.createSpreadReading(
                TarotSpreadKind.MOMENT_PULSE, listOf(0), 10L, "2026-06-20", fullMoon, false,
                GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL,
            ).pattern,
        )
        val harmony = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.POINT_OF_CLARITY, listOf(0, 1, 6), 10L, "2026-06-20", fullMoon, false,
            GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL,
        )
        assertEquals(TarotSpreadPattern.ELEMENTAL_HARMONY, harmony.pattern)
        assertEquals(TarotElement.AIR, harmony.dominantElement)

        val inward = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.FORK_IN_PATH, listOf(0, 7, 3), 10L, "2026-06-20", fullMoon, true,
            GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL, seedSalt = 0L,
        )
        assertTrue(inward.turnedCount >= 2)
        assertEquals(TarotSpreadPattern.INWARD_REFLECTION, inward.pattern)

        assertEquals(
            TarotSpreadPattern.LUNAR_CONVERGENCE,
            LunarTarotEngine.createSpreadReading(
                TarotSpreadKind.DIALOGUE_BOUNDARIES, listOf(0, 2, 3), 10L, "2026-06-20", fullMoon, false,
                GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL,
            ).pattern,
        )
        assertEquals(
            TarotSpreadPattern.CREATIVE_TENSION,
            LunarTarotEngine.createSpreadReading(
                TarotSpreadKind.POINT_OF_CLARITY, listOf(0, 4, 7), 10L, "2026-06-20", fullMoon, false,
                GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL,
            ).pattern,
        )
    }

    @Test
    fun synodicAnalyticsFiltersCycleCountsAll4ElementsAndLinksStates() {
        val cycleStart = 1_000_000L
        val cycleEnd = 2_000_000L
        val moon = makeMoonInfo(0.30, 2, prevNewMillis = cycleStart, nextNewMillis = cycleEnd)

        val empty = LunarTarotEngine.computeSynodicAnalytics(emptyList(), moon)
        assertEquals(0, empty.totalEntries)
        assertNull(empty.dominantElement)
        assertEquals(4, empty.elementCounts.size)
        assertTrue(empty.elementCounts.values.all { it == 0 })

        val dailyRefraction = LunarTarotEngine.computeDailyRefraction(
            makeSynthesis(), moon, TarotReadingStyle.ARCHETYPAL, false, GuidanceVoice.WARM, ProfileGender.UNSPECIFIED,
            activeCalibration = makeCalibration(CalibrationStateTag.STEADY), overrideArcanaIndex = 4,
        )
        val e1 = LunarTarotEngine.buildDailyMirrorEntry(dailyRefraction, cycleStart, "2026-06-01", moon)
            .copy(resonance = TarotResonanceTag.RESONATED)
        val spread = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.POINT_OF_CLARITY, listOf(4, 8, 2), cycleEnd, "2026-06-15", moon, false,
            GuidanceVoice.FOCUSED, TarotReadingStyle.CLASSICAL, makeCalibration(CalibrationStateTag.STEADY),
        )
        val e2 = LunarTarotEngine.buildSpreadMirrorEntry(spread).copy(resonance = TarotResonanceTag.DIFFERENT, waxing = false)
        val analytics = LunarTarotEngine.computeSynodicAnalytics(
            listOf(e1.copy(id = "old", epochMillis = cycleStart - 1L), e1, e2, e1.copy(id = "new", epochMillis = cycleEnd + 1L)),
            moon,
        )
        assertEquals("daily_2026-06-01", e1.id)
        assertEquals(2, analytics.totalEntries)
        assertEquals(1, analytics.resonatedCount)
        assertEquals(1, analytics.differentCount)
        assertEquals(1, analytics.waxingCount)
        assertEquals(1, analytics.waningCount)
        assertEquals(4 to 2, analytics.topArcana.first())
        assertEquals(TarotElement.FIRE, analytics.dominantElement)
        assertEquals(mapOf(TarotElement.FIRE to 3, TarotElement.WATER to 1, TarotElement.AIR to 0, TarotElement.EARTH to 0), analytics.elementCounts)
        assertEquals(4, analytics.stateTopArcana[CalibrationStateTag.STEADY])
    }

    @Test
    fun filterDeckIndicesSupportsMultiTokenRomanArabicCardIdAndElement() {
        val textProvider: (Int) -> String = { idx ->
            when (idx) {
                0 -> "Шут воздух уранус начало"
                17 -> "Звезда надежда воздух водолей"
                19 -> "Солнце радость огонь"
                else -> "Карта $idx"
            }
        }
        assertEquals(listOf(19), LunarTarotEngine.filterDeckIndices("солнце 19", TarotElement.FIRE, textProvider))
        assertEquals(listOf(17), LunarTarotEngine.filterDeckIndices("XVII надежда", null, textProvider))
        assertEquals(listOf(17), LunarTarotEngine.filterDeckIndices("major_17", null, textProvider))
        assertEquals(listOf(0, 17), LunarTarotEngine.filterDeckIndices("воздух", TarotElement.AIR, textProvider))
        assertTrue(LunarTarotEngine.filterDeckIndices("солнце", TarotElement.WATER, textProvider).isEmpty())
    }

    @Test
    fun shuffledDeckIndicesReturnsDistinctNonIdentityPermutations() {
        val identity = (0 until TarotDeckCatalog.MAJOR_ARCANA_COUNT).toList()
        val first = LunarTarotEngine.shuffledDeckIndices(101L)
        val second = LunarTarotEngine.shuffledDeckIndices(202L)
        assertEquals(22, first.size)
        assertEquals(identity, first.sorted())
        assertTrue(first != identity && second != identity && first != second)
        assertEquals(first, LunarTarotEngine.shuffledDeckIndices(101L))
    }

    @Test
    fun reconstructSpreadReadingPreservesSlotsTurnedFlagsQuestionAndLunarDay() {
        val moon = makeMoonInfo(0.50, 4, waxing = false)
        val rawQuestion = "  " + "Q".repeat(150) + "  "
        val reading = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.LUNAR_THRESHOLD, listOf(1, 9, 17), 1_751_000_000_000L, "2026-06-20", moon,
            true, GuidanceVoice.FOCUSED, TarotReadingStyle.MYSTIC,
            makeCalibration(CalibrationStateTag.STEADY), seedSalt = 7L, question = rawQuestion,
        )
        val entry = LunarTarotEngine.buildSpreadMirrorEntry(
            reading = reading,
            usedVariantIds = listOf("dc_frec_1", "tr_rise_2"),
            voiceKey = GuidanceVoice.FOCUSED.key,
        )
        val restored = LunarTarotEngine.reconstructSpreadReading(entry, voice = GuidanceVoice.WARM)
        assertEquals(reading.spreadKind, restored.spreadKind)
        assertEquals(reading.lunarDay, restored.lunarDay)
        assertEquals(reading.cards, restored.cards)
        assertEquals(reading.dominantElement, restored.dominantElement)
        assertEquals(reading.pattern, restored.pattern)
        assertEquals(reading.calibrationState, restored.calibrationState)
        assertEquals(GuidanceVoice.FOCUSED, restored.voice)
        assertEquals(listOf("dc_frec_1", "tr_rise_2"), entry.usedVariantIds)
        assertEquals(GuidanceVoice.FOCUSED.key, entry.voiceKey)
        assertEquals(LunarTarotEngine.MAX_QUESTION_LENGTH, reading.question.length)
        assertEquals(reading.question, entry.question)
        assertEquals(reading.question, restored.question)
    }

    @Test
    fun mixedElementsReflectsDistinctVsRepeatedElementsAcrossSpreadsAndReplay() {
        val moon = makeMoonInfo(0.50, 4, waxing = false)
        // Elements: 0=AIR, 2=WATER, 3=EARTH, 4=FIRE, 8=FIRE
        assertEquals(TarotElement.AIR, TarotDeckCatalog.metaFor(0).element)
        assertEquals(TarotElement.WATER, TarotDeckCatalog.metaFor(2).element)
        assertEquals(TarotElement.EARTH, TarotDeckCatalog.metaFor(3).element)
        assertEquals(TarotElement.FIRE, TarotDeckCatalog.metaFor(4).element)
        assertEquals(TarotElement.FIRE, TarotDeckCatalog.metaFor(8).element)

        val crossMixed = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.SMALL_CROSS, listOf(0, 2, 3, 4), 100L, "2026-06-20", moon,
            false, GuidanceVoice.WARM, TarotReadingStyle.CLASSICAL,
        )
        assertTrue("4 distinct elements in Small Cross must be mixed", crossMixed.mixedElements)

        val crossShared = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.SMALL_CROSS, listOf(4, 8, 2, 3), 100L, "2026-06-20", moon,
            false, GuidanceVoice.WARM, TarotReadingStyle.CLASSICAL,
        )
        assertFalse("2 Fire cards in Small Cross must not be mixed", crossShared.mixedElements)

        val tripleMixed = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.POINT_OF_CLARITY, listOf(4, 2, 3), 100L, "2026-06-20", moon,
            false, GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL,
        )
        assertTrue("3 distinct elements must be mixed", tripleMixed.mixedElements)

        val tripleShared = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.POINT_OF_CLARITY, listOf(4, 8, 2), 100L, "2026-06-20", moon,
            false, GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL,
        )
        assertFalse("Repeated element in 3-card spread must not be mixed", tripleShared.mixedElements)

        val single = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.MOMENT_PULSE, listOf(4), 100L, "2026-06-20", moon,
            false, GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL,
        )
        assertFalse("Single card spread must not be mixed", single.mixedElements)

        assertTrue(LunarTarotEngine.reconstructSpreadReading(LunarTarotEngine.buildSpreadMirrorEntry(crossMixed)).mixedElements)
        assertFalse(LunarTarotEngine.reconstructSpreadReading(LunarTarotEngine.buildSpreadMirrorEntry(crossShared)).mixedElements)
        assertTrue(LunarTarotEngine.reconstructSpreadReading(LunarTarotEngine.buildSpreadMirrorEntry(tripleMixed)).mixedElements)
        assertFalse(LunarTarotEngine.reconstructSpreadReading(LunarTarotEngine.buildSpreadMirrorEntry(tripleShared)).mixedElements)
    }
}
