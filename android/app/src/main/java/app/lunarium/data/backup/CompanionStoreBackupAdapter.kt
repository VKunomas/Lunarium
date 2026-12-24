package app.lunarium.data.backup

import android.content.Context
import app.lunarium.data.CompanionBackupCodec
import app.lunarium.data.CompanionStore
import app.lunarium.domain.companion.CompanionState

/**
 * Pure-JVM helper bridging [CompanionState] and `.lunarium` [CompanionBackupSection]
 * without requiring an Android [Context].
 */
object CompanionBackupSectionCodec {
    fun isUntouched(state: CompanionState): Boolean =
        !state.awakened &&
            state.milestones.isEmpty() &&
            state.recentMatches.isEmpty() &&
            state.combinatorics.isEmpty() &&
            state.seenPlayOnceIds.isEmpty() &&
            state.recentEpisodes.isEmpty() &&
            state.topicAffinityScores.isEmpty()

    fun encodeState(state: CompanionState): CompanionBackupSection = CompanionBackupSection(
        schemaVersion = state.schemaVersion,
        payloadJson = CompanionBackupCodec.encodeJson(state),
    )

    fun decodeState(
        section: CompanionBackupSection?,
        supportedSchemaVersion: Int = CompanionState.CURRENT_SCHEMA_VERSION,
    ): Pair<CompanionRestoreOutcome, CompanionState?> {
        if (section == null) return CompanionRestoreOutcome.NOT_PRESENT to null
        if (section.schemaVersion > supportedSchemaVersion) {
            return CompanionRestoreOutcome.SKIPPED_UNSUPPORTED_VERSION to null
        }
        val decoded = CompanionBackupCodec.decodeJson(section.payloadJson)
            ?: return CompanionRestoreOutcome.SKIPPED_INVALID_PAYLOAD to null
        return CompanionRestoreOutcome.APPLIED to decoded
    }
}

/**
 * Android [CompanionBackupAdapter] backed by the existing [CompanionStore].
 * Performs zero writes when the backup section is absent, newer, or invalid.
 */
class CompanionStoreBackupAdapter(private val context: Context) : CompanionBackupAdapter {
    private val appContext: Context = context.applicationContext ?: context

    override val supportedSchemaVersion: Int = CompanionState.CURRENT_SCHEMA_VERSION

    override fun readForBackup(): CompanionBackupSection? {
        val state = CompanionStore(appContext).load()
        if (CompanionBackupSectionCodec.isUntouched(state)) return null
        return CompanionBackupSectionCodec.encodeState(state)
    }

    override fun restoreFromBackup(section: CompanionBackupSection?): CompanionRestoreOutcome {
        val (outcome, decoded) = CompanionBackupSectionCodec.decodeState(section, supportedSchemaVersion)
        if (outcome == CompanionRestoreOutcome.APPLIED && decoded != null) {
            CompanionStore(appContext).save(decoded)
        }
        return outcome
    }
}
