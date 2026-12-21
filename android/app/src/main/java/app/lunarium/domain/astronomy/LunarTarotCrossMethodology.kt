package app.lunarium.domain.astronomy

import app.lunarium.domain.copy.CopyMood

/**
 * Pure-JVM Elemental Dignities (Golden Dawn / classical pairings) and Major Arcana
 * trajectory arc methodology for 3-card and 4-card Tarot spreads.
 */
object LunarTarotCrossMethodology {
    /**
     * Computes crisis mood across ALL cards in a spread (contract C2).
     * Support slot: Small Cross = 1, three-card spreads = 1, single card = null.
     */
    fun moodOf(cardIndices: List<Int>, supportSlot: Int?): CopyMood {
        val hasCrisis = cardIndices.any { LunarTarotAntiRepeatDirector.isCrisisArcana(it) }
        val crisisInSupport = supportSlot != null &&
            supportSlot in cardIndices.indices &&
            LunarTarotAntiRepeatDirector.isCrisisArcana(cardIndices[supportSlot])
        return CopyMood(hasCrisis = hasCrisis, crisisInSupport = crisisInSupport)
    }

    fun supportSlotFor(kind: TarotSpreadKind): Int? = when (kind) {
        TarotSpreadKind.MOMENT_PULSE -> null
        TarotSpreadKind.SMALL_CROSS,
        TarotSpreadKind.FORK_IN_PATH,
        TarotSpreadKind.POINT_OF_CLARITY,
        TarotSpreadKind.DIALOGUE_BOUNDARIES,
        TarotSpreadKind.LUNAR_THRESHOLD,
        -> 1
    }

    fun moodOf(reading: TarotSpreadReading): CopyMood =
        moodOf(reading.cards.map { it.arcanaIndex }, supportSlotFor(reading.spreadKind))
}
enum class TarotElementalDignity {
    SAME_ELEMENT, FRIENDLY_ACTIVE, FRIENDLY_RECEPTIVE,
    CONTRARY_FIRE_WATER, CONTRARY_AIR_EARTH,
    NEUTRAL_FIRE_EARTH, NEUTRAL_WATER_AIR,
}

enum class TarotArcanaRegister {
    OPENING_IMPULSE, FORM_AND_MEASURE, STILLNESS_DEPTH, CRISIS_PURIFICATION, RENEWAL_COMPLETION,
}

enum class TarotTrajectoryArc {
    CRISIS_TO_RENEWAL, DEPTH_TO_CLARITY, IMPULSE_TO_FORM, STEADY_CONSOLIDATION,
    INTO_STILLNESS, DEEP_INCUBATION, INTO_TRIAL, PROLONGED_RUPTURE, OPEN_MOMENTUM,
}

data class TarotSpreadDynamics(
    val dignity: TarotElementalDignity,
    val leftElement: TarotElement,
    val rightElement: TarotElement,
    val trajectory: TarotTrajectoryArc,
    val startTurned: Boolean,
    val endTurned: Boolean,
)

fun evaluateElementalDignity(first: TarotElement, second: TarotElement): TarotElementalDignity {
    if (first == second) return TarotElementalDignity.SAME_ELEMENT
    return when (first) {
        TarotElement.FIRE -> when (second) {
            TarotElement.AIR -> TarotElementalDignity.FRIENDLY_ACTIVE
            TarotElement.WATER -> TarotElementalDignity.CONTRARY_FIRE_WATER
            TarotElement.EARTH -> TarotElementalDignity.NEUTRAL_FIRE_EARTH
            TarotElement.FIRE -> TarotElementalDignity.SAME_ELEMENT
        }
        TarotElement.AIR -> when (second) {
            TarotElement.FIRE -> TarotElementalDignity.FRIENDLY_ACTIVE
            TarotElement.EARTH -> TarotElementalDignity.CONTRARY_AIR_EARTH
            TarotElement.WATER -> TarotElementalDignity.NEUTRAL_WATER_AIR
            TarotElement.AIR -> TarotElementalDignity.SAME_ELEMENT
        }
        TarotElement.WATER -> when (second) {
            TarotElement.EARTH -> TarotElementalDignity.FRIENDLY_RECEPTIVE
            TarotElement.FIRE -> TarotElementalDignity.CONTRARY_FIRE_WATER
            TarotElement.AIR -> TarotElementalDignity.NEUTRAL_WATER_AIR
            TarotElement.WATER -> TarotElementalDignity.SAME_ELEMENT
        }
        TarotElement.EARTH -> when (second) {
            TarotElement.WATER -> TarotElementalDignity.FRIENDLY_RECEPTIVE
            TarotElement.AIR -> TarotElementalDignity.CONTRARY_AIR_EARTH
            TarotElement.FIRE -> TarotElementalDignity.NEUTRAL_FIRE_EARTH
            TarotElement.EARTH -> TarotElementalDignity.SAME_ELEMENT
        }
    }
}

fun registerFor(arcanaIndex: Int): TarotArcanaRegister =
    when (arcanaIndex.mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT)) {
        0, 1, 6, 7, 10 -> TarotArcanaRegister.OPENING_IMPULSE
        3, 4, 5, 8, 11 -> TarotArcanaRegister.FORM_AND_MEASURE
        2, 9, 12, 18 -> TarotArcanaRegister.STILLNESS_DEPTH
        13, 15, 16 -> TarotArcanaRegister.CRISIS_PURIFICATION
        else -> TarotArcanaRegister.RENEWAL_COMPLETION
    }

fun evaluateTrajectoryArc(startArcanaIndex: Int, endArcanaIndex: Int): TarotTrajectoryArc {
    val start = registerFor(startArcanaIndex)
    val end = registerFor(endArcanaIndex)
    return when {
        end == TarotArcanaRegister.CRISIS_PURIFICATION ->
            if (start == TarotArcanaRegister.CRISIS_PURIFICATION) {
                TarotTrajectoryArc.PROLONGED_RUPTURE
            } else {
                TarotTrajectoryArc.INTO_TRIAL
            }
        end == TarotArcanaRegister.STILLNESS_DEPTH ->
            if (start == TarotArcanaRegister.STILLNESS_DEPTH) {
                TarotTrajectoryArc.DEEP_INCUBATION
            } else {
                TarotTrajectoryArc.INTO_STILLNESS
            }
        start == TarotArcanaRegister.CRISIS_PURIFICATION -> TarotTrajectoryArc.CRISIS_TO_RENEWAL
        start == TarotArcanaRegister.STILLNESS_DEPTH -> TarotTrajectoryArc.DEPTH_TO_CLARITY
        start == TarotArcanaRegister.OPENING_IMPULSE ->
            if (end == TarotArcanaRegister.OPENING_IMPULSE) {
                TarotTrajectoryArc.OPEN_MOMENTUM
            } else {
                TarotTrajectoryArc.IMPULSE_TO_FORM
            }
        else -> TarotTrajectoryArc.STEADY_CONSOLIDATION
    }
}

fun analyzeSpreadDynamics(reading: TarotSpreadReading): TarotSpreadDynamics? {
    val cards = reading.cards
    return when (reading.spreadKind) {
        TarotSpreadKind.SMALL_CROSS -> {
            if (cards.size < 4) return null
            val left = TarotDeckCatalog.metaFor(cards[1].arcanaIndex).element
            val right = TarotDeckCatalog.metaFor(cards[2].arcanaIndex).element
            TarotSpreadDynamics(
                dignity = evaluateElementalDignity(left, right),
                leftElement = left,
                rightElement = right,
                trajectory = evaluateTrajectoryArc(cards[0].arcanaIndex, cards[3].arcanaIndex),
                startTurned = cards[0].isTurned,
                endTurned = cards[3].isTurned,
            )
        }
        TarotSpreadKind.FORK_IN_PATH,
        TarotSpreadKind.DIALOGUE_BOUNDARIES,
        TarotSpreadKind.POINT_OF_CLARITY,
        TarotSpreadKind.LUNAR_THRESHOLD,
        -> {
            if (cards.size < 3) return null
            val left = TarotDeckCatalog.metaFor(cards[0].arcanaIndex).element
            val right = TarotDeckCatalog.metaFor(cards[1].arcanaIndex).element
            TarotSpreadDynamics(
                dignity = evaluateElementalDignity(left, right),
                leftElement = left,
                rightElement = right,
                trajectory = evaluateTrajectoryArc(cards[0].arcanaIndex, cards[2].arcanaIndex),
                startTurned = cards[0].isTurned,
                endTurned = cards[2].isTurned,
            )
        }
        TarotSpreadKind.MOMENT_PULSE -> null
    }
}
