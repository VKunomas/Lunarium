package app.lunarium.data

import android.content.Context
import android.content.SharedPreferences
import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationHorizon
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.companion.CombinatoricsBucket
import app.lunarium.domain.companion.CompanionAffinity
import app.lunarium.domain.companion.CompanionArchetype
import app.lunarium.domain.companion.CompanionCareResult
import app.lunarium.domain.companion.CompanionDayWindow
import app.lunarium.domain.companion.CompanionDialogueSelection
import app.lunarium.domain.companion.CompanionEngine
import app.lunarium.domain.companion.CompanionEpisodeMemory
import app.lunarium.domain.companion.CompanionMilestone
import app.lunarium.domain.companion.CompanionMoodChip
import app.lunarium.domain.companion.CompanionState
import app.lunarium.domain.companion.MatchDetailAxis
import app.lunarium.domain.companion.MatchRecord
import app.lunarium.domain.companion.MatchVerdict
import app.lunarium.domain.copy.CycleTrigger
import app.lunarium.domain.copy.FeedbackAccuracy
import app.lunarium.domain.copy.FeedbackDetail
import kotlin.math.floor

/**
 * Pure-Kotlin JSON codec for [CompanionState] (`schemaVersion = 1`), ready for K-10n `.lunarium`
 * backups. Tolerates null, missing, and unknown future fields without `org.json.*`.
 */
object CompanionBackupCodec {
    fun encodeJson(state: CompanionState): String {
        val sb = StringBuilder(1024).append('{')
        num(sb, "schemaVersion", state.schemaVersion).append(','); bool(sb, "awakened", state.awakened).append(',')
        str(sb, "archetype", state.archetype.key).append(','); num(sb, "stage", state.stage).append(',')
        num(sb, "carePoints", state.carePoints).append(','); intArr(sb, "activeDays", state.activeDays.sorted()).append(',')
        num(sb, "lastContactEpochDay", state.lastContactEpochDay).append(','); num(sb, "lastCareEpochDay", state.lastCareEpochDay).append(',')
        objArr(sb, "milestones", state.milestones) { m ->
            append('{'); num(this, "stage", m.stage).append(','); str(this, "ymd", m.ymd).append(',')
            num(this, "epochDay", m.epochDay).append(','); num(this, "lunarDay", m.lunarDay).append(',')
            num(this, "phaseIndex", m.phaseIndex).append(','); nStr(this, "moodKey", m.moodKey).append(',')
            nNum(this, "physPct", m.physPct).append(','); nNum(this, "emoPct", m.emoPct).append(',')
            nNum(this, "intelPct", m.intelPct).append(','); nStr(this, "summaryNote", m.summaryNote).append('}')
        }.append(',')
        objArr(sb, "combinatorics", state.combinatorics) { b ->
            append('{'); str(this, "signatureKey", b.signatureKey).append(',')
            str(this, "observedMoodKey", b.observedMoodKey).append(','); num(this, "count", b.count).append(',')
            num(this, "hitCount", b.hitCount).append(','); num(this, "lastEpochDay", b.lastEpochDay).append('}')
        }.append(',')
        objArr(sb, "recentMatches", state.recentMatches) { r ->
            append('{'); num(this, "epochDay", r.epochDay).append(','); str(this, "windowKey", r.windowKey).append(',')
            str(this, "verdictKey", r.verdictKey).append(','); nStr(this, "detailAxisKey", r.detailAxisKey).append(',')
            str(this, "ruleId", r.ruleId).append('}')
        }.append(',')
        strArr(sb, "seenPlayOnceIds", state.seenPlayOnceIds.sorted()).append(',')
        strArr(sb, "recentDialogueIds", state.recentDialogueIds).append(',')
        num(sb, "lastDialogueDay", state.lastDialogueDay).append(',')
        str(sb, "lastDialogueWindowKey", state.lastDialogueWindowKey).append(',')
        str(sb, "lastDialogueId", state.lastDialogueId).append(',')
        str(sb, "lastDialogueText", state.lastDialogueText).append(',')
        key(sb, "affinityScores").append('{')
        state.affinityScores.entries.forEachIndexed { i, (k, v) -> if (i > 0) sb.append(','); esc(sb, k.key).append(':').append(v) }
        sb.append("},"); num(sb, "midnightWhispersCount", state.midnightWhispersCount).append(',')
        num(sb, "lastArchetypeSwitchEpochDay", state.lastArchetypeSwitchEpochDay).append(',')
        num(sb, "energyShareCount", state.energyShareCount).append(',')
        CompanionEpisodeCodec.encodeEpisodes(sb, state.recentEpisodes).append(',')
        CompanionEpisodeCodec.encodeTopicScores(sb, state.topicAffinityScores)
        return sb.append('}').toString()
    }

    fun decodeJson(raw: String?): CompanionState? {
        if (raw.isNullOrBlank()) return null
        val root = runCatching { MiniJson(raw).parseObject() }.getOrNull() ?: return null
        val milestones = root.objList("milestones").mapNotNull { m ->
            val st = m.int("stage") ?: return@mapNotNull null
            CompanionMilestone(
                st.coerceIn(CompanionEngine.MIN_STAGE, CompanionEngine.MAX_STAGE), m.str("ymd").orEmpty(),
                m.int("epochDay") ?: 0, (m.int("lunarDay") ?: 1).coerceIn(1, 30), ((m.int("phaseIndex") ?: 0) % 8 + 8) % 8,
                m.str("moodKey"), m.int("physPct"), m.int("emoPct"), m.int("intelPct"), m.str("summaryNote"),
            )
        }
        val combinatorics = root.objList("combinatorics").mapNotNull { b ->
            val sig = b.str("signatureKey") ?: return@mapNotNull null
            val mood = b.str("observedMoodKey") ?: return@mapNotNull null
            CombinatoricsBucket(sig, mood, (b.int("count") ?: 0).coerceAtLeast(0), (b.int("hitCount") ?: 0).coerceAtLeast(0), b.int("lastEpochDay") ?: 0)
        }
        val matches = root.objList("recentMatches").mapNotNull { r ->
            val v = r.str("verdictKey") ?: return@mapNotNull null
            MatchRecord(r.int("epochDay") ?: 0, r.str("windowKey").orEmpty(), v, r.str("detailAxisKey"), r.str("ruleId").orEmpty())
        }
        val affinities = LinkedHashMap<CompanionAffinity, Int>()
        (root["affinityScores"] as? Map<*, *>)?.forEach { (k, v) ->
            val aff = CompanionAffinity.fromKey(k as? String) ?: return@forEach
            (v as? Number)?.toInt()?.let { affinities[aff] = it.coerceAtLeast(0) }
        }
        return CompanionState(
            schemaVersion = (root.int("schemaVersion") ?: CompanionState.CURRENT_SCHEMA_VERSION).coerceAtLeast(1),
            awakened = root["awakened"] as? Boolean ?: false,
            archetype = CompanionArchetype.fromKey(root.str("archetype")),
            stage = (root.int("stage") ?: 1).coerceIn(CompanionEngine.MIN_STAGE, CompanionEngine.MAX_STAGE),
            carePoints = (root.int("carePoints") ?: 0).coerceAtLeast(0),
            activeDays = (root["activeDays"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }?.toSet() ?: emptySet(),
            lastContactEpochDay = root.int("lastContactEpochDay") ?: -1,
            lastCareEpochDay = root.int("lastCareEpochDay") ?: -1,
            milestones = milestones,
            combinatorics = combinatorics.takeLast(CompanionEngine.MAX_COMBINATORICS_BUCKETS),
            recentMatches = matches.takeLast(CompanionEngine.MAX_RECENT_MATCHES),
            seenPlayOnceIds = (root["seenPlayOnceIds"] as? List<*>)?.mapNotNull { it as? String }?.toSet() ?: emptySet(),
            recentDialogueIds = (root["recentDialogueIds"] as? List<*>)?.mapNotNull { it as? String }?.takeLast(CompanionEngine.MAX_RECENT_DIALOGUE_IDS) ?: emptyList(),
            lastDialogueDay = root.int("lastDialogueDay") ?: -1,
            lastDialogueWindowKey = root.str("lastDialogueWindowKey").orEmpty(),
            lastDialogueId = root.str("lastDialogueId").orEmpty(),
            lastDialogueText = root.str("lastDialogueText").orEmpty(),
            affinityScores = affinities,
            midnightWhispersCount = (root.int("midnightWhispersCount") ?: 0).coerceAtLeast(0),
            lastArchetypeSwitchEpochDay = root.int("lastArchetypeSwitchEpochDay") ?: -1,
            energyShareCount = (root.int("energyShareCount") ?: 0).coerceAtLeast(0),
            recentEpisodes = CompanionEpisodeCodec.decodeEpisodes(root["recentEpisodes"]),
            topicAffinityScores = CompanionEpisodeCodec.decodeTopicScores(root["topicAffinityScores"]),
        )
    }

    private fun Map<*, *>.str(k: String): String? = this[k] as? String
    private fun Map<*, *>.int(k: String): Int? = (this[k] as? Number)?.toInt()
    private fun Map<*, *>.objList(k: String): List<Map<*, *>> = (this[k] as? List<*>)?.mapNotNull { it as? Map<*, *> } ?: emptyList()
    private fun key(sb: StringBuilder, k: String): StringBuilder = esc(sb, k).append(':')
    private fun str(sb: StringBuilder, k: String, v: String): StringBuilder = esc(key(sb, k), v)
    private fun nStr(sb: StringBuilder, k: String, v: String?): StringBuilder = key(sb, k).let { if (v == null) it.append("null") else esc(it, v) }
    private fun num(sb: StringBuilder, k: String, v: Int): StringBuilder = key(sb, k).append(v)
    private fun nNum(sb: StringBuilder, k: String, v: Int?): StringBuilder = key(sb, k).append(v ?: "null")
    private fun bool(sb: StringBuilder, k: String, v: Boolean): StringBuilder = key(sb, k).append(v)
    private fun intArr(sb: StringBuilder, k: String, xs: List<Int>): StringBuilder { key(sb, k).append('['); xs.forEachIndexed { i, v -> if (i > 0) sb.append(','); sb.append(v) }; return sb.append(']') }
    private fun strArr(sb: StringBuilder, k: String, xs: List<String>): StringBuilder { key(sb, k).append('['); xs.forEachIndexed { i, v -> if (i > 0) sb.append(','); esc(sb, v) }; return sb.append(']') }
    private fun <T> objArr(sb: StringBuilder, k: String, xs: List<T>, w: StringBuilder.(T) -> Unit): StringBuilder { key(sb, k).append('['); xs.forEachIndexed { i, v -> if (i > 0) sb.append(','); sb.w(v) }; return sb.append(']') }
    private fun esc(sb: StringBuilder, v: String): StringBuilder = CompanionEpisodeCodec.escJson(sb, v)

    private class MiniJson(private val s: String) {
        private var p = 0
        fun parseObject(): Map<String, Any?>? {
            ws(); if (ch() != '{') return null; p++
            val out = LinkedHashMap<String, Any?>()
            ws(); if (ch() == '}') { p++; return out }
            while (p < s.length) {
                ws(); val k = readStr() ?: return null
                ws(); if (ch() != ':') return null; p++; ws()
                out[k] = readVal()
                ws(); when (ch()) { ',' -> p++; '}' -> { p++; return out }; else -> return null }
            }
            return null
        }
        private fun parseArray(): List<Any?>? {
            if (ch() != '[') return null; p++
            val out = ArrayList<Any?>()
            ws(); if (ch() == ']') { p++; return out }
            while (p < s.length) {
                ws(); out.add(readVal())
                ws(); when (ch()) { ',' -> p++; ']' -> { p++; return out }; else -> return null }
            }
            return null
        }
        private fun readVal(): Any? = when (ch()) {
            '"' -> readStr(); '{' -> parseObject(); '[' -> parseArray()
            't' -> lit("true", true); 'f' -> lit("false", false); 'n' -> lit("null", null)
            else -> readNum()
        }
        private fun lit(w: String, v: Any?): Any? {
            if (!s.startsWith(w, p)) throw IllegalArgumentException("Bad literal at $p")
            p += w.length; return v
        }
        private fun readNum(): Number {
            val st = p; if (ch() == '-') p++
            while (p < s.length && (s[p].isDigit() || s[p] in ".eE+-")) p++
            if (p == st) throw IllegalArgumentException("Bad number at $p")
            return s.substring(st, p).let { it.toLongOrNull() ?: it.toDouble() }
        }
        private fun readStr(): String? {
            if (ch() != '"') return null; p++
            val sb = StringBuilder()
            while (p < s.length) when (val c = s[p++]) {
                '"' -> return sb.toString()
                '\\' -> if (p >= s.length) return null else when (val e = s[p++]) {
                    '"', '\\', '/' -> sb.append(e); 'n' -> sb.append('\n'); 'r' -> sb.append('\r'); 't' -> sb.append('\t')
                    'u' -> if (p + 4 > s.length) return null else { sb.append(s.substring(p, p + 4).toInt(16).toChar()); p += 4 }
                    else -> sb.append(e)
                }
                else -> sb.append(c)
            }
            return null
        }
        private fun ws() { while (p < s.length && s[p].isWhitespace()) p++ }
        private fun ch(): Char = if (p < s.length) s[p] else '\u0000'
    }
}

/**
 * Local persistence for [CompanionState] and single-bus bridge writing check-ins & match verdicts
 * into [LunarCalibrationStore] and [CopyCoreStore] (ZERO duplicate SQLite/check-in tables).
 */
class CompanionStore(context: Context) {
    private val appContext: Context = context.applicationContext ?: context
    private val prefs: SharedPreferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): CompanionState = synchronized(LOCK) { CompanionBackupCodec.decodeJson(prefs.getString(KEY_STATE, null)) ?: CompanionState() }
    fun save(state: CompanionState) = synchronized(LOCK) { prefs.edit().putString(KEY_STATE, CompanionBackupCodec.encodeJson(state)).apply() }

    @Suppress("LongParameterList")
    fun recordCheckInToSingleBus(
        state: CompanionState,
        mood: CompanionMoodChip,
        dayYmd: String,
        moon: MoonInfo,
        window: CompanionDayWindow,
        loadedCopyContext: LoadedCopyContext,
        nowMillis: Long = System.currentTimeMillis(),
    ): CompanionCareResult {
        val ctx = loadedCopyContext.context
        val lunarDay = floor(moon.age).toInt().coerceIn(0, 29) + 1
        val phaseIndex = moon.nameIndex.coerceIn(0, 7)
        val bio = loadedCopyContext.biorhythm
        val res = CompanionEngine.recordCareAndCheckIn(state, ctx.localEpochDay, dayYmd, window, mood, lunarDay, phaseIndex, bio?.physicalPercent, bio?.emotionalPercent, bio?.intellectualPercent)
        val (calState, bodyScore, emoScore, mindScore) = when (mood) {
            CompanionMoodChip.CLEAR_CALM -> BusTuple(CalibrationStateTag.STEADY, 4, 4, 4)
            CompanionMoodChip.LOW_ENERGY -> BusTuple(CalibrationStateTag.LOW_ENERGY, 2, 3, 3)
            CompanionMoodChip.BUSY_MIND -> BusTuple(CalibrationStateTag.ANXIOUS, 3, 2, 4)
            CompanionMoodChip.NEED_QUIET -> BusTuple(CalibrationStateTag.UNCERTAIN, 3, 3, 2)
        }
        val intraday = when (window) {
            CompanionDayWindow.MORNING -> IntradayLunarWindow.MORNING_VECTOR
            CompanionDayWindow.DAY -> IntradayLunarWindow.MIDDAY_CHECKIN
            CompanionDayWindow.EVENING -> IntradayLunarWindow.EVENING_SHIFT
            CompanionDayWindow.MIDNIGHT -> IntradayLunarWindow.NIGHT_ECHO
        }
        runCatching {
            LunarCalibrationStore(appContext).save(
                LunarCalibrationSnapshot(
                    id = "companion_$dayYmd", epochMillis = nowMillis, dayYmd = dayYmd,
                    lunarDay = lunarDay, phaseIndex = phaseIndex, window = intraday,
                    stateTag = calState, aimTag = CalibrationAimTag.GENTLE_PACE,
                    bodyEnergy = bodyScore * 20, mentalClarity = mindScore * 20,
                    emotionalGrounding = emoScore * 20, horizon = CalibrationHorizon.REST_OF_DAY,
                ),
            )
        }
        if (bio != null) runCatching {
            loadedCopyContext.store.recordCalibrationCorrelation(ctx.localEpochDay, bodyScore, emoScore, mindScore, bio.physicalPercent, bio.emotionalPercent, bio.intellectualPercent, (moon.illum * 100.0).toInt().coerceIn(0, 100))
        }
        save(res.state)
        return res
    }

    @Suppress("LongParameterList")
    fun recordConversationEpisode(
        state: CompanionState,
        episode: CompanionEpisodeMemory,
        mood: CompanionMoodChip,
        dayYmd: String,
        moon: MoonInfo,
        window: CompanionDayWindow,
        loadedCopyContext: LoadedCopyContext,
        usedPromptIds: List<String>,
        resolvedEpisodeId: String? = null,
        nowMillis: Long = System.currentTimeMillis(),
    ): CompanionCareResult {
        val res = recordCheckInToSingleBus(state, mood, dayYmd, moon, window, loadedCopyContext, nowMillis)
        val nextEpisodes = CompanionEpisodeCodec.appendEpisode(res.state.recentEpisodes, episode, resolvedEpisodeId)
        val nextPromptIds = CompanionEpisodeCodec.appendUsedPromptIds(res.state.recentDialogueIds, usedPromptIds)
        val nextState = res.state.copy(recentEpisodes = nextEpisodes, recentDialogueIds = nextPromptIds)
        save(nextState)
        return res.copy(state = nextState)
    }

    @JvmOverloads
    fun recordMatchToSingleBus(
        state: CompanionState,
        verdict: MatchVerdict,
        detailAxis: MatchDetailAxis?,
        selection: CompanionDialogueSelection,
        window: CompanionDayWindow,
        loadedCopyContext: LoadedCopyContext,
        topicKey: String? = null,
    ): CompanionState {
        val ctx = loadedCopyContext.context
        val updated = CompanionEngine.recordMatchVerdict(
            state, ctx.localEpochDay, window, verdict, detailAxis, selection.id, selection.signatureKey,
        )
        val next = updated.copy(
            topicAffinityScores = CompanionEpisodeCodec.nudgeTopicAffinity(updated.topicAffinityScores, topicKey, verdict),
        )
        val accuracy = when (verdict) {
            MatchVerdict.HIT -> FeedbackAccuracy.SPOT_ON
            MatchVerdict.PARTIAL -> FeedbackAccuracy.PARTIAL
            MatchVerdict.MISS -> FeedbackAccuracy.DIFFERENT
        }
        val detail = when (detailAxis) {
            MatchDetailAxis.ENERGY -> FeedbackDetail.ENERGY
            MatchDetailAxis.TONE -> FeedbackDetail.TONE
            MatchDetailAxis.EMOTION, MatchDetailAxis.FOCUS -> FeedbackDetail.TOPIC
            null -> null
        }
        val triggers = ctx.criticalChannels.ifEmpty { setOf(ctx.dominantTrigger, CycleTrigger.SKY_PHASE) }
        runCatching { loadedCopyContext.store.recordEveningEcho(ctx.localEpochDay, accuracy, detail, triggers) }
        save(next)
        return next
    }

    private data class BusTuple(val tag: CalibrationStateTag, val body: Int, val emo: Int, val mind: Int)
    companion object {
        private val LOCK = Any(); const val PREFS_NAME = "lunarium_companion_v1"; private const val KEY_STATE = "state_json_v1"
    }
}
