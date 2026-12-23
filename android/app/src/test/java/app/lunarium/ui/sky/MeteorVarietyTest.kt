package app.lunarium.ui.sky

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class MeteorVarietyTest {
    @Test
    fun reverseDirectionRatioIsAround15To20PercentWithConsistentVectors() {
        val rng = Random(202612)
        val total = 4000
        var reverseCount = 0
        for (i in 0 until total) {
            val m = createMeteorItem(crossSec = 1.1f, rng = rng)
            assertTrue("Meteor must always fall downward (dy > 0), got ${m.dy}", m.dy > 0f)
            if (m.reverseDir) {
                reverseCount++
                assertTrue("Reverse meteor must travel left-to-right (dx > 0), got ${m.dx}", m.dx > 0f)
            } else {
                assertTrue("Standard meteor must travel right-to-left (dx < 0), got ${m.dx}", m.dx < 0f)
            }
        }
        val ratio = reverseCount.toFloat() / total
        assertTrue("Expected reverse ratio ~15-20%, got $ratio", ratio in 0.14f..0.22f)
    }

    @Test
    fun burstGeneratorEmitsSubtlePairsWithValidDelayAndDistinctParameters() {
        val rng = Random(7741)
        var totalPrimaries = 0
        var totalPairs = 0
        val bursts = 800
        for (b in 0 until bursts) {
            val spawns = buildMeteorBurstSpawns(nowSec = 10f, rng = rng)
            assertTrue("Burst must contain at least 1 meteor", spawns.isNotEmpty())
            val primaries = spawns.filter { it.brightCap == null }
            assertTrue("Burst must hold 1..2 primary meteors (no packs), got ${primaries.size}", primaries.size in 1..2)
            val companions = spawns.filter { it.brightCap != null }
            totalPrimaries += primaries.size
            totalPairs += companions.size
            for (c in companions) {
                val matchingPrimary = primaries.firstOrNull { p ->
                    val delay = c.spawnAtSec - p.spawnAtSec
                    delay in (METEOR_PAIR_MIN_DELAY_SEC - 1e-4f)..(METEOR_PAIR_MAX_DELAY_SEC + 1e-4f) &&
                        p.preferredReverse == c.preferredReverse &&
                        p.baseAngleDeg != null && c.baseAngleDeg != null &&
                        abs(c.baseAngleDeg - p.baseAngleDeg) in 3.9f..10.1f
                }
                assertTrue("Companion meteor $c must match a primary with 0.30..0.85s delay and varied angle", matchingPrimary != null)
                assertTrue("Companion brightness cap must stay subtle (<= 0.85f), got ${c.brightCap}", c.brightCap!! <= 0.85f)
            }
        }
        val pairRatio = totalPairs.toFloat() / totalPrimaries
        assertTrue("Expected pair ratio ~12%, got $pairRatio", pairRatio in 0.09f..0.15f)
    }

    @Test
    fun foregroundOfMoonMeteorsAreRareThinSoftAndNeverGlow() {
        val rng = Random(99123)
        val total = 5000
        var nonGlowCount = 0
        var foregroundCount = 0
        for (i in 0 until total) {
            val m = createMeteorItem(crossSec = 1.4f, rng = rng)
            if (m.glow) {
                assertFalse("Glow flash meteor must never render in front of Moon disk", m.foregroundOfMoon)
            } else {
                nonGlowCount++
                if (m.foregroundOfMoon) {
                    foregroundCount++
                    assertFalse(m.glow)
                    assertTrue("Foreground meteor bright=${m.bright} must be soft (0.18..0.44)", m.bright in 0.18f..0.44f)
                    assertTrue("Foreground meteor widthDp=${m.widthDp} must be thin (0.55..1.05)", m.widthDp in 0.55f..1.05f)
                    assertTrue("Foreground meteor tailFrac=${m.tailFrac} must be delicate (0.06..0.14)", m.tailFrac in 0.06f..0.14f)
                    assertTrue("Foreground meteor syFrac=${m.syFrac} should stay in upper-mid sky", m.syFrac in 0.08f..0.48f)
                }
            }
        }
        val fgRatio = foregroundCount.toFloat() / nonGlowCount
        assertTrue("Expected foreground-of-Moon ratio ~10-15% of non-glow meteors, got $fgRatio", fgRatio in 0.09f..0.16f)
        assertEquals(0.18f, METEOR_REVERSE_PROBABILITY, 1e-6f)
        assertEquals(0.12f, METEOR_PAIR_PROBABILITY, 1e-6f)
        assertEquals(0.12f, METEOR_FOREGROUND_MOON_PROBABILITY, 1e-6f)
    }

    @Test
    fun bolideShareAndTailStrokeRichnessAreLivelyAndDistinct() {
        val rng = Random(424242)
        val total = 5000
        var glowCount = 0
        for (i in 0 until total) {
            val m = createMeteorItem(crossSec = 1.2f, rng = rng)
            if (m.glow) {
                glowCount++
                assertTrue("Bolide widthDp=${m.widthDp} must be >= 2.4f", m.widthDp >= 2.4f)
                assertTrue("Bolide tailFrac=${m.tailFrac} must be >= 0.13f", m.tailFrac >= 0.13f)
            } else if (!m.foregroundOfMoon) {
                assertTrue("Standard meteor widthDp=${m.widthDp} must be >= 1.05f", m.widthDp >= 1.05f)
                assertTrue("Standard meteor tailFrac=${m.tailFrac} must be >= 0.10f", m.tailFrac >= 0.10f)
            }
        }
        val bolideRatio = glowCount.toFloat() / total
        assertTrue("Expected bolide share ~16-22%, got $bolideRatio", bolideRatio in 0.16f..0.22f)
        val capped = (0 until 500).map { createMeteorItem(crossSec = 1.0f, rng = rng, brightCap = 0.82f) }
        assertTrue("Companion meteors with brightCap must stay non-glow", capped.none { it.glow })
    }
}
