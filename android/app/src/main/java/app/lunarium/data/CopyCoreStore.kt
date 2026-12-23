package app.lunarium.data

import android.content.Context
import android.content.SharedPreferences
import app.lunarium.domain.copy.CopyExposureLog
import app.lunarium.domain.copy.CopyLearningCodec
import app.lunarium.domain.copy.CopyLearningProfile
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.CycleTrigger
import app.lunarium.domain.copy.FeedbackAccuracy
import app.lunarium.domain.copy.FeedbackDetail
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.NoteSemanticSummary
import app.lunarium.domain.copy.RuNoteSemanticAnalyzer
import app.lunarium.domain.copy.TarotResonanceEvent
import app.lunarium.domain.copy.ToneRegister
import app.lunarium.domain.copy.VerdictFeedback

/** Tags of the copy line actually shown on [surface] during [day]. */
data class ShownCopyMeta(
    val day: Int,
    val surface: CopySurface,
    val variantId: String,
    val form: CopySpeechForm,
    val axis: LifeAxis?,
    val tone: ToneRegister?,
)

/** 14-day rolling tag counts feeding the `<= 35%` anti-bubble cap. */
data class TagWindowCounts(
    val forms: Map<CopySpeechForm, Int>,
    val axes: Map<LifeAxis, Int>,
    val total: Int,
) {
    companion object {
        val EMPTY = TagWindowCounts(emptyMap(), emptyMap(), 0)
    }
}

data class LastFormEntry(val surface: CopySurface, val day: Int, val form: CopySpeechForm)

data class TagEntry(val day: Int, val surface: CopySurface, val form: CopySpeechForm, val axis: LifeAxis?)

/** Pure-JVM codecs and queries behind [CopyCoreStore] (no Android dependency). */
object CopySurfaceStateCodec {
    const val TAG_WINDOW_DAYS = 14
    const val MAX_BYTES = 4096
    const val NEVER = Int.MIN_VALUE

    private const val ENTRY_SEP = ","
    private const val FIELD_SEP = ":"
    private const val NONE = "-"
    private val SURFACES = CopySurface.entries.associateBy { it.key }
    private val SHARED_TAIL = listOf(
        CopySurface.HERO_HOOK, CopySurface.WIDGET, CopySurface.WIDGET_HEADLINE, CopySurface.PUSH_PM,
        CopySurface.PUSH_AM, CopySurface.WHISPER, CopySurface.WIDGET_BODY,
    )
    val EVENING_PRIORITY: List<CopySurface> = listOf(CopySurface.ECHO) + SHARED_TAIL + CopySurface.VERDICT
    val VERDICT_PRIORITY: List<CopySurface> = listOf(CopySurface.VERDICT) + SHARED_TAIL + CopySurface.ECHO

    /** Variant ids must not collide with codec separators. */
    fun safeToken(value: String): String =
        value.map { if (it == ':' || it == ',' || it == '=' || it.isWhitespace()) '_' else it }
            .joinToString("").ifEmpty { "_" }

    private fun <T> decodeEntries(raw: String?, parse: (List<String>) -> T?): List<T> {
        if (raw.isNullOrBlank()) return emptyList()
        val out = ArrayList<T>()
        for (token in raw.split(ENTRY_SEP)) {
            if (token.isBlank()) continue
            parse(token.split(FIELD_SEP))?.let(out::add)
        }
        return out
    }

    private inline fun <reified E : Enum<E>> enumOf(name: String): E? = enumValues<E>().firstOrNull { it.name == name }

    private fun <T> capBytes(entries: List<T>, encode: (List<T>) -> String): List<T> {
        var list = entries
        while (list.isNotEmpty() && encode(list).toByteArray(Charsets.UTF_8).size > MAX_BYTES) list = list.drop(1)
        return list
    }

    /** `last_forms_v1`: `surfaceKey:day:FORM`. */
    fun encodeLastForms(entries: List<LastFormEntry>): String =
        entries.joinToString(ENTRY_SEP) { "${it.surface.key}$FIELD_SEP${it.day}$FIELD_SEP${it.form.name}" }

    fun decodeLastForms(raw: String?): List<LastFormEntry> = decodeEntries(raw) { p ->
        if (p.size != 3) return@decodeEntries null
        val surface = SURFACES[p[0]] ?: return@decodeEntries null
        val day = p[1].toIntOrNull() ?: return@decodeEntries null
        val form = enumOf<CopySpeechForm>(p[2]) ?: return@decodeEntries null
        LastFormEntry(surface, day, form)
    }

    /** Keeps today's form plus the most recent earlier day per surface so same-day re-renders stay stable. */
    fun recordLastForm(entries: List<LastFormEntry>, surface: CopySurface, form: CopySpeechForm, today: Int): List<LastFormEntry> {
        val fresh = entries.filter { it.day >= today.toLong() - CopyExposureLog.DEFAULT_WINDOW_DAYS }
        val others = fresh.filter { it.surface != surface }
        val previous = fresh.filter { it.surface == surface && it.day < today }.maxByOrNull { it.day }
        return others + listOfNotNull(previous) + LastFormEntry(surface, today, form)
    }

    /** The form used by [surface] on the most recent day before [today]. */
    fun avoidForms(entries: List<LastFormEntry>, surface: CopySurface, today: Int): Set<CopySpeechForm> =
        entries.filter { it.surface == surface && it.day < today }.maxByOrNull { it.day }
            ?.let { setOf(it.form) } ?: emptySet()

    /** `tag_hist_14d_v1`: `day:surfaceKey:FORM:AXIS`. */
    fun encodeTags(entries: List<TagEntry>): String =
        entries.joinToString(ENTRY_SEP) {
            listOf(it.day, it.surface.key, it.form.name, it.axis?.name ?: NONE).joinToString(FIELD_SEP)
        }

    fun decodeTags(raw: String?): List<TagEntry> = decodeEntries(raw) { p ->
        if (p.size != 4) return@decodeEntries null
        val day = p[0].toIntOrNull() ?: return@decodeEntries null
        val surface = SURFACES[p[1]] ?: return@decodeEntries null
        val form = enumOf<CopySpeechForm>(p[2]) ?: return@decodeEntries null
        val axis = if (p[3] == NONE) null else (enumOf<LifeAxis>(p[3]) ?: return@decodeEntries null)
        TagEntry(day, surface, form, axis)
    }

    fun pruneTags(entries: List<TagEntry>, today: Int): List<TagEntry> =
        entries.filter { it.day <= today && it.day.toLong() > today.toLong() - TAG_WINDOW_DAYS }

    /** One entry per (day, surface): re-rendering a surface never inflates the window. */
    fun recordTag(entries: List<TagEntry>, today: Int, surface: CopySurface, form: CopySpeechForm, axis: LifeAxis?): List<TagEntry> {
        val kept = pruneTags(entries, today).filterNot { it.day == today && it.surface == surface }
        return capBytes((kept + TagEntry(today, surface, form, axis)).sortedBy { it.day }, ::encodeTags)
    }

    fun tagCounts(entries: List<TagEntry>, today: Int): TagWindowCounts {
        val window = pruneTags(entries, today)
        return TagWindowCounts(
            forms = window.groupingBy { it.form }.eachCount(),
            axes = window.mapNotNull { it.axis }.groupingBy { it }.eachCount(),
            total = window.size,
        )
    }

    /** `today_shown_v1`: `day:surfaceKey:variantId:FORM:AXIS:TONE`. */
    fun encodeShown(entries: List<ShownCopyMeta>): String =
        entries.joinToString(ENTRY_SEP) {
            listOf(it.day, it.surface.key, it.variantId, it.form.name, it.axis?.name ?: NONE, it.tone?.name ?: NONE)
                .joinToString(FIELD_SEP)
        }

    fun decodeShown(raw: String?): List<ShownCopyMeta> = decodeEntries(raw) { p ->
        if (p.size != 6) return@decodeEntries null
        val day = p[0].toIntOrNull() ?: return@decodeEntries null
        val surface = SURFACES[p[1]] ?: return@decodeEntries null
        val form = enumOf<CopySpeechForm>(p[3]) ?: return@decodeEntries null
        val axis = if (p[4] == NONE) null else (enumOf<LifeAxis>(p[4]) ?: return@decodeEntries null)
        val tone = if (p[5] == NONE) null else (enumOf<ToneRegister>(p[5]) ?: return@decodeEntries null)
        ShownCopyMeta(day, surface, p[2], form, axis, tone)
    }

    /** Drops other days; a surface shows one line per day (latest wins). */
    fun recordShown(entries: List<ShownCopyMeta>, meta: ShownCopyMeta): List<ShownCopyMeta> =
        entries.filter { it.day == meta.day && it.surface != meta.surface } + meta

    private fun shownToday(entries: List<ShownCopyMeta>, today: Int, exclude: CopySurface?) =
        entries.filter { it.day == today && (exclude == null || it.surface != exclude) }
    fun usedIds(entries: List<ShownCopyMeta>, today: Int, exclude: CopySurface?): Set<String> =
        shownToday(entries, today, exclude).mapTo(LinkedHashSet()) { it.variantId }

    fun usedForms(entries: List<ShownCopyMeta>, today: Int, exclude: CopySurface?): Set<CopySpeechForm> =
        shownToday(entries, today, exclude).mapTo(LinkedHashSet()) { it.form }

    fun metaFor(entries: List<ShownCopyMeta>, today: Int, surface: CopySurface): ShownCopyMeta? =
        entries.firstOrNull { it.day == today && it.surface == surface }

    /** First surface in [priority] that actually showed a line today (Tarot surfaces never listed). */
    fun primaryShown(entries: List<ShownCopyMeta>, today: Int, priority: List<CopySurface>): ShownCopyMeta? =
        priority.firstNotNullOfOrNull { metaFor(entries, today, it) }

    fun hasUsedAlternate(storedDay: Int, today: Int): Boolean = storedDay == today
}

/**
 * Shared non-Tarot 30-day ledger and learning store (`lunarium_copy_core_v1`, same prefs file as
 * [CopyInstallSalt]). Tarot exposure stays in its own store; journal and calibration are never touched.
 */
class CopyCoreStore(context: Context) {
    private val appContext: Context = context.applicationContext ?: context
    private val prefs: SharedPreferences = appContext.getSharedPreferences(CopyInstallSalt.PREFS_NAME, Context.MODE_PRIVATE)

    fun recentIds(surface: CopySurface, today: Int): Set<String> =
        synchronized(LOCK) { CopyExposureLog.recentIds(exposures(), surface.key, today) }

    fun avoidForms(surface: CopySurface, today: Int): Set<CopySpeechForm> =
        synchronized(LOCK) { CopySurfaceStateCodec.avoidForms(lastForms(), surface, today) }
    fun todayUsedIds(today: Int, excludeSurface: CopySurface? = null): Set<String> =
        synchronized(LOCK) { CopySurfaceStateCodec.usedIds(shown(), today, excludeSurface) }
    fun todayUsedForms(today: Int, excludeSurface: CopySurface? = null): Set<CopySpeechForm> =
        synchronized(LOCK) { CopySurfaceStateCodec.usedForms(shown(), today, excludeSurface) }
    fun todayShownMeta(today: Int, surface: CopySurface): ShownCopyMeta? =
        synchronized(LOCK) { CopySurfaceStateCodec.metaFor(shown(), today, surface) }
    fun recent14dCounts(today: Int): TagWindowCounts =
        synchronized(LOCK) { CopySurfaceStateCodec.tagCounts(CopySurfaceStateCodec.decodeTags(prefs.getString(KEY_TAGS, null)), today) }

    fun recordExposure(surface: CopySurface, variantId: String, form: CopySpeechForm, axis: LifeAxis?, tone: ToneRegister?, today: Int) = synchronized(LOCK) {
        val id = CopySurfaceStateCodec.safeToken(variantId)
        val shown = shown()
        if (CopySurfaceStateCodec.metaFor(shown, today, surface)?.variantId == id) return@synchronized
        val tags = CopySurfaceStateCodec.decodeTags(prefs.getString(KEY_TAGS, null))
        prefs.edit()
            .putString(KEY_EXPOSURE, CopyExposureLog.encode(CopyExposureLog.record(exposures(), surface.key, listOf(id), today)))
            .putString(KEY_LAST_FORMS, CopySurfaceStateCodec.encodeLastForms(CopySurfaceStateCodec.recordLastForm(lastForms(), surface, form, today)))
            .putString(KEY_TAGS, CopySurfaceStateCodec.encodeTags(CopySurfaceStateCodec.recordTag(tags, today, surface, form, axis)))
            .putString(KEY_SHOWN, CopySurfaceStateCodec.encodeShown(CopySurfaceStateCodec.recordShown(shown, ShownCopyMeta(today, surface, id, form, axis, tone))))
            .apply()
    }

    fun loadLearningProfile(): CopyLearningProfile =
        synchronized(LOCK) { CopyLearningCodec.decode(prefs.getString(KEY_LEARNING, null)) }

    /** Clears ONLY the learning profile; journal, calibration and Tarot Mirror stay untouched. */
    fun resetLearningProfile() {
        synchronized(LOCK) { prefs.edit().remove(KEY_LEARNING).apply() }
    }

    fun recordEveningEcho(today: Int, accuracy: FeedbackAccuracy, detail: FeedbackDetail?, activeTriggers: Set<CycleTrigger>) =
        updateProfile { profile ->
            val meta = CopySurfaceStateCodec.primaryShown(shown(), today, CopySurfaceStateCodec.EVENING_PRIORITY)
            profile.recordEveningEcho(today, accuracy, detail, meta?.axis, meta?.form, meta?.tone, activeTriggers)
        }

    fun recordVerdictFeedback(today: Int, feedback: VerdictFeedback, activeTriggers: Set<CycleTrigger>) =
        updateProfile { profile ->
            val meta = CopySurfaceStateCodec.primaryShown(shown(), today, CopySurfaceStateCodec.VERDICT_PRIORITY)
            profile.recordVerdictFeedback(today, feedback, meta?.axis, meta?.form, meta?.tone, activeTriggers)
        }

    @Suppress("LongParameterList")
    fun recordCalibrationCorrelation(
        today: Int,
        bodyScore: Int,
        emotionScore: Int,
        mindScore: Int,
        physicalPct: Int,
        emotionalPct: Int,
        intellectualPct: Int,
        phaseMatchPct: Int?,
    ) = updateProfile {
        it.recordCalibrationCorrelation(today, bodyScore, emotionScore, mindScore, physicalPct, emotionalPct, intellectualPct, phaseMatchPct)
    }

    fun recordWeakPositive(today: Int, surface: CopySurface) = updateProfile { profile ->
        val meta = CopySurfaceStateCodec.metaFor(shown(), today, surface)
        if (meta == null) profile else profile.recordWeakPositive(today, meta.axis, meta.form, meta.tone)
    }

    fun recordTarotResonance(
        today: Int,
        event: TarotResonanceEvent,
        axis: LifeAxis? = null,
        form: CopySpeechForm? = null,
        tone: ToneRegister? = null,
    ) = updateProfile { it.recordTarotResonance(today, event, axis, form, tone) }

    fun loadNoteSemanticSummary(maxNotes: Int = 30): NoteSemanticSummary = loadNoteSemanticSummary(appContext, maxNotes)
    fun hasUsedAlternateVerdictToday(today: Int): Boolean =
        synchronized(LOCK) { CopySurfaceStateCodec.hasUsedAlternate(prefs.getInt(KEY_ALT_DAY, CopySurfaceStateCodec.NEVER), today) }
    fun markAlternateVerdictToday(today: Int) { synchronized(LOCK) { prefs.edit().putInt(KEY_ALT_DAY, today).apply() } }
    private fun updateProfile(block: (CopyLearningProfile) -> CopyLearningProfile) {
        synchronized(LOCK) { prefs.edit().putString(KEY_LEARNING, CopyLearningCodec.encode(block(CopyLearningCodec.decode(prefs.getString(KEY_LEARNING, null))))).apply() }
    }
    private fun exposures() = CopyExposureLog.decode(prefs.getString(KEY_EXPOSURE, null))
    private fun lastForms() = CopySurfaceStateCodec.decodeLastForms(prefs.getString(KEY_LAST_FORMS, null))
    private fun shown() = CopySurfaceStateCodec.decodeShown(prefs.getString(KEY_SHOWN, null))
    companion object {
        private val LOCK = Any()
        private const val KEY_EXPOSURE = "exposure_log_v1"
        private const val KEY_LAST_FORMS = "last_forms_v1"
        private const val KEY_TAGS = "tag_hist_14d_v1"
        private const val KEY_SHOWN = "today_shown_v1"
        private const val KEY_LEARNING = "learning_profile_v1"
        private const val KEY_ALT_DAY = "verdict_alt_day_v1"
        /** Analyzes recent journal & Tarot Mirror notes (newest weighted highest). */
        fun loadNoteSemanticSummary(context: Context, maxNotes: Int = 30): NoteSemanticSummary = runCatching {
            val ctx = context.applicationContext ?: context
            val j = LunarJournalStore.load(ctx).take(maxNotes).map { it.note }
            val t = LunarTarotMirrorStore(ctx).loadAll().take(maxNotes).flatMap { listOf(it.note, it.outcomeNote) }
            val notes = (j + t).filter { it.isNotBlank() }.asReversed()
            RuNoteSemanticAnalyzer.analyzeNotes(notes)
        }.getOrDefault(NoteSemanticSummary.EMPTY)
    }
}
