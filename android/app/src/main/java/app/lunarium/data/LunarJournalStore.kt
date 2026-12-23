package app.lunarium.data

import android.content.Context
import java.io.File

enum class JournalMood { CALM, INSPIRED, DREAMY, REFLECTIVE, ENERGIZED }

data class LunarJournalEntry(
    val id: String,
    val ymd: String,
    val epochMillis: Long,
    val phaseNameIndex: Int,
    val illumPercent: Int,
    val lunarDay: Int,
    val mood: JournalMood,
    val note: String,
    val updatedAtMillis: Long,
    /** Structured Evening Echo accuracy: `SPOT_ON`, `PARTIAL` or `DIFFERENT`. */
    val echoAccuracy: String? = null,
    /** Optional Evening Echo detail: `TONE`, `TOPIC` or `ENERGY`. */
    val echoDetail: String? = null,
) {
    /**
     * Editing a note must never erase a structured rating: when this entry carries no
     * [echoAccuracy], both echo fields are inherited from [existing] (same id).
     */
    fun preserveEchoFields(existing: LunarJournalEntry?): LunarJournalEntry =
        if (existing == null || existing.id != id || echoAccuracy != null) {
            this
        } else {
            copy(echoAccuracy = existing.echoAccuracy, echoDetail = echoDetail ?: existing.echoDetail)
        }
}

/**
 * Pure-Kotlin JSON array codec for [LunarJournalEntry] (no `org.json.*` or Android stubs).
 */
object LunarJournalCodec {
    private val ECHO_ACCURACY_KEYS = setOf("SPOT_ON", "PARTIAL", "DIFFERENT")
    private val ECHO_DETAIL_KEYS = setOf("TONE", "TOPIC", "ENERGY")

    fun encode(entries: List<LunarJournalEntry>): String {
        val sb = StringBuilder(entries.size * 160 + 2).append('[')
        entries.forEachIndexed { index, e ->
            if (index > 0) sb.append(',')
            sb.append('{')
            appendStr(sb, "id", e.id).append(',')
            appendStr(sb, "ymd", e.ymd).append(',')
            appendNum(sb, "epochMillis", e.epochMillis).append(',')
            appendNum(sb, "phaseNameIndex", e.phaseNameIndex.toLong()).append(',')
            appendNum(sb, "illumPercent", e.illumPercent.toLong()).append(',')
            appendNum(sb, "lunarDay", e.lunarDay.toLong()).append(',')
            appendStr(sb, "mood", e.mood.name).append(',')
            appendStr(sb, "note", e.note).append(',')
            appendNum(sb, "updatedAtMillis", e.updatedAtMillis)
            e.echoAccuracy?.let { sb.append(','); appendStr(sb, "echoAccuracy", it) }
            e.echoDetail?.let { sb.append(','); appendStr(sb, "echoDetail", it) }
            sb.append('}')
        }
        return sb.append(']').toString()
    }

    fun decode(raw: String): List<LunarJournalEntry> =
        if (raw.isBlank()) emptyList() else runCatching { JsonArrayReader(raw).readEntries() }.getOrDefault(emptyList())

    private fun appendStr(sb: StringBuilder, key: String, value: String): StringBuilder {
        appendEscaped(sb, key).append(':')
        return appendEscaped(sb, value)
    }

    private fun appendNum(sb: StringBuilder, key: String, value: Long): StringBuilder =
        appendEscaped(sb, key).append(':').append(value)

    private fun appendEscaped(sb: StringBuilder, value: String): StringBuilder {
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (ch.code < 0x20) sb.append("\\u").append(ch.code.toString(16).padStart(4, '0')) else sb.append(ch)
            }
        }
        return sb.append('"')
    }

    private class JsonArrayReader(private val src: String) {
        private var pos = 0

        fun readEntries(): List<LunarJournalEntry> {
            skipWs()
            if (peek() != '[') return emptyList()
            pos++
            val result = ArrayList<LunarJournalEntry>()
            skipWs()
            if (peek() == ']') { pos++; return result }
            while (pos < src.length) {
                skipWs()
                if (peek() == '{') readObject()?.let(result::add) else return emptyList()
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> { pos++; return result }
                    else -> return result
                }
            }
            return result
        }

        private fun readObject(): LunarJournalEntry? {
            if (peek() != '{') return null
            pos++
            val fields = HashMap<String, Any?>()
            skipWs()
            if (peek() == '}') { pos++; return null }
            while (pos < src.length) {
                skipWs()
                val key = readString() ?: return null
                skipWs()
                if (peek() != ':') return null
                pos++; skipWs()
                fields[key] = readValue()
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    '}' -> { pos++; break }
                    else -> return null
                }
            }
            val id = fields["id"] as? String ?: return null
            val epochMillis = (fields["epochMillis"] as? Long) ?: return null
            val moodName = fields["mood"] as? String
            return LunarJournalEntry(
                id = id,
                ymd = fields["ymd"] as? String ?: "",
                epochMillis = epochMillis,
                phaseNameIndex = (fields["phaseNameIndex"] as? Long)?.toInt() ?: 0,
                illumPercent = (fields["illumPercent"] as? Long)?.toInt() ?: 0,
                lunarDay = (fields["lunarDay"] as? Long)?.toInt() ?: 1,
                mood = JournalMood.entries.firstOrNull { it.name == moodName } ?: JournalMood.CALM,
                note = fields["note"] as? String ?: "",
                updatedAtMillis = (fields["updatedAtMillis"] as? Long) ?: epochMillis,
                echoAccuracy = (fields["echoAccuracy"] as? String)?.takeIf { it in ECHO_ACCURACY_KEYS },
                echoDetail = (fields["echoDetail"] as? String)?.takeIf { it in ECHO_DETAIL_KEYS },
            )
        }

        private fun readValue(): Any? = when (peek()) {
            '"' -> readString()
            '{' -> skipNested('{', '}')
            '[' -> skipNested('[', ']')
            't' -> consumeLiteral("true", true)
            'f' -> consumeLiteral("false", false)
            'n' -> consumeLiteral("null", null)
            else -> readLong()
        }

        private fun skipNested(open: Char, close: Char): Any? {
            pos++; var depth = 1
            while (pos < src.length && depth > 0) {
                when (src[pos]) {
                    '"' -> readString()
                    open -> { depth++; pos++ }
                    close -> { depth--; pos++ }
                    else -> pos++
                }
            }
            return null
        }

        private fun consumeLiteral(lit: String, value: Any?): Any? {
            if (!src.startsWith(lit, pos)) throw IllegalArgumentException("Invalid literal at $pos")
            pos += lit.length
            return value
        }

        private fun readLong(): Long {
            val start = pos
            if (peek() == '-') pos++
            while (pos < src.length && (src[pos].isDigit() || src[pos] == '.')) pos++
            if (pos == start) throw IllegalArgumentException("Expected number at $pos")
            val token = src.substring(start, pos)
            return token.toLongOrNull() ?: token.toDouble().toLong()
        }

        private fun readString(): String? {
            if (peek() != '"') return null
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                when (val c = src[pos++]) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) return null
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'n' -> sb.append('\n'); 'r' -> sb.append('\r'); 't' -> sb.append('\t')
                            'b' -> sb.append('\b'); 'f' -> sb.append('\u000C')
                            'u' -> {
                                if (pos + 4 > src.length) return null
                                sb.append(src.substring(pos, pos + 4).toInt(16).toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            return null
        }

        private fun skipWs() { while (pos < src.length && src[pos].isWhitespace()) pos++ }
        private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'
    }
}

/**
 * Offline JSON persistence for personal lunar journal notes in `filesDir/lunar_journal.json`.
 */
object LunarJournalStore {
    private const val FILE_NAME = "lunar_journal.json"

    fun sortEntries(entries: List<LunarJournalEntry>): List<LunarJournalEntry> =
        entries.sortedWith(compareByDescending<LunarJournalEntry> { it.epochMillis }.thenByDescending { it.updatedAtMillis })

    fun load(context: Context): List<LunarJournalEntry> = loadFromFile(File(context.applicationContext.filesDir, FILE_NAME))
    fun upsert(context: Context, entry: LunarJournalEntry): List<LunarJournalEntry> = upsertToFile(File(context.applicationContext.filesDir, FILE_NAME), entry)
    fun delete(context: Context, id: String): List<LunarJournalEntry> = deleteFromFile(File(context.applicationContext.filesDir, FILE_NAME), id)

    fun loadFromFile(file: File): List<LunarJournalEntry> {
        if (!file.isFile) return emptyList()
        val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return emptyList()
        return sortEntries(LunarJournalCodec.decode(raw))
    }

    fun upsertToFile(file: File, entry: LunarJournalEntry): List<LunarJournalEntry> {
        val existing = loadFromFile(file)
        val merged = entry.preserveEchoFields(existing.firstOrNull { it.id == entry.id })
        val next = sortEntries(existing.filterNot { it.id == entry.id } + merged)
        file.parentFile?.mkdirs()
        file.writeText(LunarJournalCodec.encode(next), Charsets.UTF_8)
        return next
    }

    fun deleteFromFile(file: File, id: String): List<LunarJournalEntry> {
        val next = sortEntries(loadFromFile(file).filterNot { it.id == id })
        file.parentFile?.mkdirs()
        file.writeText(LunarJournalCodec.encode(next), Charsets.UTF_8)
        return next
    }
}
