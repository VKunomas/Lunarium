package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.LunarDistanceAndEvents
import app.lunarium.domain.astronomy.LunarReminderCategory
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.copy.CopyDayWindow
import app.lunarium.domain.copy.CopyHash
import app.lunarium.domain.copy.CopyLearningProfile
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySelector
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.CopyValence
import app.lunarium.domain.copy.CopyVoicePolicy
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.LensManifest
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.SalienceRuleEngine
import app.lunarium.domain.copy.TaggedCopyLine
import app.lunarium.domain.copy.ToneRegister
import kotlin.math.floor
import kotlin.math.roundToInt

enum class PushEventKind {
    FULL_MOON,
    NEW_MOON,
    LUNAR_ECLIPSE,
    LUNAR_RETURN,
    ;

    companion object {
        fun fromCategory(category: LunarReminderCategory): PushEventKind? = when (category) {
            LunarReminderCategory.FULL_MOON -> FULL_MOON
            LunarReminderCategory.NEW_MOON -> NEW_MOON
            LunarReminderCategory.LUNAR_ECLIPSE -> LUNAR_ECLIPSE
            LunarReminderCategory.LUNAR_RETURN -> LUNAR_RETURN
            LunarReminderCategory.DAILY_PERSONAL,
            LunarReminderCategory.DAILY_IMPULSE_SECOND,
            -> null
        }
    }
}

data class PushTitleLine(
    val id: String,
    val text: String,
    val form: CopySpeechForm,
    val axis: LifeAxis,
    val tone: ToneRegister,
    val eventKind: PushEventKind? = null,
    val dayWindow: CopyDayWindow = CopyDayWindow.ANY,
)

data class PushEventLine(
    val id: String,
    val kind: PushEventKind,
    val text: String,
    val form: CopySpeechForm,
    val axis: LifeAxis,
    val tone: ToneRegister,
)

data class PushAstronomyFacts(
    val phaseIndex: Int,
    val lunarDay: Int,
    val illumPercent: Int,
    val ageDays: Double,
    val distanceKm: Int,
    val angularDiameterArcmin: Double,
    val elongationDeg: Int = ((phaseIndex.coerceIn(0, 7) * 45) % 360).let { if (it > 180) 360 - it else it },
) {
    companion object {
        fun fromEpochMillis(epochMillis: Long): PushAstronomyFacts {
            val info = MoonCalculator.info(epochMillis)
            val dist = LunarDistanceAndEvents.distanceKm(epochMillis)
            val diam = LunarDistanceAndEvents.angularDiameterArcmin(dist)
            val lunarDay = floor(info.age).toInt().coerceIn(0, 29) + 1
            val rawElong = (info.phase * 360.0).roundToInt().mod(360)
            val elongDeg = if (rawElong > 180) 360 - rawElong else rawElong
            return PushAstronomyFacts(
                phaseIndex = info.nameIndex.coerceIn(0, 7),
                lunarDay = lunarDay,
                illumPercent = (info.illum * 100.0).roundToInt().coerceIn(0, 100),
                ageDays = info.age,
                distanceKm = dist.roundToInt(),
                angularDiameterArcmin = diam,
                elongationDeg = elongDeg,
            )
        }
    }
}

data class PushCopyPool(
    val personalTitles: List<PushTitleLine>,
    val personalBodies: List<TaggedCopyLine>,
    val scienceTitles: List<PushTitleLine>,
    val scienceBodies: List<TaggedCopyLine>,
    val eventTitles: List<PushTitleLine>,
    val eventBodies: List<PushEventLine>,
)

data class PushCopySelection(
    val title: String,
    val body: String,
    val bodyId: String,
    val titleId: String,
    val form: CopySpeechForm,
    val axis: LifeAxis,
    val tone: ToneRegister,
    val surface: CopySurface,
    val bridgeSelection: ArcanaBridgeSelection? = null,
)

/**
 * Pure-JVM push copy selector built on [CopySelector.selectWeighted].
 *
 * Enforces mode boundaries: Science stays strictly astronomical, Rhythm never mentions Arcana or
 * Tarot, and Mystic may attach a single calm line from [selectBridge] on morning pushes only.
 */
object PushCopyEngine {
    private const val TITLE_SEED_EXTRA = 1L
    private const val SALIENCE_MIN_PUSH_PRIORITY = 91

    fun poolFor(lang: AppLanguage): PushCopyPool =
        if (lang == AppLanguage.RU) PUSH_COPY_POOL_RU else PUSH_COPY_POOL_EN

    @Suppress("LongParameterList")
    fun selectDailyPush(
        surface: CopySurface,
        context: DailyPersonalContext,
        mode: PerceptionMode,
        lang: AppLanguage,
        astro: PushAstronomyFacts,
        recentIds: Set<String> = emptySet(),
        avoidForms: Set<CopySpeechForm> = emptySet(),
        excludeIds: Set<String> = emptySet(),
        excludeForms: Set<CopySpeechForm> = emptySet(),
        learning: CopyLearningProfile? = null,
        recentForms14d: Map<CopySpeechForm, Int> = emptyMap(),
        recentAxes14d: Map<LifeAxis, Int> = emptyMap(),
        total14d: Int = 0,
        bridgeRecentIds: Set<String> = emptySet(),
        bridgeAvoidForms: Set<CopySpeechForm> = emptySet(),
    ): PushCopySelection {
        require(surface == CopySurface.PUSH_AM || surface == CopySurface.PUSH_PM) {
            "Daily push surface must be PUSH_AM or PUSH_PM, got $surface"
        }
        val pool = poolFor(lang)
        val lens = LensManifest.forMode(mode)
        val isScience = lens.showScienceMetrics
        val bodies = if (isScience) pool.scienceBodies else pool.personalBodies
        val titles = if (isScience) pool.scienceTitles else pool.personalTitles
        val mood = context.toCopyMood()
        val pos = context.localEpochDay.toLong().coerceAtLeast(0L)
        val voiceSalt = CopyVoicePolicy.voiceSalt(context.voiceKey)
        val targetWindow = CopyVoicePolicy.dayWindowForSurface(surface)
        val bodySeed = CopySeed.surfaceSeed(context.personSeed, surface, context.localEpochDay, voiceSalt)
        val titleSeed = CopySeed.surfaceSeed(context.personSeed, surface, context.localEpochDay, CopyHash.combine(voiceSalt, TITLE_SEED_EXTRA))
        val preferredTone = if (isScience) null else CopyVoicePolicy.preferredToneForVoice(context.voiceKey)
        val allRecentIds = LinkedHashSet<String>(recentIds.size + excludeIds.size).apply {
            addAll(recentIds)
            addAll(excludeIds)
        }
        val allAvoidForms = LinkedHashSet<CopySpeechForm>(avoidForms.size + excludeForms.size).apply {
            addAll(avoidForms)
            addAll(excludeForms)
        }

        val titlePick = titles[
            CopySelector.selectWeighted(
                candidates = titles,
                idOf = { it.id },
                formOf = { it.form },
                allowed = { item ->
                    !isScience || PushTemplateGuard.matchesAstro(PushTemplateGuard.inferAstroPredicate(item.text), astro)
                },
                seed = titleSeed,
                position = pos,
                recentIds = allRecentIds,
                avoidForms = emptySet(),
                axisOf = { it.axis },
                toneOf = { it.tone },
                dayWindowOf = { PushTemplateGuard.inferDayWindow(it.text, it.dayWindow) },
                learning = if (isScience) null else learning,
                isCrisisContext = !isScience && mood.hasCrisis,
                preferredTone = preferredTone,
                softenVoice = !isScience && context.softenVoice,
                preferredPolarity = if (isScience) null else context.polarity,
                targetDayWindow = targetWindow,
            ),
        ]

        if (!isScience) {
            val sal = SalienceRuleEngine.evaluate(context, lang == AppLanguage.RU, allRecentIds, surface)
            val allowSal = sal != null && (sal.priority >= SALIENCE_MIN_PUSH_PRIORITY || (surface == CopySurface.PUSH_PM && sal.ruleId.startsWith("sun_eve_")))
            if (allowSal && sal != null) {
                return PushCopySelection(
                    title = titlePick.text,
                    body = sal.text,
                    bodyId = sal.ruleId,
                    titleId = titlePick.id,
                    form = CopySpeechForm.OBSERVATION,
                    axis = LifeAxis.BODY_RHYTHM,
                    tone = if (context.softenVoice) ToneRegister.WARM else (preferredTone ?: lens.defaultToneRegister),
                    surface = surface,
                    bridgeSelection = null,
                )
            }
        }

        val bodyPick = bodies[
            CopySelector.selectWeighted(
                candidates = bodies,
                idOf = { it.id },
                formOf = { it.form },
                allowed = { item ->
                    isAllowedInMood(item.valence, isScience, mood.hasCrisis) &&
                        (!isScience || PushTemplateGuard.matchesAstro(PushTemplateGuard.inferAstroPredicate(item.text), astro))
                },
                seed = bodySeed,
                position = pos,
                recentIds = allRecentIds,
                avoidForms = allAvoidForms,
                axisOf = { it.axis },
                toneOf = { it.tone },
                triggerOf = { it.trigger },
                polarityOf = { it.polarity },
                dayWindowOf = { PushTemplateGuard.inferDayWindow(it.text, it.dayWindow) },
                learning = if (isScience) null else learning,
                recentForms14d = recentForms14d,
                recentAxes14d = recentAxes14d,
                total14d = total14d,
                isCrisisContext = !isScience && mood.hasCrisis,
                preferredTone = preferredTone,
                softenVoice = !isScience && context.softenVoice,
                preferredPolarity = if (isScience) null else context.polarity,
                targetDayWindow = targetWindow,
            ),
        ]

        val formattedBody = if (isScience) PushTemplateGuard.formatAstro(bodyPick.text, astro, lang) else bodyPick.text
        val bridge = if (lens.allowArcanaBridge && surface == CopySurface.PUSH_AM && context.dailyArcanaIndex != null) {
            selectBridge(
                arcanaIndex = context.dailyArcanaIndex,
                perceptionMode = mode,
                context = context,
                lang = lang,
                recentIds = bridgeRecentIds,
                avoidForms = bridgeAvoidForms + bodyPick.form,
                learning = learning,
            )
        } else {
            null
        }
        val finalBody = if (bridge != null) "$formattedBody\n${bridge.text}" else formattedBody
        return PushCopySelection(
            title = titlePick.text,
            body = finalBody,
            bodyId = bodyPick.id,
            titleId = titlePick.id,
            form = bodyPick.form,
            axis = bodyPick.axis,
            tone = bodyPick.tone,
            surface = surface,
            bridgeSelection = bridge,
        )
    }

    @Suppress("LongParameterList")
    fun selectEventPush(
        kind: PushEventKind,
        personSeed: Long,
        localEpochDay: Int,
        mode: PerceptionMode,
        lang: AppLanguage,
        whenText: String,
        leadText: String,
        recentIds: Set<String> = emptySet(),
        avoidForms: Set<CopySpeechForm> = emptySet(),
        excludeIds: Set<String> = emptySet(),
        excludeForms: Set<CopySpeechForm> = emptySet(),
        learning: CopyLearningProfile? = null,
        recentForms14d: Map<CopySpeechForm, Int> = emptyMap(),
        recentAxes14d: Map<LifeAxis, Int> = emptyMap(),
        total14d: Int = 0,
    ): PushCopySelection {
        val pool = poolFor(lang)
        val kindBodies = pool.eventBodies.filter { it.kind == kind }
        val kindTitles = pool.eventTitles.filter { it.eventKind == kind }
        val pos = localEpochDay.toLong().coerceAtLeast(0L)
        val bodySeed = CopySeed.surfaceSeed(personSeed, CopySurface.PUSH_EVENT, localEpochDay, kind.ordinal.toLong())
        val titleSeed = CopySeed.surfaceSeed(personSeed, CopySurface.PUSH_EVENT, localEpochDay, kind.ordinal.toLong() + 100L)
        val allRecentIds = recentIds + excludeIds
        val allAvoidForms = avoidForms + excludeForms

        val bodyPick = kindBodies[
            CopySelector.selectWeighted(
                candidates = kindBodies,
                idOf = { it.id },
                formOf = { it.form },
                allowed = { true },
                seed = bodySeed,
                position = pos,
                recentIds = allRecentIds,
                avoidForms = allAvoidForms,
                axisOf = { it.axis },
                toneOf = { it.tone },
                learning = if (LensManifest.forMode(mode).showScienceMetrics) null else learning,
                recentForms14d = recentForms14d,
                recentAxes14d = recentAxes14d,
                total14d = total14d,
            ),
        ]
        val titlePick = kindTitles[
            CopySelector.selectWeighted(
                candidates = kindTitles,
                idOf = { it.id },
                formOf = { it.form },
                allowed = { true },
                seed = titleSeed,
                position = pos,
                recentIds = allRecentIds,
                avoidForms = emptySet(),
                axisOf = { it.axis },
                toneOf = { it.tone },
                learning = if (LensManifest.forMode(mode).showScienceMetrics) null else learning,
            ),
        ]

        val body = bodyPick.text
            .replace("{when}", whenText)
            .replace("{lead}", leadText)
        return PushCopySelection(
            title = titlePick.text,
            body = body,
            bodyId = bodyPick.id,
            titleId = titlePick.id,
            form = bodyPick.form,
            axis = bodyPick.axis,
            tone = bodyPick.tone,
            surface = CopySurface.PUSH_EVENT,
        )
    }

    private fun isAllowedInMood(valence: CopyValence, isScience: Boolean, hasCrisis: Boolean): Boolean = when {
        isScience -> true
        valence == CopyValence.CALM_ONLY && hasCrisis -> false
        valence == CopyValence.CRISIS_ONLY && !hasCrisis -> false
        else -> true
    }
}
