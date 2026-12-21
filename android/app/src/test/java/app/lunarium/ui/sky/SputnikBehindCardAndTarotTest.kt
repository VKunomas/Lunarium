package app.lunarium.ui.sky

import app.lunarium.domain.astronomy.LunarTarotEngine
import app.lunarium.ui.components.TAROT_CARD_BACK_GOLD_HEX
import app.lunarium.ui.components.TAROT_CARD_BACK_OUTER_BORDER_BASE_ALPHA
import app.lunarium.ui.components.TAROT_PROMPT_COLOR_HEX
import app.lunarium.ui.components.TAROT_PROMPT_FLASH_COLOR_HEX
import app.lunarium.ui.components.TAROT_PROMPT_SCALE_PEAK
import app.lunarium.ui.components.TAROT_PROMPT_SCRIM_ALPHA
import app.lunarium.ui.components.TAROT_PROMPT_SHAKE_DURATION_MS
import app.lunarium.ui.components.TAROT_PROMPT_SHAKE_KEYFRAMES_DP
import app.lunarium.ui.components.TAROT_PROMPT_SHAKE_KEYFRAME_FRACS
import app.lunarium.ui.components.TAROT_TEXT_SHADOW_ALPHA
import app.lunarium.ui.components.TAROT_TEXT_SHADOW_BLUR_PX
import app.lunarium.ui.components.TAROT_TEXT_SHADOW_OFFSET_Y_PX
import app.lunarium.ui.components.TAROT_TITLE_COLOR_HEX
import app.lunarium.ui.components.TAROT_TITLE_SCRIM_ALPHA
import app.lunarium.ui.components.evaluateTarotPromptFlash
import app.lunarium.ui.components.evaluateTarotPromptScale
import app.lunarium.ui.components.evaluateTarotPromptShakeOffsetDp
import app.lunarium.ui.components.isDailyTarotRevealedForDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SputnikBehindCardAndTarotTest {
    @Test
    fun sputnikBehindCardTapAllowedOnlyOnReadingTabsWhenUnconsumedAndHit() {
        for (tab in 1..3) {
            assertTrue(
                "tab=$tab should allow unconsumed behind-card Sputnik tap",
                shouldTriggerSputnikBehindCardTap(tab, anyConsumed = false, endConsumed = false, withinHitRadius = true),
            )
            assertFalse(
                "tab=$tab must block when intermediate event consumed",
                shouldTriggerSputnikBehindCardTap(tab, anyConsumed = true, endConsumed = false, withinHitRadius = true),
            )
            assertFalse(
                "tab=$tab must block when end event consumed",
                shouldTriggerSputnikBehindCardTap(tab, anyConsumed = false, endConsumed = true, withinHitRadius = true),
            )
            assertFalse(
                "tab=$tab must block when outside Sputnik hit radius",
                shouldTriggerSputnikBehindCardTap(tab, anyConsumed = false, endConsumed = false, withinHitRadius = false),
            )
        }
        assertFalse(shouldTriggerSputnikBehindCardTap(0, anyConsumed = false, endConsumed = false, withinHitRadius = true))
        assertFalse(shouldTriggerSputnikBehindCardTap(-1, anyConsumed = false, endConsumed = false, withinHitRadius = true))
    }

    @Test
    fun sputnikTapTriggersAuthenticRhythmicBeaconDurationForThreeDoubleBeeps() {
        // Authentic multi-beat radio beacon runs ~1800-2000ms (beats at 0ms, 620ms, 1240ms -> 3 double-beeps).
        assertTrue(
            "beacon duration=${SPUTNIK_TAP_BEACON_DURATION_MS}ms should be in 1800..2000ms",
            SPUTNIK_TAP_BEACON_DURATION_MS in 1800L..2000L,
        )
        assertEquals(SPUTNIK_TAP_BEACON_DURATION_MS, sputnikTapBeaconDurationMs(playFullFlybyBeep = true))
        assertEquals(0L, sputnikTapBeaconDurationMs(playFullFlybyBeep = false))
    }

    @Test
    fun tarotPromptMicroShakeIsDampedRespectsReducedMotionAndPulsesCleanly() {
        assertTrue(TAROT_PROMPT_SHAKE_DURATION_MS in 300..340)
        assertEquals(TAROT_PROMPT_SHAKE_KEYFRAMES_DP.size, TAROT_PROMPT_SHAKE_KEYFRAME_FRACS.size)
        assertEquals(0f, TAROT_PROMPT_SHAKE_KEYFRAMES_DP.first(), 1e-6f)
        assertEquals(0f, TAROT_PROMPT_SHAKE_KEYFRAMES_DP.last(), 1e-6f)
        assertEquals(0f, TAROT_PROMPT_SHAKE_KEYFRAME_FRACS.first(), 1e-6f)
        assertEquals(1f, TAROT_PROMPT_SHAKE_KEYFRAME_FRACS.last(), 1e-6f)

        // Strictly damped alternating peaks (+5 -> -4.5 -> +3 -> -1.5)
        for (i in 1..3) {
            assertTrue(
                "peak $i should alternate sign",
                TAROT_PROMPT_SHAKE_KEYFRAMES_DP[i] * TAROT_PROMPT_SHAKE_KEYFRAMES_DP[i + 1] < 0f,
            )
            assertTrue(
                "peak $i magnitude should damp strictly",
                abs(TAROT_PROMPT_SHAKE_KEYFRAMES_DP[i + 1]) < abs(TAROT_PROMPT_SHAKE_KEYFRAMES_DP[i]),
            )
        }

        // Motion evaluation
        assertEquals(0f, evaluateTarotPromptShakeOffsetDp(0f, reducedMotion = false), 1e-6f)
        assertEquals(5f, evaluateTarotPromptShakeOffsetDp(0.16f, reducedMotion = false), 1e-4f)
        assertEquals(-4.5f, evaluateTarotPromptShakeOffsetDp(0.36f, reducedMotion = false), 1e-4f)
        assertEquals(3f, evaluateTarotPromptShakeOffsetDp(0.58f, reducedMotion = false), 1e-4f)
        assertEquals(-1.5f, evaluateTarotPromptShakeOffsetDp(0.80f, reducedMotion = false), 1e-4f)
        assertEquals(0f, evaluateTarotPromptShakeOffsetDp(1f, reducedMotion = false), 1e-6f)

        // Scale impulse peaks at 1.06f and returns cleanly to 1.0f
        assertEquals(1f, evaluateTarotPromptScale(0f, reducedMotion = false), 1e-6f)
        assertEquals(TAROT_PROMPT_SCALE_PEAK, evaluateTarotPromptScale(0.25f, reducedMotion = false), 1e-5f)
        assertEquals(1.06f, TAROT_PROMPT_SCALE_PEAK, 1e-5f)
        assertEquals(1f, evaluateTarotPromptScale(1f, reducedMotion = false), 1e-6f)

        // Brightness flash peaks cleanly then fades to 0
        assertEquals(0f, evaluateTarotPromptFlash(0f), 1e-6f)
        assertEquals(1f, evaluateTarotPromptFlash(0.20f), 1e-5f)
        assertTrue(evaluateTarotPromptFlash(0.60f) in 0.45f..0.55f)
        assertEquals(0f, evaluateTarotPromptFlash(1f), 1e-6f)

        // Reduced motion suppresses horizontal shake & scale impulse while keeping gentle flash
        assertEquals(0f, evaluateTarotPromptShakeOffsetDp(0.16f, reducedMotion = true), 1e-6f)
        assertEquals(1f, evaluateTarotPromptScale(0.25f, reducedMotion = true), 1e-6f)
        assertEquals(1f, evaluateTarotPromptFlash(0.20f), 1e-5f)
    }

    @Test
    fun tarotReadabilityTokensAndCardBackGoldBoostStayBalanced() {
        assertEquals(0xFFFFF5D6L, TAROT_TITLE_COLOR_HEX)
        assertEquals(0xFFFFF3DAL, TAROT_PROMPT_COLOR_HEX)
        assertTrue(TAROT_PROMPT_FLASH_COLOR_HEX > TAROT_PROMPT_COLOR_HEX)

        // Soft atmospheric scrims (never opaque boxy rectangles)
        assertTrue(TAROT_TITLE_SCRIM_ALPHA in 0.45f..0.75f)
        assertTrue(TAROT_PROMPT_SCRIM_ALPHA in 0.45f..0.75f)

        // Crisp dark text shadow
        assertTrue(TAROT_TEXT_SHADOW_ALPHA in 0.75f..1.0f)
        assertTrue(TAROT_TEXT_SHADOW_BLUR_PX in 4f..12f)
        assertTrue(TAROT_TEXT_SHADOW_OFFSET_Y_PX in 1f..3f)

        // Card back gold lifted slightly (+~8% border alpha over previous 0.76f)
        assertTrue(TAROT_CARD_BACK_OUTER_BORDER_BASE_ALPHA in 0.82f..0.88f)
        val r = (TAROT_CARD_BACK_GOLD_HEX shr 16) and 0xFF
        val g = (TAROT_CARD_BACK_GOLD_HEX shr 8) and 0xFF
        val b = TAROT_CARD_BACK_GOLD_HEX and 0xFF
        assertTrue("Expected luminous warm gold RGB ($r,$g,$b)", r >= 245 && g >= 215 && b in 135..165)
    }

    @Test
    fun dailyTarotRevealMatchesTodayAndTurnedFlagIsDeterministic() {
        assertFalse(isDailyTarotRevealedForDay("", "2026-12-21"))
        assertFalse(isDailyTarotRevealedForDay("", ""))
        assertFalse(isDailyTarotRevealedForDay("2026-12-20", "2026-12-21"))
        assertTrue(isDailyTarotRevealedForDay("2026-12-21", "2026-12-21"))

        for (arcana in 0..21) {
            assertFalse(
                "disabled turned aspect must always be false for arcana=$arcana",
                LunarTarotEngine.computeDailyTurnedFlag(arcana, lunarDay = 15, resonancePercent = 72, turnedAspectEnabled = false),
            )
            val first = LunarTarotEngine.computeDailyTurnedFlag(arcana, lunarDay = 15, resonancePercent = 72, turnedAspectEnabled = true)
            val second = LunarTarotEngine.computeDailyTurnedFlag(arcana, lunarDay = 15, resonancePercent = 72, turnedAspectEnabled = true)
            assertEquals("turned flag must be deterministic for arcana=$arcana", first, second)
        }
    }
}
