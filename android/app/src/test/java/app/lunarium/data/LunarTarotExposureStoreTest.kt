package app.lunarium.data

import app.lunarium.domain.copy.CopyExposureLog
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.ExposureRecord
import app.lunarium.ui.i18n.TarotQuestionChipItem
import app.lunarium.ui.i18n.selectChipsFromPool
import app.lunarium.ui.passport.LunarTarotCardExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarTarotExposureStoreTest {
    @Test
    fun legacyMigrationFoldsSynthesisUnderLegacyNamespaceAndPreservesChipDays() {
        val today = 20_800
        val migrated = LunarTarotAntiRepeatStore.migrateLegacy(
            existingLogRaw = null,
            legacySynthesisRaw = "dc_same_1,tc_open_2",
            legacyChipRaw = "chip_a=20795,chip_old=20750,chip_future=20900",
            todayDayIndex = today,
        )
        assertEquals(
            setOf("dc_same_1", "tc_open_2"),
            CopyExposureLog.recentIdsLastN(migrated, LunarTarotAntiRepeatStore.NS_SYNTH_LEGACY, 50),
        )
        val recentChips = CopyExposureLog.recentIds(migrated, LunarTarotAntiRepeatStore.NS_CHIP, today, 30)
        assertTrue("chip_a" in recentChips)
        assertTrue("future chip must clamp, not drop", "chip_future" in recentChips)
        assertFalse("expired chip should be pruned", "chip_old" in recentChips)
        val futureRec = migrated.first { it.namespace == LunarTarotAntiRepeatStore.NS_CHIP && it.variantId == "chip_future" }
        assertEquals(today, futureRec.day)
    }

    @Test
    fun recentSynthesisIdsRespectsNamespaceAndLast50() {
        var records = emptyList<ExposureRecord>()
        val today = 20_800
        val crossIds = (1..60).map { "cross_v$it" }
        val forkIds = listOf("fork_v1", "fork_v2")
        records = CopyExposureLog.record(records, LunarTarotAntiRepeatStore.synthNamespace("small_cross"), crossIds, today)
        records = CopyExposureLog.record(records, LunarTarotAntiRepeatStore.synthNamespace("fork_in_path"), forkIds, today)

        val recentCross = CopyExposureLog.recentIdsLastN(records, LunarTarotAntiRepeatStore.synthNamespace("small_cross"), 50)
        val recentFork = CopyExposureLog.recentIdsLastN(records, LunarTarotAntiRepeatStore.synthNamespace("fork_in_path"), 50)
        assertEquals(50, recentCross.size)
        assertTrue("cross_v60" in recentCross)
        assertFalse("cross_v1" in recentCross)
        assertEquals(setOf("fork_v1", "fork_v2"), recentFork)
    }

    @Test
    fun chipWindowSurvivesClockRollbackAndWorstCaseFits4096Bytes() {
        val today = 20_800
        var records = emptyList<ExposureRecord>()
        val chips = (1..20).map { "chip_bucket_long_key_$it" }
        records = CopyExposureLog.record(records, LunarTarotAntiRepeatStore.NS_CHIP, chips, today)
        // Roll clock back 5 days: future entries clamp to rolled-back day and remain intact
        val rolledBack = CopyExposureLog.prune(records, today - 5, windowDays = 30)
        val chipKeysAfterRollback = CopyExposureLog.recentIds(rolledBack, LunarTarotAntiRepeatStore.NS_CHIP, today - 5, 30)
        assertEquals(chips.toSet(), chipKeysAfterRollback)

        // Realistic worst-case load: 6 spreads * 50 long ids + 64 chips + 30 daily
        var heavy = emptyList<ExposureRecord>()
        for (kind in listOf("moment_pulse", "fork_in_path", "point_of_clarity", "dialogue_boundaries", "lunar_threshold", "small_cross")) {
            val ids = (1..50).map { "synth_${kind}_block_variant_$it" }
            heavy = CopyExposureLog.record(heavy, LunarTarotAntiRepeatStore.synthNamespace(kind), ids, today)
        }
        heavy = CopyExposureLog.record(heavy, LunarTarotAntiRepeatStore.NS_CHIP, (1..64).map { "spr_point_of_clarity_q_$it" }, today)
        heavy = CopyExposureLog.record(heavy, LunarTarotAntiRepeatStore.NS_DAILY, (1..30).map { "daily_voice_lead_variant_$it" }, today)
        val encoded = CopyExposureLog.encode(heavy)
        assertTrue("Encoded size ${encoded.toByteArray(Charsets.UTF_8).size} exceeds 4096", encoded.toByteArray(Charsets.UTF_8).size <= CopyExposureLog.MAX_BYTES)
    }

    @Test
    fun sequenceMapRoundTripsPerSpreadKind() {
        val seq = mapOf("small_cross" to 7, "fork_in_path" to 3, "moment_pulse" to 12)
        val encoded = LunarTarotAntiRepeatStore.encodeSequenceMap(seq)
        assertEquals(seq, LunarTarotAntiRepeatStore.decodeSequenceMap(encoded))
    }

    @Test
    fun chipsAreStableSameDayNoRepeat12DaysOn15BucketAndDivergeAcrossSeeds() {
        val bucket = (1..15).map { TarotQuestionChipItem("syn_q_$it", "Question number $it?") }
        val seedA = CopySeed.personSeed(9_200, 1L)
        val seedB = CopySeed.personSeed(9_201, 2L)

        // Same day stability
        val run1 = selectChipsFromPool(bucket, "syn_bucket", 1, seedA, 20_800)
        val run2 = selectChipsFromPool(bucket, "syn_bucket", 1, seedA, 20_800)
        assertEquals(run1, run2)

        // No repeat for 12 consecutive days on 15-item bucket when recording picks
        val recent = mutableSetOf<String>()
        val lastSeen = mutableMapOf<String, Int>()
        val picked12 = mutableListOf<String>()
        for (day in 20_800 until 20_812) {
            val pick = selectChipsFromPool(bucket, "syn_bucket", 1, seedA, day, recent, emptySet(), lastSeen).single()
            assertTrue("Repeat chip ${pick.key} on day $day", pick.key !in picked12)
            picked12 += pick.key
            recent += pick.key
            lastSeen[pick.key] = day
        }
        assertEquals(12, picked12.distinct().size)

        // Two different personSeeds diverge (<= 30% equal over 30 days)
        var equalDays = 0
        for (day in 20_800 until 20_830) {
            val a = selectChipsFromPool(bucket, "syn_bucket", 1, seedA, day).single().key
            val b = selectChipsFromPool(bucket, "syn_bucket", 1, seedB, day).single().key
            if (a == b) equalDays += 1
        }
        assertTrue("Expected <= 9/30 equal chips, got $equalDays/30", equalDays <= 9)
    }

    @Test
    fun exporterFitsSynthesisBoxMatchesRealWrapBudget() {
        val measure = { s: String -> s.length * 15f } // ~57 chars/line @ 860px
        val shortText = "Core — The Sun; Outcome — The World. Clear path ahead."
        assertTrue(LunarTarotCardExporter.fitsSynthesisBox(shortText, measure))
        val overflowText = (1..120).joinToString(" ") { "word$it" }
        assertFalse(LunarTarotCardExporter.fitsSynthesisBox(overflowText, measure))
    }
}
