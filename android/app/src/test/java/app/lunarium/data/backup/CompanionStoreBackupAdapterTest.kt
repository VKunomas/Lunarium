package app.lunarium.data.backup

import app.lunarium.domain.companion.CombinatoricsBucket
import app.lunarium.domain.companion.CompanionAffinity
import app.lunarium.domain.companion.CompanionArchetype
import app.lunarium.domain.companion.CompanionEpisodeMemory
import app.lunarium.domain.companion.CompanionMilestone
import app.lunarium.domain.companion.CompanionState
import app.lunarium.domain.companion.MatchRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class CompanionStoreBackupAdapterTest {
    private val testIterations = 1_000

    private class InMemoryPrefStorage : BackupPrefStorage {
        val buckets = LinkedHashMap<String, MutableMap<String, BackupPrefValue>>()
        override fun readBucket(bucketName: String): Map<String, BackupPrefValue> = buckets[bucketName]?.toMap() ?: emptyMap()
        override fun writeBucketsAtomically(buckets: Map<String, Map<String, BackupPrefValue>>) {
            for ((name, entries) in buckets) this.buckets[name] = LinkedHashMap(entries)
        }
        fun clear() = buckets.clear()
    }

    private class JvmCompanionAdapter(
        var current: CompanionState = CompanionState(),
        override val supportedSchemaVersion: Int = CompanionState.CURRENT_SCHEMA_VERSION,
    ) : CompanionBackupAdapter {
        var restoreCalls: Int = 0
        override fun readForBackup(): CompanionBackupSection? =
            if (CompanionBackupSectionCodec.isUntouched(current)) null else CompanionBackupSectionCodec.encodeState(current)
        override fun restoreFromBackup(section: CompanionBackupSection?): CompanionRestoreOutcome {
            restoreCalls++
            val (outcome, decoded) = CompanionBackupSectionCodec.decodeState(section, supportedSchemaVersion)
            if (outcome == CompanionRestoreOutcome.APPLIED && decoded != null) current = decoded
            return outcome
        }
    }

    private fun richCompanionState(): CompanionState = CompanionState(
        schemaVersion = CompanionState.CURRENT_SCHEMA_VERSION,
        awakened = true,
        archetype = CompanionArchetype.CRYSTAL,
        stage = 4,
        carePoints = 42,
        activeDays = setOf(20440, 20441, 20445, 20446),
        lastContactEpochDay = 20446,
        lastCareEpochDay = 20445,
        milestones = listOf(
            CompanionMilestone(2, "2026-12-20", 20442, 11, 2, "clear_calm", 74, 61, 88, "Тихий рассвет"),
            CompanionMilestone(4, "2026-12-24", 20446, 15, 4, "busy_mind", 55, 49, 92, null),
        ),
        combinatorics = listOf(CombinatoricsBucket("phase4_day15_evening", "clear_calm", 5, 4, 20446)),
        recentMatches = listOf(
            MatchRecord(20445, "evening", "hit", "energy", "rule_sky_01"),
            MatchRecord(20446, "midnight", "partial", null, "rule_night_07"),
        ),
        seenPlayOnceIds = setOf("awaken_crystal", "stage_2_note", "midnight_echo_1"),
        recentDialogueIds = listOf("d1", "d2", "d3"),
        lastDialogueDay = 20446,
        lastDialogueWindowKey = "midnight",
        lastDialogueId = "d3",
        lastDialogueText = "Полночь держит тишину ровно.",
        affinityScores = linkedMapOf(CompanionAffinity.SKY_HUNTER to 7, CompanionAffinity.NIGHT_KEEPER to 12),
        midnightWhispersCount = 9,
        recentEpisodes = listOf(
            CompanionEpisodeMemory("ep_1", 20445, "2026-12-23", "evening", 2, "heavy_talk", "busy_mind", "crystal", "Спор с коллегой", "hard_choice", false),
            CompanionEpisodeMemory("ep_2", 20446, "2026-12-24", "midnight", 2, "quiet_calm", "clear_calm", "crystal", null, null, true),
        ),
        topicAffinityScores = linkedMapOf("heavy_talk" to 4, "quiet_calm" to -1),
    )

    private fun withTempDir(block: (File) -> Unit) {
        val dir = Files.createTempDirectory("lunarium-companion-backup-test").toFile()
        try { block(dir) } finally { dir.deleteRecursively() }
    }

    @Test
    fun richCompanionStateRoundTripsLosslesslyForBothEncryptionModes() = withTempDir { dir ->
        val fileStorage = AndroidBackupFileStorage(dir)
        val prefs = InMemoryPrefStorage()
        File(dir, LunariumBackupStoreSchema.JOURNAL_FILE).writeText("""[{"id":"j1","note":"Keep"}]""", Charsets.UTF_8)
        prefs.buckets["lunarium_prefs"] = linkedMapOf("profile_name" to BackupPrefValue(BackupPrefType.STRING, value = "Вера"))
        val expected = richCompanionState()

        for (password in listOf(null, "lunarium-pw-99".toCharArray())) {
            val exporter = LunariumBackupEngine(fileStorage, prefs, JvmCompanionAdapter(current = expected))
            val exported = exporter.createBackup("1.0.9", 1735000000000L, password = password, iterations = testIterations)
            assertTrue(exported.header.summary.hasCompanion)
            assertEquals(CompanionState.CURRENT_SCHEMA_VERSION, exported.header.summary.companionSchemaVersion)

            dir.listFiles()?.forEach { it.delete() }
            prefs.clear()
            val targetAdapter = JvmCompanionAdapter(current = CompanionState())
            val result = LunariumBackupEngine(fileStorage, prefs, targetAdapter).restoreBackup(exported.bytes, password)
            assertTrue(result is BackupCodecResult.Ok)
            assertEquals(CompanionRestoreOutcome.APPLIED, (result as BackupCodecResult.Ok).value.companionOutcome)
            assertEquals(expected, targetAdapter.current)
        }
    }

    @Test
    fun archiveWithoutCompanionLeavesExistingStateUntouched() = withTempDir { dir ->
        val fileStorage = AndroidBackupFileStorage(dir)
        val prefs = InMemoryPrefStorage()
        assertTrue(CompanionBackupSectionCodec.isUntouched(CompanionState()))
        val exported = LunariumBackupEngine(fileStorage, prefs, JvmCompanionAdapter(CompanionState()))
            .createBackup("1.0.9", 1735000000000L, iterations = testIterations)
        assertFalse(exported.header.summary.hasCompanion)

        val localState = richCompanionState()
        val targetAdapter = JvmCompanionAdapter(current = localState)
        val result = LunariumBackupEngine(fileStorage, prefs, targetAdapter).restoreBackup(exported.bytes)
        assertTrue(result is BackupCodecResult.Ok)
        assertEquals(CompanionRestoreOutcome.NOT_PRESENT, (result as BackupCodecResult.Ok).value.companionOutcome)
        assertEquals(0, targetAdapter.restoreCalls)
        assertEquals(localState, targetAdapter.current)
    }

    @Test
    fun newerCompanionSchemaIsSkippedWithoutTouchingLocalStateAndRestoresOtherData() = withTempDir { dir ->
        val fileStorage = AndroidBackupFileStorage(dir)
        val prefs = InMemoryPrefStorage()
        File(dir, LunariumBackupStoreSchema.JOURNAL_FILE).writeText("""[{"id":"j9","note":"Restored"}]""", Charsets.UTF_8)
        prefs.buckets["lunarium_prefs"] = linkedMapOf("profile_name" to BackupPrefValue(BackupPrefType.STRING, value = "Ольга"))

        val futureSource = object : CompanionBackupAdapter {
            override val supportedSchemaVersion: Int = 99
            override fun readForBackup() = CompanionBackupSection(99, """{"schemaVersion":99,"awakened":true}""")
            override fun restoreFromBackup(section: CompanionBackupSection?) = CompanionRestoreOutcome.SKIPPED_UNSUPPORTED_VERSION
        }
        val exported = LunariumBackupEngine(fileStorage, prefs, futureSource)
            .createBackup("1.9.0", 1735000000000L, iterations = testIterations)
        assertEquals(99, exported.header.summary.companionSchemaVersion)

        dir.listFiles()?.forEach { it.delete() }
        prefs.clear()
        val localState = richCompanionState()
        val targetAdapter = JvmCompanionAdapter(current = localState)
        val result = LunariumBackupEngine(fileStorage, prefs, targetAdapter).restoreBackup(exported.bytes)
        assertTrue(result is BackupCodecResult.Ok)
        assertEquals(CompanionRestoreOutcome.SKIPPED_UNSUPPORTED_VERSION, (result as BackupCodecResult.Ok).value.companionOutcome)
        assertEquals(0, targetAdapter.restoreCalls)
        assertEquals(localState, targetAdapter.current)
        assertEquals("""[{"id":"j9","note":"Restored"}]""", File(dir, LunariumBackupStoreSchema.JOURNAL_FILE).readText(Charsets.UTF_8))
        assertEquals("Ольга", prefs.readBucket("lunarium_prefs")["profile_name"]?.value)
    }

    @Test
    fun sectionCodecRejectsInvalidPayloadAndNewerVersion() {
        val (badOutcome, badState) = CompanionBackupSectionCodec.decodeState(CompanionBackupSection(1, "{not-valid-json"))
        assertEquals(CompanionRestoreOutcome.SKIPPED_INVALID_PAYLOAD, badOutcome)
        assertNull(badState)

        val (futureOutcome, futureState) = CompanionBackupSectionCodec.decodeState(CompanionBackupSection(99, """{"schemaVersion":99}"""))
        assertEquals(CompanionRestoreOutcome.SKIPPED_UNSUPPORTED_VERSION, futureOutcome)
        assertNull(futureState)

        val (okOutcome, okState) = CompanionBackupSectionCodec.decodeState(CompanionBackupSectionCodec.encodeState(richCompanionState()))
        assertEquals(CompanionRestoreOutcome.APPLIED, okOutcome)
        assertNotNull(okState)
        assertEquals(2, okState!!.recentEpisodes.size)
        assertEquals(linkedMapOf("heavy_talk" to 4, "quiet_calm" to -1), okState.topicAffinityScores)

        // State with only recentEpisodes is no longer considered untouched.
        val onlyEpisodes = CompanionState(
            recentEpisodes = listOf(CompanionEpisodeMemory("ep_only", 20400, "2026-11-08", "morning", 1, "low_energy", "low_energy", "flower")),
        )
        assertFalse(CompanionBackupSectionCodec.isUntouched(onlyEpisodes))
    }

    @Test
    fun backupRoundTripsSixtyEpisodesAndDecodesLegacyJsonWithoutEpisodes() {
        val seventy = (1..70).map { i ->
            CompanionEpisodeMemory(
                id = "ep_$i", epochDay = 20_400 + i, ymd = "2026-12-${((i % 28) + 1).toString().padStart(2, '0')}",
                windowKey = "evening", lunarPhaseBucket = i % 4, topicKey = "unfinished_tasks",
                moodKey = "busy_mind", archetypeKey = "flower", userNote = if (i % 5 == 0) "Note $i" else null,
                bridgePromptKey = "br_$i", closed = i % 2 == 0,
            )
        }
        val section = CompanionBackupSectionCodec.encodeState(CompanionState(awakened = true, recentEpisodes = seventy))
        val (outcome, decoded) = CompanionBackupSectionCodec.decodeState(section)
        assertEquals(CompanionRestoreOutcome.APPLIED, outcome)
        assertEquals(CompanionState.MAX_RECENT_EPISODES, decoded!!.recentEpisodes.size)
        assertEquals("ep_11", decoded.recentEpisodes.first().id)
        assertEquals("ep_70", decoded.recentEpisodes.last().id)

        val legacy = CompanionBackupSection(1, """{"schemaVersion":1,"awakened":true,"archetype":"crystal","stage":2}""")
        val (legacyOutcome, legacyState) = CompanionBackupSectionCodec.decodeState(legacy)
        assertEquals(CompanionRestoreOutcome.APPLIED, legacyOutcome)
        assertTrue(legacyState!!.recentEpisodes.isEmpty())
        assertTrue(legacyState.topicAffinityScores.isEmpty())
    }
}
