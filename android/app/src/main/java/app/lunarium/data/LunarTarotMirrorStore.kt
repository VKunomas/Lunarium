package app.lunarium.data

import android.content.Context
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotMirrorEntry
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotResonanceTag
import app.lunarium.domain.astronomy.TarotSpreadKind
import java.io.File

/**
 * Pure-Kotlin JSON codec for [TarotMirrorEntry] records (no `org.json.*`).
 */
object LunarTarotMirrorCodec {
    fun encode(entries: List<TarotMirrorEntry>): String {
        val sb = StringBuilder(entries.size * 200 + 2).append('[')
        entries.forEachIndexed { idx, e ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            appendStr(sb, "id", e.id).append(',')
            appendNum(sb, "epochMillis", e.epochMillis).append(',')
            appendStr(sb, "dayYmd", e.dayYmd).append(',')
            appendBool(sb, "isDaily", e.isDaily).append(',')
            appendStr(sb, "spreadKind", e.spreadKind.key).append(',')
            appendIntList(sb, "cardIndices", e.cardIndices).append(',')
            appendBoolList(sb, "turnedFlags", e.turnedFlags).append(',')
            appendNum(sb, "lunarDay", e.lunarDay.toLong()).append(',')
            appendNum(sb, "phaseIndex", e.phaseIndex.toLong()).append(',')
            appendBool(sb, "waxing", e.waxing).append(',')
            appendStr(sb, "lunarWave", e.lunarWave.key).append(',')
            appendStr(sb, "readingStyle", e.readingStyle.key).append(',')
            appendStr(sb, "resonance", e.resonance.key).append(',')
            appendStr(sb, "note", e.note).append(',')
            appendStr(sb, "question", e.question).append(',')
            appendNullableStr(sb, "calibrationState", e.calibrationState?.key).append(',')
            appendStrList(sb, "usedVariantIds", e.usedVariantIds).append(',')
            appendNullableStr(sb, "voiceKey", e.voiceKey)
            sb.append('}')
        }
        return sb.append(']').toString()
    }

    fun decode(raw: String): List<TarotMirrorEntry> =
        if (raw.isBlank()) emptyList() else runCatching { Reader(raw).readArray() }.getOrDefault(emptyList())

    private fun appendStr(sb: StringBuilder, key: String, value: String): StringBuilder = appendEscaped(sb, key).append(':').let { appendEscaped(sb, value) }
    private fun appendNullableStr(sb: StringBuilder, key: String, value: String?): StringBuilder = appendEscaped(sb, key).append(':').let { if (value == null) sb.append("null") else appendEscaped(sb, value) }
    private fun appendNum(sb: StringBuilder, key: String, value: Long): StringBuilder = appendEscaped(sb, key).append(':').append(value)
    private fun appendBool(sb: StringBuilder, key: String, value: Boolean): StringBuilder = appendEscaped(sb, key).append(':').append(value)

    private fun appendIntList(sb: StringBuilder, key: String, items: List<Int>): StringBuilder {
        appendEscaped(sb, key).append(':').append('[')
        items.forEachIndexed { i, v -> if (i > 0) sb.append(','); sb.append(v) }
        return sb.append(']')
    }

    private fun appendBoolList(sb: StringBuilder, key: String, items: List<Boolean>): StringBuilder {
        appendEscaped(sb, key).append(':').append('[')
        items.forEachIndexed { i, v -> if (i > 0) sb.append(','); sb.append(v) }
        return sb.append(']')
    }

    private fun appendStrList(sb: StringBuilder, key: String, items: List<String>): StringBuilder {
        appendEscaped(sb, key).append(':').append('[')
        items.forEachIndexed { i, v -> if (i > 0) sb.append(','); appendEscaped(sb, v) }
        return sb.append(']')
    }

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

    private class Reader(private val src: String) {
        private var pos = 0

        fun readArray(): List<TarotMirrorEntry> {
            skipWs()
            if (peek() != '[') return emptyList()
            pos++
            val result = ArrayList<TarotMirrorEntry>()
            skipWs()
            if (peek() == ']') { pos++; return result }
            while (pos < src.length) {
                skipWs()
                if (peek() != '{') return emptyList()
                readObject()?.let(result::add)
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> { pos++; return result }
                    else -> return result
                }
            }
            return result
        }

        private fun readObject(): TarotMirrorEntry? {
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
            val dayYmd = fields["dayYmd"] as? String ?: return null
            val epochMillis = (fields["epochMillis"] as? Number)?.toLong() ?: return null
            val indices = (fields["cardIndices"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()
            val flags = (fields["turnedFlags"] as? List<*>)?.mapNotNull { it as? Boolean } ?: emptyList()
            val stateKey = fields["calibrationState"] as? String
            val usedVariantIds = (fields["usedVariantIds"] as? List<*>)
                ?.mapNotNull { it as? String }
                ?: emptyList()
            val voiceKey = fields["voiceKey"] as? String
            return TarotMirrorEntry(
                id = id, epochMillis = epochMillis, dayYmd = dayYmd,
                isDaily = fields["isDaily"] as? Boolean ?: false,
                spreadKind = TarotSpreadKind.fromKey(fields["spreadKind"] as? String),
                cardIndices = indices, turnedFlags = flags,
                lunarDay = (fields["lunarDay"] as? Number)?.toInt() ?: 1,
                phaseIndex = (fields["phaseIndex"] as? Number)?.toInt() ?: 0,
                waxing = fields["waxing"] as? Boolean ?: true,
                lunarWave = TarotLunarWave.fromKey(fields["lunarWave"] as? String),
                readingStyle = TarotReadingStyle.fromKey(fields["readingStyle"] as? String),
                resonance = TarotResonanceTag.fromKey(fields["resonance"] as? String),
                note = fields["note"] as? String ?: "",
                calibrationState = stateKey?.let { CalibrationStateTag.fromKey(it) },
                question = (fields["question"] as? String ?: "").trim().take(LunarTarotMirrorStore.MAX_QUESTION_LENGTH),
                usedVariantIds = usedVariantIds,
                voiceKey = voiceKey,
            )
        }

        private fun readValue(): Any? = when (peek()) {
            '"' -> readString()
            '{' -> skipNested()
            '[' -> readList()
            't' -> consumeLiteral("true", true)
            'f' -> consumeLiteral("false", false)
            'n' -> consumeLiteral("null", null)
            else -> readNumber()
        }

        private fun skipNested(): Any? {
            pos++; var depth = 1
            while (pos < src.length && depth > 0) {
                when (src[pos]) {
                    '"' -> readString() ?: return null
                    '{' -> { depth++; pos++ }
                    '}' -> { depth--; pos++ }
                    else -> pos++
                }
            }
            return null
        }

        private fun readList(): List<Any?> {
            pos++
            val list = ArrayList<Any?>()
            skipWs()
            if (peek() == ']') { pos++; return list }
            while (pos < src.length) {
                skipWs()
                list.add(readValue())
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> { pos++; return list }
                    else -> return list
                }
            }
            return list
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
                                val code = src.substring(pos, pos + 4).toIntOrNull(16) ?: return null
                                sb.append(code.toChar()); pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            return null
        }

        private fun consumeLiteral(lit: String, value: Any?): Any? {
            if (!src.startsWith(lit, pos)) throw IllegalArgumentException("Invalid literal at $pos")
            pos += lit.length
            return value
        }

        private fun readNumber(): Long {
            val start = pos
            if (peek() == '-') pos++
            while (pos < src.length && (src[pos].isDigit() || src[pos] == '.')) pos++
            if (pos == start) throw IllegalArgumentException("Expected number at $pos")
            val token = src.substring(start, pos)
            return token.toLongOrNull() ?: token.toDouble().toLong()
        }

        private fun skipWs() { while (pos < src.length && src[pos].isWhitespace()) pos++ }
        private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'
    }
}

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
    fun delete(entryId: String): List<TarotMirrorEntry> = deleteFromFile(storeFile, entryId)
    fun loadTodayDaily(dayYmd: String): TarotMirrorEntry? = loadTodayDailyFromFile(storeFile, dayYmd)

    companion object {
        private const val FILE_NAME = "lunar_tarot_mirror.json"
        const val MAX_ENTRIES = 180
        const val MAX_NOTE_LENGTH = 160
        const val MAX_QUESTION_LENGTH = 120

        fun loadFromFile(file: File): List<TarotMirrorEntry> {
            if (!file.isFile) return emptyList()
            val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return emptyList()
            return LunarTarotMirrorCodec.decode(raw).sortedByDescending { it.epochMillis }.take(MAX_ENTRIES)
        }

        fun upsertToFile(file: File, entry: TarotMirrorEntry): List<TarotMirrorEntry> {
            val clean = entry.copy(question = entry.question.trim().take(MAX_QUESTION_LENGTH))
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
