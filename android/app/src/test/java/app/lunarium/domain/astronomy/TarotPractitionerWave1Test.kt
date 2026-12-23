package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TarotPractitionerWave1Test {
    private val baseEpoch = 1_750_000_000_000L
    private val dayMs = TarotRetrospectivePolicy.DAY_MILLIS

    private fun makeMoonInfo(phase: Double, nameIndex: Int): MoonInfo = MoonInfo(
        phase = phase,
        illum = if (phase <= 0.5) phase * 2.0 else (1.0 - phase) * 2.0,
        age = phase * 29.53,
        nameIndex = nameIndex,
        phaseName = MoonPhaseName.fromIndex(nameIndex),
        waxing = phase < 0.5,
        prevNewMillis = baseEpoch - 10 * dayMs,
        nextNewMillis = baseEpoch + 20 * dayMs,
        nextFullMillis = baseEpoch + 5 * dayMs,
    )

    private fun makeEntry(
        id: String = "e1",
        epochMillis: Long = baseEpoch,
        isDaily: Boolean = false,
        spreadKind: TarotSpreadKind = TarotSpreadKind.SMALL_CROSS,
        lunarWave: TarotLunarWave = TarotLunarWave.WAXING_BUILDING,
        outcomeNote: String = "",
        outcomeEpochMillis: Long? = null,
        outcomeDismissed: Boolean = false,
        isPhysicalDeck: Boolean = false,
    ): TarotMirrorEntry = TarotMirrorEntry(
        id = id,
        epochMillis = epochMillis,
        dayYmd = "2026-06-01",
        isDaily = isDaily,
        spreadKind = spreadKind,
        cardIndices = List(spreadKind.cardCount) { it },
        turnedFlags = List(spreadKind.cardCount) { false },
        lunarDay = 15,
        phaseIndex = 4,
        waxing = lunarWave == TarotLunarWave.NEW_SEEDING || lunarWave == TarotLunarWave.WAXING_BUILDING,
        lunarWave = lunarWave,
        readingStyle = TarotReadingStyle.CLASSICAL,
        isPhysicalDeck = isPhysicalDeck,
        outcomeNote = outcomeNote,
        outcomeEpochMillis = outcomeEpochMillis,
        outcomeDismissed = outcomeDismissed,
    )

    @Test
    fun physicalDeckSpreadsCover1_3_4CardsAll22ArcanaAndManualOrientation() {
        val fullMoon = makeMoonInfo(0.50, 4)
        val cal = LunarCalibrationSnapshot(
            id = "cal", epochMillis = baseEpoch, dayYmd = "2026-06-01",
            lunarDay = 15, phaseIndex = 4, window = IntradayLunarWindow.MORNING_VECTOR,
            stateTag = CalibrationStateTag.STEADY, aimTag = CalibrationAimTag.DECIDE,
            bodyEnergy = 70, emotionalGrounding = 70,
        )

        val oneCard = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.MOMENT_PULSE, listOf(21), baseEpoch, "2026-06-01", fullMoon,
            turnedAspectEnabled = false, GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL,
            activeCalibration = cal, question = "Focus?",
            manualTurnedFlags = listOf(true), isPhysicalDeck = true,
        )
        assertTrue(oneCard.isPhysicalDeck)
        assertEquals(listOf(21), oneCard.cards.map { it.arcanaIndex })
        assertEquals(listOf(true), oneCard.cards.map { it.isTurned })
        assertEquals(1, oneCard.turnedCount)

        val threeCard = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.POINT_OF_CLARITY, listOf(0, 11, 20), baseEpoch, "2026-06-01", fullMoon,
            turnedAspectEnabled = false, GuidanceVoice.FOCUSED, TarotReadingStyle.CLASSICAL,
            manualTurnedFlags = listOf(false, true, true), isPhysicalDeck = true,
        )
        assertTrue(threeCard.isPhysicalDeck)
        assertEquals(listOf(0, 11, 20), threeCard.cards.map { it.arcanaIndex })
        assertEquals(listOf(false, true, true), threeCard.cards.map { it.isTurned })
        assertEquals(2, threeCard.turnedCount)
        assertEquals(TarotSpreadPattern.INWARD_REFLECTION, threeCard.pattern)

        val cross = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.SMALL_CROSS, listOf(1, 5, 13, 19), baseEpoch, "2026-06-01", fullMoon,
            turnedAspectEnabled = false, GuidanceVoice.PRECISE, TarotReadingStyle.MYSTIC,
            manualTurnedFlags = listOf(true, false, false, true), isPhysicalDeck = true,
        )
        assertTrue(cross.isPhysicalDeck)
        assertEquals(4, cross.cards.map { it.arcanaIndex }.distinct().size)
        assertEquals(listOf(true, false, false, true), cross.cards.map { it.isTurned })

        val entry = LunarTarotEngine.buildSpreadMirrorEntry(cross)
        assertTrue(entry.isPhysicalDeck)
        assertEquals(listOf(true, false, false, true), entry.turnedFlags)
        assertTrue(LunarTarotEngine.reconstructSpreadReading(entry).isPhysicalDeck)

        for (idx in 0 until TarotDeckCatalog.MAJOR_ARCANA_COUNT) {
            val r = LunarTarotEngine.createSpreadReading(
                TarotSpreadKind.MOMENT_PULSE, listOf(idx), baseEpoch, "2026-06-01", fullMoon,
                turnedAspectEnabled = false, GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL,
                manualTurnedFlags = listOf(idx % 2 == 1), isPhysicalDeck = true,
            )
            assertEquals(idx, r.cards.single().arcanaIndex)
            assertEquals(idx % 2 == 1, r.cards.single().isTurned)
        }
    }

    @Test
    fun flipCardInSpreadTogglesOrientationRecomputesPatternAndPreservesMetadata() {
        val fullMoon = makeMoonInfo(0.50, 4)
        val cal = LunarCalibrationSnapshot(
            id = "cal", epochMillis = baseEpoch, dayYmd = "2026-06-01",
            lunarDay = 15, phaseIndex = 4, window = IntradayLunarWindow.MORNING_VECTOR,
            stateTag = CalibrationStateTag.UNCERTAIN, aimTag = CalibrationAimTag.DECIDE,
            bodyEnergy = 60, emotionalGrounding = 60,
        )
        // 0=AIR(new), 3=EARTH(waxing), 4=FIRE(waxing) -> non-full affinity => CREATIVE_TENSION when upright
        val initial = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.FORK_IN_PATH, listOf(0, 3, 4), baseEpoch, "2026-06-01", fullMoon,
            turnedAspectEnabled = false, GuidanceVoice.FOCUSED, TarotReadingStyle.CLASSICAL,
            activeCalibration = cal, question = "Should I change path?",
            manualTurnedFlags = listOf(false, false, false), isPhysicalDeck = true,
        )
        assertEquals(0, initial.turnedCount)
        assertEquals(TarotSpreadPattern.CREATIVE_TENSION, initial.pattern)

        val flipOne = LunarTarotEngine.flipCardInSpread(initial, 1)
        assertEquals(1, flipOne.turnedCount)
        assertEquals(listOf(false, true, false), flipOne.cards.map { it.isTurned })
        assertEquals(TarotSpreadPattern.CREATIVE_TENSION, flipOne.pattern)

        val flipTwo = LunarTarotEngine.flipCardInSpread(flipOne, 2)
        assertEquals(2, flipTwo.turnedCount)
        assertEquals(listOf(false, true, true), flipTwo.cards.map { it.isTurned })
        assertEquals(TarotSpreadPattern.INWARD_REFLECTION, flipTwo.pattern)

        assertEquals(initial.id, flipTwo.id)
        assertEquals(initial.spreadKind, flipTwo.spreadKind)
        assertEquals(initial.epochMillis, flipTwo.epochMillis)
        assertEquals(initial.dayYmd, flipTwo.dayYmd)
        assertEquals(initial.lunarDay, flipTwo.lunarDay)
        assertEquals(initial.phaseIndex, flipTwo.phaseIndex)
        assertEquals(initial.lunarWave, flipTwo.lunarWave)
        assertEquals(initial.waxing, flipTwo.waxing)
        assertEquals(initial.voice, flipTwo.voice)
        assertEquals(initial.readingStyle, flipTwo.readingStyle)
        assertEquals(initial.calibrationState, flipTwo.calibrationState)
        assertEquals(initial.calibrationAim, flipTwo.calibrationAim)
        assertEquals(initial.question, flipTwo.question)
        assertEquals(initial.isPhysicalDeck, flipTwo.isPhysicalDeck)
        assertEquals(initial.dominantElement, flipTwo.dominantElement)
        assertEquals(initial.mixedElements, flipTwo.mixedElements)
        assertEquals(initial.cards.map { Triple(it.slotIndex, it.slotKey, it.arcanaIndex) }, flipTwo.cards.map { Triple(it.slotIndex, it.slotKey, it.arcanaIndex) })
        assertEquals(initial.cards.map { it.cardId }, flipTwo.cards.map { it.cardId })

        val flipBack = LunarTarotEngine.flipCardInSpread(flipTwo, 2)
        assertEquals(flipOne, flipBack)
        assertEquals(initial, LunarTarotEngine.flipCardInSpread(initial, -1))
        assertEquals(initial, LunarTarotEngine.flipCardInSpread(initial, 99))
    }

    @Test
    fun retrospectivePolicyEnforces14DayThresholdEligibilityAndSingleDeterministicCandidate() {
        val now = baseEpoch + 14 * dayMs
        assertEquals(14, TarotRetrospectivePolicy.MIN_AGE_DAYS)
        assertEquals(14L * dayMs, TarotRetrospectivePolicy.MIN_AGE_MILLIS)

        val exact14d = makeEntry(id = "exact14", epochMillis = baseEpoch)
        val almost14d = makeEntry(id = "almost14", epochMillis = baseEpoch + 1L)
        val age13d = makeEntry(id = "age13", epochMillis = now - 13 * dayMs)
        assertTrue(TarotRetrospectivePolicy.isEligible(exact14d, now))
        assertFalse(TarotRetrospectivePolicy.isEligible(almost14d, now))
        assertFalse(TarotRetrospectivePolicy.isEligible(age13d, now))
        assertEquals(14, TarotRetrospectivePolicy.ageDays(exact14d, now))
        assertEquals(13, TarotRetrospectivePolicy.ageDays(almost14d, now))
        assertEquals(0, TarotRetrospectivePolicy.ageDays(makeEntry(epochMillis = now + 5 * dayMs), now))

        // Spread / wave eligibility matrix
        assertTrue(TarotRetrospectivePolicy.isEligible(makeEntry(spreadKind = TarotSpreadKind.SMALL_CROSS, lunarWave = TarotLunarWave.WAXING_BUILDING), now))
        assertTrue(TarotRetrospectivePolicy.isEligible(makeEntry(spreadKind = TarotSpreadKind.LUNAR_THRESHOLD, lunarWave = TarotLunarWave.WANING_RELEASE), now))
        assertTrue(TarotRetrospectivePolicy.isEligible(makeEntry(spreadKind = TarotSpreadKind.FORK_IN_PATH, lunarWave = TarotLunarWave.NEW_SEEDING), now))
        assertTrue(TarotRetrospectivePolicy.isEligible(makeEntry(spreadKind = TarotSpreadKind.POINT_OF_CLARITY, lunarWave = TarotLunarWave.FULL_ILLUMINATION), now))
        assertFalse(TarotRetrospectivePolicy.isEligible(makeEntry(isDaily = true, spreadKind = TarotSpreadKind.MOMENT_PULSE, lunarWave = TarotLunarWave.FULL_ILLUMINATION), now))
        assertFalse(TarotRetrospectivePolicy.isEligible(makeEntry(spreadKind = TarotSpreadKind.FORK_IN_PATH, lunarWave = TarotLunarWave.WAXING_BUILDING), now))
        assertFalse(TarotRetrospectivePolicy.isEligible(makeEntry(spreadKind = TarotSpreadKind.DIALOGUE_BOUNDARIES, lunarWave = TarotLunarWave.WANING_RELEASE), now))

        // Outcome note & dismissed flags
        assertFalse(TarotRetrospectivePolicy.isEligible(makeEntry(outcomeNote = "Already noted"), now))
        assertTrue(TarotRetrospectivePolicy.isEligible(makeEntry(outcomeNote = "   "), now))
        assertFalse(TarotRetrospectivePolicy.isEligible(makeEntry(outcomeDismissed = true), now))

        // Deterministic candidate selection: newest eligible by epochMillis, tie-break by id ascending
        val older = makeEntry(id = "a_older", epochMillis = baseEpoch - 2 * dayMs)
        val newerB = makeEntry(id = "b_newer", epochMillis = baseEpoch - 1 * dayMs)
        val newerA = makeEntry(id = "a_newer", epochMillis = baseEpoch - 1 * dayMs)
        val dismissed = makeEntry(id = "z_dismissed", epochMillis = baseEpoch, outcomeDismissed = true)
        val filled = makeEntry(id = "z_filled", epochMillis = baseEpoch, outcomeNote = "done")
        assertEquals("a_newer", TarotRetrospectivePolicy.selectPromptCandidate(listOf(older, newerB, newerA, dismissed, filled), now)?.id)
        assertNull(TarotRetrospectivePolicy.selectPromptCandidate(listOf(almost14d, age13d, dismissed, filled), now))
    }
}
