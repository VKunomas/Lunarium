package app.lunarium.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarTarotCrossMethodologyTest {
    private fun reading(kind: TarotSpreadKind, indices: List<Int>, turned: Set<Int> = emptySet()): TarotSpreadReading {
        val slots = TarotDeckCatalog.slotKeysFor(kind, TarotLunarWave.WAXING_BUILDING)
        val cards = indices.mapIndexed { i, idx ->
            TarotDrawnCard(i, slots[i], idx, "major_${idx.toString().padStart(2, '0')}", isTurned = i in turned)
        }
        return TarotSpreadReading(
            id = "t_${kind.key}", spreadKind = kind, epochMillis = 1_740_000_000_000L,
            dayYmd = "2026-06-20", lunarDay = 10, phaseIndex = 2,
            lunarWave = TarotLunarWave.WAXING_BUILDING, waxing = true,
            cards = cards, dominantElement = TarotElement.AIR,
            turnedCount = turned.size, pattern = TarotSpreadPattern.CREATIVE_TENSION,
            voice = GuidanceVoice.WARM, readingStyle = TarotReadingStyle.CLASSICAL,
        )
    }

    @Test
    fun evaluateElementalDignityCoversAll16Pairs() {
        val expected = mapOf(
            (TarotElement.FIRE to TarotElement.FIRE) to TarotElementalDignity.SAME_ELEMENT,
            (TarotElement.WATER to TarotElement.WATER) to TarotElementalDignity.SAME_ELEMENT,
            (TarotElement.AIR to TarotElement.AIR) to TarotElementalDignity.SAME_ELEMENT,
            (TarotElement.EARTH to TarotElement.EARTH) to TarotElementalDignity.SAME_ELEMENT,
            (TarotElement.FIRE to TarotElement.AIR) to TarotElementalDignity.FRIENDLY_ACTIVE,
            (TarotElement.AIR to TarotElement.FIRE) to TarotElementalDignity.FRIENDLY_ACTIVE,
            (TarotElement.WATER to TarotElement.EARTH) to TarotElementalDignity.FRIENDLY_RECEPTIVE,
            (TarotElement.EARTH to TarotElement.WATER) to TarotElementalDignity.FRIENDLY_RECEPTIVE,
            (TarotElement.FIRE to TarotElement.WATER) to TarotElementalDignity.CONTRARY_FIRE_WATER,
            (TarotElement.WATER to TarotElement.FIRE) to TarotElementalDignity.CONTRARY_FIRE_WATER,
            (TarotElement.AIR to TarotElement.EARTH) to TarotElementalDignity.CONTRARY_AIR_EARTH,
            (TarotElement.EARTH to TarotElement.AIR) to TarotElementalDignity.CONTRARY_AIR_EARTH,
            (TarotElement.FIRE to TarotElement.EARTH) to TarotElementalDignity.NEUTRAL_FIRE_EARTH,
            (TarotElement.EARTH to TarotElement.FIRE) to TarotElementalDignity.NEUTRAL_FIRE_EARTH,
            (TarotElement.WATER to TarotElement.AIR) to TarotElementalDignity.NEUTRAL_WATER_AIR,
            (TarotElement.AIR to TarotElement.WATER) to TarotElementalDignity.NEUTRAL_WATER_AIR,
        )
        assertEquals(16, expected.size)
        for (a in TarotElement.entries) {
            for (b in TarotElement.entries) {
                assertEquals("Pair ($a, $b)", expected[a to b], evaluateElementalDignity(a, b))
            }
        }
    }

    @Test
    fun registerForCoversAll22MajorArcana() {
        val groups = mapOf(
            TarotArcanaRegister.OPENING_IMPULSE to listOf(0, 1, 6, 7, 10),
            TarotArcanaRegister.FORM_AND_MEASURE to listOf(3, 4, 5, 8, 11),
            TarotArcanaRegister.STILLNESS_DEPTH to listOf(2, 9, 12, 18),
            TarotArcanaRegister.CRISIS_PURIFICATION to listOf(13, 15, 16),
            TarotArcanaRegister.RENEWAL_COMPLETION to listOf(14, 17, 19, 20, 21),
        )
        val seen = groups.values.flatten()
        assertEquals((0..21).toList(), seen.sorted())
        groups.forEach { (reg, indices) ->
            indices.forEach { idx ->
                assertEquals("Arcana $idx", reg, registerFor(idx))
            }
        }
        assertEquals(TarotArcanaRegister.OPENING_IMPULSE, registerFor(22))
    }

    @Test
    fun evaluateTrajectoryArcCoversAll25RegisterCombinations() {
        val reps = mapOf(
            TarotArcanaRegister.OPENING_IMPULSE to 0,
            TarotArcanaRegister.FORM_AND_MEASURE to 4,
            TarotArcanaRegister.STILLNESS_DEPTH to 2,
            TarotArcanaRegister.CRISIS_PURIFICATION to 16,
            TarotArcanaRegister.RENEWAL_COMPLETION to 19,
        )
        for ((startReg, startIdx) in reps) {
            for ((endReg, endIdx) in reps) {
                val expected = when {
                    endReg == TarotArcanaRegister.CRISIS_PURIFICATION ->
                        if (startReg == TarotArcanaRegister.CRISIS_PURIFICATION) TarotTrajectoryArc.PROLONGED_RUPTURE
                        else TarotTrajectoryArc.INTO_TRIAL
                    endReg == TarotArcanaRegister.STILLNESS_DEPTH ->
                        if (startReg == TarotArcanaRegister.STILLNESS_DEPTH) TarotTrajectoryArc.DEEP_INCUBATION
                        else TarotTrajectoryArc.INTO_STILLNESS
                    startReg == TarotArcanaRegister.CRISIS_PURIFICATION -> TarotTrajectoryArc.CRISIS_TO_RENEWAL
                    startReg == TarotArcanaRegister.STILLNESS_DEPTH -> TarotTrajectoryArc.DEPTH_TO_CLARITY
                    startReg == TarotArcanaRegister.OPENING_IMPULSE ->
                        if (endReg == TarotArcanaRegister.OPENING_IMPULSE) TarotTrajectoryArc.OPEN_MOMENTUM
                        else TarotTrajectoryArc.IMPULSE_TO_FORM
                    else -> TarotTrajectoryArc.STEADY_CONSOLIDATION
                }
                assertEquals("$startReg -> $endReg", expected, evaluateTrajectoryArc(startIdx, endIdx))
            }
        }
    }

    @Test
    fun analyzeSpreadDynamicsHandlesAllSixSpreadsAndInsufficientCards() {
        assertNull(analyzeSpreadDynamics(reading(TarotSpreadKind.MOMENT_PULSE, listOf(0))))
        assertNull(analyzeSpreadDynamics(reading(TarotSpreadKind.SMALL_CROSS, listOf(0, 1, 2))))

        // SMALL_CROSS: cards[1]=Fire(4) vs cards[2]=Water(2) -> CONTRARY_FIRE_WATER; cards[0]=Tower(16) -> cards[3]=Sun(19) -> CRISIS_TO_RENEWAL
        val cross = analyzeSpreadDynamics(reading(TarotSpreadKind.SMALL_CROSS, listOf(16, 4, 2, 19), turned = setOf(3)))
        assertNotNull(cross)
        assertEquals(TarotElementalDignity.CONTRARY_FIRE_WATER, cross!!.dignity)
        assertEquals(TarotElement.FIRE, cross.leftElement)
        assertEquals(TarotElement.WATER, cross.rightElement)
        assertEquals(TarotTrajectoryArc.CRISIS_TO_RENEWAL, cross.trajectory)
        assertEquals(false, cross.startTurned)
        assertEquals(true, cross.endTurned)

        // 3-card spreads: cards[0] vs cards[1] for dignity; cards[0] -> cards[2] for trajectory
        val threeCardKinds = listOf(
            TarotSpreadKind.FORK_IN_PATH,
            TarotSpreadKind.DIALOGUE_BOUNDARIES,
            TarotSpreadKind.POINT_OF_CLARITY,
            TarotSpreadKind.LUNAR_THRESHOLD,
        )
        for (kind in threeCardKinds) {
            // cards[0]=Magician(1, Air, OPENING), cards[1]=Empress(3, Earth, FORM), cards[2]=Moon(18, Water, STILLNESS)
            val dyn = analyzeSpreadDynamics(reading(kind, listOf(1, 3, 18), turned = setOf(0)))
            assertNotNull("Expected dynamics for $kind", dyn)
            assertEquals(TarotElementalDignity.CONTRARY_AIR_EARTH, dyn!!.dignity)
            assertEquals(TarotTrajectoryArc.INTO_STILLNESS, dyn.trajectory)
            assertTrue(dyn.startTurned)
            assertEquals(false, dyn.endTurned)
        }
        assertEquals(
            listOf("cross_essence", "cross_support", "cross_obstacle", "cross_outcome"),
            TarotDeckCatalog.slotKeysFor(TarotSpreadKind.SMALL_CROSS, TarotLunarWave.FULL_ILLUMINATION),
        )
    }

    @Test
    fun moodOfHandlesSingleCrisisCardInEverySlotForAllSpreadKinds() {
        val crisisCards = listOf(13, 15, 16)
        val calmBase = listOf(0, 1, 2, 3)

        // Calm draw has neither flag set
        for (kind in TarotSpreadKind.entries) {
            val calmIndices = calmBase.take(kind.cardCount)
            val calmMood = LunarTarotCrossMethodology.moodOf(reading(kind, calmIndices))
            assertEquals("Expected calm hasCrisis=false for $kind", false, calmMood.hasCrisis)
            assertEquals("Expected calm crisisInSupport=false for $kind", false, calmMood.crisisInSupport)
        }

        // Single crisis card in each slot of SMALL_CROSS (0..3), each 3-card spread (0..2), and MOMENT_PULSE (0)
        for (crisis in crisisCards) {
            for (kind in TarotSpreadKind.entries) {
                val expectedSupportSlot = when (kind) {
                    TarotSpreadKind.MOMENT_PULSE -> null
                    TarotSpreadKind.SMALL_CROSS,
                    TarotSpreadKind.FORK_IN_PATH,
                    TarotSpreadKind.DIALOGUE_BOUNDARIES,
                    TarotSpreadKind.POINT_OF_CLARITY,
                    TarotSpreadKind.LUNAR_THRESHOLD,
                    -> 1
                }
                assertEquals("supportSlotFor($kind)", expectedSupportSlot, LunarTarotCrossMethodology.supportSlotFor(kind))

                for (slot in 0 until kind.cardCount) {
                    val cards = calmBase.take(kind.cardCount).toMutableList()
                    cards[slot] = crisis
                    val moodFromReading = LunarTarotCrossMethodology.moodOf(reading(kind, cards))
                    val moodDirect = LunarTarotCrossMethodology.moodOf(cards, expectedSupportSlot)
                    assertEquals(moodDirect, moodFromReading)
                    assertTrue("$kind crisis=$crisis at slot=$slot must set hasCrisis", moodFromReading.hasCrisis)
                    assertEquals(
                        "$kind crisis=$crisis at slot=$slot crisisInSupport",
                        slot == expectedSupportSlot,
                        moodFromReading.crisisInSupport,
                    )
                }
            }
        }

        // Out-of-bounds or null supportSlot never flags crisisInSupport
        assertEquals(false, LunarTarotCrossMethodology.moodOf(listOf(13, 1), null).crisisInSupport)
        assertEquals(true, LunarTarotCrossMethodology.moodOf(listOf(13, 1), null).hasCrisis)
        assertEquals(false, LunarTarotCrossMethodology.moodOf(listOf(13), 5).crisisInSupport)
    }
}
