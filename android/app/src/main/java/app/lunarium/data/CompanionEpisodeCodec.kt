package app.lunarium.data

import app.lunarium.domain.companion.CompanionEpisodeMemory
import app.lunarium.domain.companion.CompanionState
import app.lunarium.domain.companion.MatchVerdict

/**
 * Pure-Kotlin serialization and state-update helpers for Companion episodic memory
 * (`recentEpisodes`, capped at [CompanionState.MAX_RECENT_EPISODES]) and `topicAffinityScores`.
 */
object CompanionEpisodeCodec {
    const val MIN_TOPIC_AFFINITY = -6
    const val MAX_TOPIC_AFFINITY = 12

    fun encodeEpisodes(sb: StringBuilder, episodes: List<CompanionEpisodeMemory>): StringBuilder {
        sb.append('"').append("recentEpisodes").append("\":[")
        episodes.takeLast(CompanionState.MAX_RECENT_EPISODES).forEachIndexed { i, ep ->
            if (i > 0) sb.append(',')
            sb.append('{')
            str(sb, "id", ep.id).append(',')
            num(sb, "epochDay", ep.epochDay).append(',')
            str(sb, "ymd", ep.ymd).append(',')
            str(sb, "windowKey", ep.windowKey).append(',')
            num(sb, "lunarPhaseBucket", ep.lunarPhaseBucket).append(',')
            str(sb, "topicKey", ep.topicKey).append(',')
            str(sb, "moodKey", ep.moodKey).append(',')
            str(sb, "archetypeKey", ep.archetypeKey).append(',')
            nStr(sb, "userNote", ep.userNote).append(',')
            nStr(sb, "bridgePromptKey", ep.bridgePromptKey).append(',')
            sb.append("\"closed\":").append(ep.closed)
            sb.append('}')
        }
        return sb.append(']')
    }

    fun decodeEpisodes(rawList: Any?): List<CompanionEpisodeMemory> {
        val items = (rawList as? List<*>) ?: return emptyList()
        return items.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val id = m["id"] as? String ?: return@mapNotNull null
            val epochDay = (m["epochDay"] as? Number)?.toInt() ?: return@mapNotNull null
            CompanionEpisodeMemory(
                id = id,
                epochDay = epochDay,
                ymd = m["ymd"] as? String ?: "",
                windowKey = m["windowKey"] as? String ?: "morning",
                lunarPhaseBucket = (((m["lunarPhaseBucket"] as? Number)?.toInt() ?: 0) % 4 + 4) % 4,
                topicKey = m["topicKey"] as? String ?: "unknown",
                moodKey = m["moodKey"] as? String ?: "clear_calm",
                archetypeKey = m["archetypeKey"] as? String ?: "flower",
                userNote = m["userNote"] as? String,
                bridgePromptKey = m["bridgePromptKey"] as? String,
                closed = m["closed"] as? Boolean ?: false,
            )
        }.takeLast(CompanionState.MAX_RECENT_EPISODES)
    }

    fun encodeTopicScores(sb: StringBuilder, scores: Map<String, Int>): StringBuilder {
        sb.append("\"topicAffinityScores\":{")
        scores.entries.forEachIndexed { i, (k, v) ->
            if (i > 0) sb.append(',')
            escJson(sb, k).append(':').append(v.coerceIn(MIN_TOPIC_AFFINITY, MAX_TOPIC_AFFINITY))
        }
        return sb.append('}')
    }

    fun decodeTopicScores(rawMap: Any?): Map<String, Int> {
        val map = rawMap as? Map<*, *> ?: return emptyMap()
        val out = LinkedHashMap<String, Int>()
        map.forEach { (k, v) ->
            val key = k as? String ?: return@forEach
            val score = (v as? Number)?.toInt() ?: return@forEach
            out[key] = score.coerceIn(MIN_TOPIC_AFFINITY, MAX_TOPIC_AFFINITY)
        }
        return out
    }

    fun appendEpisode(
        current: List<CompanionEpisodeMemory>,
        episode: CompanionEpisodeMemory,
        resolvedEpisodeId: String?,
    ): List<CompanionEpisodeMemory> {
        val marked = if (resolvedEpisodeId.isNullOrBlank()) {
            current
        } else {
            current.map { if (it.id == resolvedEpisodeId) it.copy(closed = true) else it }
        }
        val withoutDup = marked.filterNot { it.id == episode.id }
        return (withoutDup + episode).takeLast(CompanionState.MAX_RECENT_EPISODES)
    }

    fun appendUsedPromptIds(
        existing: List<String>,
        usedPromptIds: List<String>,
        cap: Int = CompanionState.MAX_USED_PROMPT_IDS,
    ): List<String> {
        if (usedPromptIds.isEmpty()) return existing.takeLast(cap)
        var acc = existing
        for (id in usedPromptIds) {
            if (id.isBlank()) continue
            acc = acc.filterNot { it == id } + id
        }
        return acc.takeLast(cap)
    }

    fun nudgeTopicAffinity(
        scores: Map<String, Int>,
        topicKey: String?,
        verdict: MatchVerdict,
    ): Map<String, Int> {
        if (topicKey.isNullOrBlank()) return scores
        val delta = when (verdict) {
            MatchVerdict.HIT -> 2
            MatchVerdict.PARTIAL -> 1
            MatchVerdict.MISS -> -1
        }
        val next = LinkedHashMap(scores)
        next[topicKey] = ((next[topicKey] ?: 0) + delta).coerceIn(MIN_TOPIC_AFFINITY, MAX_TOPIC_AFFINITY)
        return next
    }

    fun escJson(sb: StringBuilder, v: String): StringBuilder {
        sb.append('"')
        for (c in v) when (c) {
            '"' -> sb.append("\\\"")
            '\\' -> sb.append("\\\\")
            '\n' -> sb.append("\\n")
            '\r' -> sb.append("\\r")
            '\t' -> sb.append("\\t")
            else -> if (c.code < 0x20) sb.append("\\u").append(c.code.toString(16).padStart(4, '0')) else sb.append(c)
        }
        return sb.append('"')
    }

    private fun str(sb: StringBuilder, k: String, v: String): StringBuilder =
        escJson(escJson(sb, k).append(':'), v)

    private fun nStr(sb: StringBuilder, k: String, v: String?): StringBuilder {
        escJson(sb, k).append(':')
        return if (v == null) sb.append("null") else escJson(sb, v)
    }

    private fun num(sb: StringBuilder, k: String, v: Int): StringBuilder =
        escJson(sb, k).append(':').append(v)
}
