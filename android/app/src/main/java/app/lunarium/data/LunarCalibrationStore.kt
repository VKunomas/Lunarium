package app.lunarium.data

import android.content.Context
import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationHorizon
import app.lunarium.domain.astronomy.CalibrationNeedTag
import app.lunarium.domain.astronomy.CalibrationPressureTag
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import java.io.File

/**
 * Pure-Kotlin JSON codec for [LunarCalibrationSnapshot] history (no `org.json.*`).
 */
object LunarCalibrationCodec {
    fun encode(entries: List<LunarCalibrationSnapshot>): String {
        val sb = StringBuilder(entries.size * 220 + 2).append('[')
        entries.forEachIndexed { index, e ->
            if (index > 0) sb.append(',')
            sb.append('{')
            appendStr(sb, "id", e.id).append(',')
            appendNum(sb, "epochMillis", e.epochMillis).append(',')
            appendStr(sb, "dayYmd", e.dayYmd).append(',')
            appendNum(sb, "lunarDay", e.lunarDay.toLong()).append(',')
            appendNum(sb, "phaseIndex", e.phaseIndex.toLong()).append(',')
            appendStr(sb, "window", e.window.key).append(',')
            appendStr(sb, "stateTag", e.stateTag.key).append(',')
            appendStr(sb, "aimTag", e.aimTag.key).append(',')
            appendBool(sb, "isDeep", e.isDeep).append(',')
            appendNum(sb, "bodyEnergy", e.bodyEnergy.toLong()).append(',')
            appendNum(sb, "mentalClarity", e.mentalClarity.toLong()).append(',')
            appendNum(sb, "emotionalGrounding", e.emotionalGrounding.toLong()).append(',')
            appendStrList(sb, "pressureTags", e.pressureTags.map { it.key }).append(',')
            appendNullableStr(sb, "needTag", e.needTag?.key).append(',')
            appendStr(sb, "horizon", e.horizon.key)
            sb.append('}')
        }
        return sb.append(']').toString()
    }

    fun decode(raw: String): List<LunarCalibrationSnapshot> =
        if (raw.isBlank()) {
            emptyList()
        } else {
            runCatching { JsonReader(raw).readSnapshots() }.getOrDefault(emptyList())
        }

    private fun appendStr(sb: StringBuilder, key: String, value: String): StringBuilder =
        appendEscaped(sb, key).append(':').let { appendEscaped(sb, value) }

    private fun appendNullableStr(sb: StringBuilder, key: String, value: String?): StringBuilder =
        appendEscaped(sb, key).append(':').let { if (value == null) sb.append("null") else appendEscaped(sb, value) }

    private fun appendNum(sb: StringBuilder, key: String, value: Long): StringBuilder =
        appendEscaped(sb, key).append(':').append(value)

    private fun appendBool(sb: StringBuilder, key: String, value: Boolean): StringBuilder =
        appendEscaped(sb, key).append(':').append(value)

    private fun appendStrList(sb: StringBuilder, key: String, items: List<String>): StringBuilder {
        appendEscaped(sb, key).append(':').append('[')
        items.forEachIndexed { idx, item ->
            if (idx > 0) sb.append(',')
            appendEscaped(sb, item)
        }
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

    private class JsonReader(private val src: String) {
        private var pos = 0

        fun readSnapshots(): List<LunarCalibrationSnapshot> {
            skipWs()
            if (peek() != '[') return emptyList()
            pos++
            val result = ArrayList<LunarCalibrationSnapshot>()
            skipWs()
            if (peek() == ']') { pos++; return result }
            while (pos < src.length) {
                skipWs()
                if (peek() != '{') return result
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

        private fun readObject(): LunarCalibrationSnapshot? {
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
            val epochMillis = fields["epochMillis"] as? Long ?: return null
            val windowRaw = fields["window"] as? String
            val rawPressures = (fields["pressureTags"] as? List<*>)
                ?.mapNotNull { (it as? String)?.let(CalibrationPressureTag::fromKey) }
                ?: emptyList()
            return LunarCalibrationSnapshot(
                id = id,
                epochMillis = epochMillis,
                dayYmd = fields["dayYmd"] as? String ?: "",
                lunarDay = ((fields["lunarDay"] as? Long)?.toInt() ?: 1).coerceIn(1, 30),
                phaseIndex = ((fields["phaseIndex"] as? Long)?.toInt() ?: 0).mod(8),
                window = IntradayLunarWindow.entries.firstOrNull { it.key == windowRaw || it.name == windowRaw }
                    ?: IntradayLunarWindow.MORNING_VECTOR,
                stateTag = CalibrationStateTag.fromKey(fields["stateTag"] as? String),
                aimTag = CalibrationAimTag.fromKey(fields["aimTag"] as? String),
                isDeep = fields["isDeep"] as? Boolean ?: false,
                bodyEnergy = ((fields["bodyEnergy"] as? Long)?.toInt() ?: 50).coerceIn(0, 100),
                mentalClarity = ((fields["mentalClarity"] as? Long)?.toInt() ?: 50).coerceIn(0, 100),
                emotionalGrounding = ((fields["emotionalGrounding"] as? Long)?.toInt() ?: 50).coerceIn(0, 100),
                pressureTags = rawPressures,
                needTag = (fields["needTag"] as? String)?.let(CalibrationNeedTag::fromKey),
                horizon = CalibrationHorizon.fromKey(fields["horizon"] as? String),
            )
        }

        private fun readValue(): Any? = when (peek()) {
            '"' -> readString()
            '{' -> skipNested('{', '}')
            '[' -> readStringArray()
            't' -> consumeLiteral("true", true)
            'f' -> consumeLiteral("false", false)
            'n' -> consumeLiteral("null", null)
            else -> readLong()
        }

        private fun readStringArray(): List<String> {
            pos++
            val list = ArrayList<String>()
            skipWs()
            if (peek() == ']') { pos++; return list }
            while (pos < src.length) {
                skipWs()
                when (peek()) {
                    '"' -> readString()?.let(list::add)
                    ']' -> { pos++; return list }
                    else -> readValue()
                }
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> { pos++; return list }
                    else -> return list
                }
            }
            return list
        }

        private fun skipNested(open: Char, close: Char): Any? {
            pos++
            var depth = 1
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
 * Local JSON storage for [LunarCalibrationSnapshot] history in `filesDir/lunar_calibrations.json`.
 */
class LunarCalibrationStore(private val context: Context) {
    private val storeFile: File
        get() = File(context.applicationContext.filesDir, FILE_NAME)

    fun loadHistory(): List<LunarCalibrationSnapshot> = loadFromFile(storeFile)

    fun loadToday(dayYmd: String): LunarCalibrationSnapshot? =
        loadHistory().firstOrNull { it.dayYmd == dayYmd }

    fun save(snapshot: LunarCalibrationSnapshot): List<LunarCalibrationSnapshot> =
        saveToFile(storeFile, snapshot)

    fun clearToday(dayYmd: String): List<LunarCalibrationSnapshot> =
        clearTodayFromFile(storeFile, dayYmd)

    companion object {
        private const val FILE_NAME = "lunar_calibrations.json"
        const val MAX_ENTRIES = 90

        fun sortHistory(entries: List<LunarCalibrationSnapshot>): List<LunarCalibrationSnapshot> =
            entries.sortedByDescending { it.epochMillis }.take(MAX_ENTRIES)

        fun loadFromFile(file: File): List<LunarCalibrationSnapshot> {
            if (!file.isFile) return emptyList()
            val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return emptyList()
            return sortHistory(LunarCalibrationCodec.decode(raw))
        }

        fun loadTodayFromFile(file: File, dayYmd: String): LunarCalibrationSnapshot? =
            loadFromFile(file).firstOrNull { it.dayYmd == dayYmd }

        fun saveToFile(file: File, snapshot: LunarCalibrationSnapshot): List<LunarCalibrationSnapshot> {
            val next = sortHistory(loadFromFile(file).filterNot { it.id == snapshot.id } + snapshot)
            file.parentFile?.mkdirs()
            file.writeText(LunarCalibrationCodec.encode(next), Charsets.UTF_8)
            return next
        }

        fun clearTodayFromFile(file: File, dayYmd: String): List<LunarCalibrationSnapshot> {
            val next = sortHistory(loadFromFile(file).filterNot { it.dayYmd == dayYmd })
            file.parentFile?.mkdirs()
            file.writeText(LunarCalibrationCodec.encode(next), Charsets.UTF_8)
            return next
        }
    }
}
