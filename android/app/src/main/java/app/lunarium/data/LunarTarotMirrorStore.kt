package app.lunarium.data

import android.content.Context
import app.lunarium.domain.astronomy.TarotMirrorEntry
import app.lunarium.domain.astronomy.TarotResonanceTag
import java.io.File

/**
 * Local JSON storage for [TarotMirrorEntry] history in `filesDir/lunar_tarot_mirror.json`.
 */
class LunarTarotMirrorStore(private val context: Context) {
    private val storeFile: File
        get() = File(context.applicationContext?.filesDir ?: context.filesDir, FILE_NAME)

    fun loadAll(): List<TarotMirrorEntry> = loadFromFile(storeFile)
    fun upsert(entry: TarotMirrorEntry): List<TarotMirrorEntry> = upsertToFile(storeFile, entry)
    fun updateResonance(entryId: String, resonance: TarotResonanceTag, note: String = ""): List<TarotMirrorEntry> =
        updateResonanceInFile(storeFile, entryId, resonance, note)
    fun updateOutcome(
        entryId: String,
        outcomeNote: String,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): List<TarotMirrorEntry> = updateOutcomeInFile(storeFile, entryId, outcomeNote, nowEpochMillis)
    fun dismissOutcome(entryId: String): List<TarotMirrorEntry> = dismissOutcomeInFile(storeFile, entryId)
    fun delete(entryId: String): List<TarotMirrorEntry> = deleteFromFile(storeFile, entryId)
    fun loadTodayDaily(dayYmd: String): TarotMirrorEntry? = loadTodayDailyFromFile(storeFile, dayYmd)

    companion object {
        private const val FILE_NAME = "lunar_tarot_mirror.json"
        const val MAX_ENTRIES = 180
        const val MAX_NOTE_LENGTH = 160
        const val MAX_QUESTION_LENGTH = 120
        const val MAX_OUTCOME_NOTE_LENGTH = 280

        fun loadFromFile(file: File): List<TarotMirrorEntry> {
            if (!file.isFile) return emptyList()
            val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return emptyList()
            return LunarTarotMirrorCodec.decode(raw).sortedByDescending { it.epochMillis }.take(MAX_ENTRIES)
        }

        fun upsertToFile(file: File, entry: TarotMirrorEntry): List<TarotMirrorEntry> {
            val clean = entry.copy(
                question = entry.question.trim().take(MAX_QUESTION_LENGTH),
                outcomeNote = entry.outcomeNote.trim().take(MAX_OUTCOME_NOTE_LENGTH),
            )
            val next = (loadFromFile(file).filterNot { it.id == clean.id } + clean)
                .sortedByDescending { it.epochMillis }.take(MAX_ENTRIES)
            writeAtomic(file, next)
            return next
        }

        fun updateResonanceInFile(file: File, entryId: String, resonance: TarotResonanceTag, note: String = ""): List<TarotMirrorEntry> {
            val cleanNote = note.trim().take(MAX_NOTE_LENGTH)
            val next = loadFromFile(file).map { e -> if (e.id == entryId) e.copy(resonance = resonance, note = cleanNote) else e }
            writeAtomic(file, next)
            return next
        }

        fun updateOutcomeInFile(
            file: File,
            entryId: String,
            outcomeNote: String,
            nowEpochMillis: Long = System.currentTimeMillis(),
        ): List<TarotMirrorEntry> {
            val cleanNote = outcomeNote.trim().take(MAX_OUTCOME_NOTE_LENGTH)
            val next = loadFromFile(file).map { e ->
                if (e.id == entryId) {
                    e.copy(
                        outcomeNote = cleanNote,
                        outcomeEpochMillis = if (cleanNote.isEmpty()) null else nowEpochMillis,
                        outcomeDismissed = false,
                    )
                } else e
            }
            writeAtomic(file, next)
            return next
        }

        fun dismissOutcomeInFile(file: File, entryId: String): List<TarotMirrorEntry> {
            val next = loadFromFile(file).map { e ->
                if (e.id == entryId) e.copy(outcomeDismissed = true) else e
            }
            writeAtomic(file, next)
            return next
        }

        fun deleteFromFile(file: File, entryId: String): List<TarotMirrorEntry> {
            val next = loadFromFile(file).filterNot { it.id == entryId }
            writeAtomic(file, next)
            return next
        }

        fun loadTodayDailyFromFile(file: File, dayYmd: String): TarotMirrorEntry? =
            loadFromFile(file).firstOrNull { it.isDaily && it.dayYmd == dayYmd }

        private fun writeAtomic(file: File, entries: List<TarotMirrorEntry>) {
            val dir = file.parentFile
            dir?.mkdirs()
            val tmp = File(dir, "${file.name}.tmp")
            tmp.writeText(LunarTarotMirrorCodec.encode(entries), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }
}
