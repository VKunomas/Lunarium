package app.lunarium.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.*
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import app.lunarium.data.CopyCoreStore
import app.lunarium.data.CopyInstallSalt
import app.lunarium.data.UserProfilePrefs
import app.lunarium.domain.astronomy.*
import app.lunarium.domain.copy.*
import app.lunarium.ui.i18n.myMoonK10CopyFor
import java.util.Calendar
import java.util.TimeZone

private data class TodayWidgetCopyModel(
    val headline: String? = null,
    val body: String? = null,
    val expandedBody: String? = null,
    val arcanaBadge: String? = null,
    val scienceBody: String? = null,
    val scienceExpanded: String? = null,
)

class TodayPhaseWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(56.dp, 56.dp), DpSize(130.dp, 56.dp),
            DpSize(195.dp, 56.dp), DpSize(250.dp, 56.dp),
            DpSize(195.dp, 110.dp), DpSize(250.dp, 110.dp),
        ),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val nowMillis = System.currentTimeMillis()
        val tz = TimeZone.getDefault()
        val window = IntradayLunarWindow.forHour(Calendar.getInstance(tz).apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY))
        val model = WidgetForecastMath.buildTodayModel(nowMillis)
        val copy = WidgetStrings.load(context)
        val profile = UserProfilePrefs.load(context)
        val isScience = profile.perceptionMode == PerceptionMode.SCIENCE
        val isMystic = profile.perceptionMode == PerceptionMode.MYSTIC
        val snapshot = PersonalResonanceMath.computeSnapshot(profile.birthYmd, nowMillis)
        val birthEpochDay = CopyDay.civilEpochDay(profile.birthYmd)
        val epochDay = CopyDay.localEpochDay(nowMillis, tz)
        val personSeed = CopySeed.personSeed(birthEpochDay, CopyInstallSalt.get(context))
        val store = CopyCoreStore(context)
        val copyModel = resolveCopy(
            store, copy, profile, model, snapshot, window, isScience, isMystic,
            personSeed, birthEpochDay, epochDay, nowMillis,
        )
        val skyFacts = if (!isScience && snapshot == null) WidgetSkyFacts.forModel(copy, model, tz) else null
        val moonBitmap = WidgetMoonRenderer.renderHeroBitmap(context, model.moonInfo.phase, model.moonInfo.illum)
        // Gold phase-match bar is preserved in ALL modes (including Science) whenever snapshot != null.
        val gaugeBitmap = snapshot?.let { WidgetMoonRenderer.renderPersonalEnergyGauge(it.alignmentFraction, it.isPeakWindow, isMystic) }
        val underlineBitmap = snapshot?.let {
            val strength = (0.18f + it.alignmentFraction * 0.54f + it.resonanceStrength * 0.28f).coerceIn(0.18f, 1f)
            WidgetMoonRenderer.renderResonanceUnderlineBar(strength, isMystic)
        }
        provideContent {
            TodayPhaseContent(
                model, copy, window, moonBitmap, gaugeBitmap, underlineBitmap,
                isScience, isMystic, snapshot?.isPeakWindow == true, copyModel, skyFacts,
            )
        }
    }

    private fun resolveCopy(
        store: CopyCoreStore,
        copy: WidgetCopy,
        profile: app.lunarium.data.UserProfileState,
        model: TodayWidgetModel,
        snapshot: PersonalResonanceSnapshot?,
        window: IntradayLunarWindow,
        isScience: Boolean,
        isMystic: Boolean,
        personSeed: Long,
        birthEpochDay: Int?,
        epochDay: Int,
        nowMillis: Long,
    ): TodayWidgetCopyModel {
        if (isScience) {
            return TodayWidgetCopyModel(
                scienceBody = WidgetPersonalCopy.pickScience(copy.lang, personSeed, epochDay, expanded = false).body,
                scienceExpanded = WidgetPersonalCopy.pickScience(copy.lang, personSeed, epochDay, expanded = true).body,
            )
        }
        if (snapshot == null) return TodayWidgetCopyModel()

        val learning = store.loadLearningProfile()
        val bio = MyMoonBiorhythmMath.compute(snapshot.birthNoonMillis, nowMillis, curveDays = 3)
        val analysis = BiorhythmClassicAnalyzer.analyze(bio)
        val dailyArcanaIndex = if (isMystic) {
            PersonalTarotMath.computeDailySynthesis(snapshot.birthNoonMillis, nowMillis).arcanaIndex
        } else {
            null
        }
        val dailyArcana = dailyArcanaIndex?.let { myMoonK10CopyFor(copy.lang).majorArcana.getOrNull(it)?.name }
        val daysToReturn = snapshot.daysUntilNextReturn.coerceIn(0, 29)
        val ctx = DailyPersonalContextBuilder.build(
            personSeed = personSeed, birthEpochDay = birthEpochDay, localEpochDay = epochDay,
            phaseIndex = model.moonInfo.nameIndex, lunarDay = WidgetSkyFacts.lunarDay(model.ageDays),
            illumination = model.moonInfo.illum, daysToReturn = daysToReturn, biorhythmSnapshot = bio,
            windowKey = window.name, perceptionModeKey = profile.perceptionMode.name,
            voiceKey = profile.guidanceVoice.name, calibrationStateKey = null,
            dailyArcanaIndex = dailyArcanaIndex, learning = learning,
        )
        fun CycleTrigger.toBio(fallback: PersonalBioChannel) = when (this) {
            CycleTrigger.PHYSICAL -> PersonalBioChannel.BODY
            CycleTrigger.EMOTIONAL -> PersonalBioChannel.EMOTION
            CycleTrigger.INTELLECTUAL -> PersonalBioChannel.MIND
            else -> fallback
        }
        val fallbackChannel = PersonalBioChannel.dominantOf(bio.physical, bio.emotional, bio.intellectual)
        val channel = ctx.dominantTrigger.toBio(fallbackChannel)
        val criticalChannel = if (ctx.criticalChannels.isEmpty()) {
            null
        } else {
            when (analysis.todayCriticalChannels.firstOrNull()) {
                BiorhythmChannel.PHYSICAL -> PersonalBioChannel.BODY
                BiorhythmChannel.EMOTIONAL -> PersonalBioChannel.EMOTION
                BiorhythmChannel.INTELLECTUAL -> PersonalBioChannel.MIND
                null -> channel
            }
        }
        val tomorrowPhase = MoonCalculator.info(nowMillis + MoonEphemerisTables.MS_PER_DAY.toLong()).phase
        val tomorrowAlign = PersonalResonanceMath.alignmentFraction(
            PersonalResonanceMath.phaseDeltaDeg(snapshot.birthPhase, tomorrowPhase),
        )
        val shownHl = store.todayShownMeta(epochDay, CopySurface.WIDGET_HEADLINE)?.variantId
        val shownBd = store.todayShownMeta(epochDay, CopySurface.WIDGET_BODY)?.variantId
        val otherForms = CopySurface.entries
            .filter { it != CopySurface.WIDGET_HEADLINE && it != CopySurface.WIDGET_BODY }
            .mapNotNull { store.todayShownMeta(epochDay, it)?.form }
            .toSet()
        val copyState = WidgetCopyState(
            recentHeadlineIds = store.recentIds(CopySurface.WIDGET_HEADLINE, epochDay) - setOfNotNull(shownHl),
            recentBodyIds = store.recentIds(CopySurface.WIDGET_BODY, epochDay) - setOfNotNull(shownBd),
            avoidHeadlineForms = store.avoidForms(CopySurface.WIDGET_HEADLINE, epochDay),
            avoidBodyForms = store.avoidForms(CopySurface.WIDGET_BODY, epochDay),
            todayUsedIds = store.todayUsedIds(epochDay) - setOfNotNull(shownHl, shownBd),
            todayUsedForms = otherForms,
            recent14dCounts = store.recent14dCounts(epochDay),
            learning = learning,
        )
        val signal = WidgetPersonalSignal(
            isPeak = snapshot.isPeakWindow, isRising = tomorrowAlign >= snapshot.alignmentFraction,
            alignmentPct = snapshot.alignmentPercent, channel = channel,
            birthDateKey = WidgetStrings.birthDateKey(profile.birthYmd),
            localEpochDay = epochDay.toLong(), isMystic = isMystic, daysToLunarReturn = daysToReturn,
            criticalChannel = criticalChannel, dailyArcana = dailyArcana,
            birthPhase = snapshot.birthPhase, todayPhase = model.moonInfo.phase,
            todayPhaseIndex = model.moonInfo.nameIndex, bioPhysical = bio.physical,
            bioEmotional = bio.emotional, bioIntellectual = bio.intellectual,
            personSeed = personSeed, dailyArcanaIsCrisis = ctx.dailyArcanaIsCrisis,
        )
        val compactCard = WidgetPersonalCopy.pickCard(copy.lang, signal, copyState, expanded = false)
        val expandedCard = WidgetPersonalCopy.pickCard(copy.lang, signal, copyState, expanded = true)
        store.recordExposure(CopySurface.WIDGET_HEADLINE, compactCard.headlineId, compactCard.headlineForm, compactCard.headlineAxis, compactCard.headlineTone, epochDay)
        store.recordExposure(CopySurface.WIDGET_BODY, compactCard.bodyId, compactCard.bodyForm, compactCard.bodyAxis, compactCard.bodyTone, epochDay)
        return TodayWidgetCopyModel(
            headline = compactCard.headline, body = compactCard.body,
            expandedBody = expandedCard.body, arcanaBadge = compactCard.arcanaBadge,
        )
    }
}

class TodayPhaseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayPhaseWidget()
}

@Composable
private fun TodayPhaseContent(
    model: TodayWidgetModel, copy: WidgetCopy, window: IntradayLunarWindow,
    moonBitmap: Bitmap, gaugeBitmap: Bitmap?, underlineBitmap: Bitmap?,
    isScience: Boolean, isMystic: Boolean, isPeak: Boolean,
    copyModel: TodayWidgetCopyModel, skyFacts: WidgetSkyFacts?,
) {
    val prefs = currentState<Preferences>()
    val bgRes = WidgetOpacityState.backgroundDrawableFor(prefs[WidgetOpacityState.OPACITY_LEVEL_KEY] ?: WidgetOpacityState.DEFAULT_LEVEL)
    val size = LocalSize.current
    val fullPhase = copy.phaseName(model.moonInfo.nameIndex)

    Box(
        modifier = GlanceModifier.fillMaxSize().background(ImageProvider(bgRes)).clickable(WidgetStrings.openTabAction("MOON")),
        contentAlignment = Alignment.Center,
    ) {
        if (size.width < 130.dp) {
            SmallCellContent(moonBitmap, underlineBitmap, fullPhase, model.illumPercent, isScience)
        } else {
            RowCardContent(
                model, copy, window, moonBitmap, gaugeBitmap, isScience, isMystic, isPeak, copyModel, skyFacts,
                fullPhase, isExpanded = size.height >= 96.dp, isNarrow = size.width < 190.dp, isMid = size.width >= 175.dp,
            )
        }
        Box(modifier = GlanceModifier.fillMaxSize().padding(top = 3.dp, end = 3.dp), contentAlignment = Alignment.TopEnd) {
            OpacityToggleButton(WidgetOpacityState.KIND_TODAY)
        }
    }
}

@Composable
private fun SmallCellContent(moonBitmap: Bitmap, underlineBitmap: Bitmap?, fullPhase: String, illumPercent: Int, isScience: Boolean) {
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            !isScience && underlineBitmap != null -> {
                Image(ImageProvider(moonBitmap), contentDescription = fullPhase, modifier = GlanceModifier.size(52.dp))
                Spacer(GlanceModifier.height(3.dp))
                GoldenBarImage(underlineBitmap, 4.5f, hPadDp = 8)
            }
            isScience -> {
                Image(ImageProvider(moonBitmap), contentDescription = fullPhase, modifier = GlanceModifier.size(if (underlineBitmap != null) 42.dp else 46.dp))
                if (underlineBitmap != null) { Spacer(GlanceModifier.height(1.dp)); GoldenBarImage(underlineBitmap, 3.5f, hPadDp = 8) }
                Text("$illumPercent%", style = TextStyle(color = WidgetTheme.PrimaryText, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = 1)
            }
            else -> Image(ImageProvider(moonBitmap), contentDescription = fullPhase, modifier = GlanceModifier.size(54.dp))
        }
    }
}

@Composable
private fun RowCardContent(
    model: TodayWidgetModel, copy: WidgetCopy, window: IntradayLunarWindow,
    moonBitmap: Bitmap, gaugeBitmap: Bitmap?, isScience: Boolean, isMystic: Boolean, isPeak: Boolean,
    copyModel: TodayWidgetCopyModel, skyFacts: WidgetSkyFacts?, fullPhase: String,
    isExpanded: Boolean, isNarrow: Boolean, isMid: Boolean,
) {
    val moonSize = when { isExpanded -> 62.dp; isNarrow -> 48.dp; else -> 54.dp }
    val titleSize = when { isExpanded -> 14.sp; isNarrow -> 12.sp; else -> 13.sp }
    val bodySize = when { isExpanded -> 11.5f; isNarrow -> 10f; else -> 11f }
    val hPad = if (isExpanded) 12.dp else 10.dp
    val vPad = if (isExpanded) 10.dp else 4.dp
    val headlineText = when {
        skyFacts != null -> if (!isExpanded && isNarrow) skyFacts.headline else skyFacts.headlineFull
        copyModel.headline != null -> copyModel.headline
        !isExpanded && isNarrow -> copy.compactPhaseName(model.moonInfo.nameIndex)
        else -> fullPhase
    }
    Row(modifier = GlanceModifier.fillMaxSize().padding(horizontal = hPad, vertical = vPad), verticalAlignment = Alignment.CenterVertically) {
        Image(ImageProvider(moonBitmap), contentDescription = fullPhase, modifier = GlanceModifier.size(moonSize))
        Spacer(GlanceModifier.width(if (isExpanded) 12.dp else if (isNarrow) 8.dp else 10.dp))
        Column(modifier = GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
            if (isMystic && copyModel.arcanaBadge != null) {
                Text(
                    text = copyModel.arcanaBadge,
                    style = TextStyle(color = WidgetTheme.Gold, fontSize = (if (isExpanded) 10f else if (isNarrow) 9f else 9.5f).sp, fontWeight = FontWeight.Medium),
                    modifier = GlanceModifier.padding(end = 18.dp),
                    maxLines = 1,
                )
            }
            Text(
                text = headlineText,
                style = TextStyle(color = WidgetTheme.PrimaryText, fontSize = titleSize, fontWeight = FontWeight.Medium),
                modifier = GlanceModifier.padding(end = if (isExpanded) 18.dp else 16.dp),
                maxLines = 1,
            )
            when {
                skyFacts != null -> SkyFactsBlock(skyFacts, if (!isExpanded && isNarrow) skyFacts.syzygyCompact else skyFacts.syzygyFull, bodySize)
                !isScience -> {
                    val stateLine = if (isExpanded) (copyModel.expandedBody ?: copyModel.body) else copyModel.body
                    val gaugeH = when { isExpanded -> 6f; isNarrow -> 5f; else -> 5.5f }
                    if (gaugeBitmap != null) { Spacer(GlanceModifier.height(2.dp)); GoldenBarImage(gaugeBitmap, gaugeH) }
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = stateLine ?: copy.personalStateLine(model.moonInfo.nameIndex, isPeak, isMystic),
                        style = TextStyle(color = WidgetTheme.CompanionText, fontSize = bodySize.sp),
                        maxLines = if (isExpanded) 3 else 2,
                    )
                }
                else -> ScienceBlock(model, copy, window, gaugeBitmap, copyModel, isExpanded, isNarrow, isMid)
            }
        }
    }
}

@Composable
private fun ScienceBlock(
    model: TodayWidgetModel, copy: WidgetCopy, window: IntradayLunarWindow,
    gaugeBitmap: Bitmap?, copyModel: TodayWidgetCopyModel,
    isExpanded: Boolean, isNarrow: Boolean, isMid: Boolean,
) {
    if (gaugeBitmap != null) { Spacer(GlanceModifier.height(if (isExpanded) 3.dp else 2.dp)); GoldenBarImage(gaugeBitmap, if (isExpanded) 5.5f else 5f) }
    Spacer(GlanceModifier.height(if (isExpanded) 3.dp else 2.dp))
    val meta = when {
        isExpanded -> "${model.illumPercent}% · ${copy.ageShort} ${copy.formatAge(model.ageDays)}"
        isNarrow && isMid -> "${copy.ageShort} ${copy.formatAge(model.ageDays)} · ${copy.diurnalLine(window)}"
        isNarrow -> "${copy.ageShort} ${copy.formatAge(model.ageDays)}"
        !copyModel.scienceBody.isNullOrBlank() -> "${model.illumPercent}% · ${copyModel.scienceBody}"
        else -> "${model.illumPercent}% · ${copy.diurnalLine(window)}"
    }
    Text(text = meta, style = TextStyle(color = WidgetTheme.SecondaryText, fontSize = if (isExpanded || isNarrow) 11.sp else 10.5.sp), maxLines = 1)
    if (isExpanded && !copyModel.scienceExpanded.isNullOrBlank()) {
        Spacer(GlanceModifier.height(2.dp))
        Text(text = copyModel.scienceExpanded, style = TextStyle(color = WidgetTheme.CompanionText, fontSize = 10.5.sp), maxLines = 3)
    }
    if (isExpanded || !isNarrow) {
        Spacer(GlanceModifier.height(if (isExpanded) 2.dp else 1.dp))
        Text(
            text = "${copy.quarterSymbol(model.nextQuarter.quarter)} ${copy.quarterName(model.nextQuarter.quarter)} · ${copy.formatShort(model.nextQuarter.epochMillis)}",
            style = TextStyle(color = WidgetTheme.Gold, fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
    }
}

@Composable
private fun GoldenBarImage(bitmap: Bitmap, heightDp: Float, hPadDp: Int = 0) {
    val mod = if (hPadDp > 0) GlanceModifier.fillMaxWidth().padding(horizontal = hPadDp.dp).height(heightDp.dp)
    else GlanceModifier.fillMaxWidth().height(heightDp.dp)
    Image(provider = ImageProvider(bitmap), contentDescription = null, modifier = mod, contentScale = ContentScale.FillBounds)
}

@Composable
private fun SkyFactsBlock(facts: WidgetSkyFacts, syzygy: String, fontSizeSp: Float) {
    Spacer(GlanceModifier.height(2.dp))
    Text(text = facts.dayLine, style = TextStyle(color = WidgetTheme.SecondaryText, fontSize = fontSizeSp.sp), maxLines = 1)
    Text(text = syzygy, style = TextStyle(color = WidgetTheme.Gold, fontSize = fontSizeSp.sp, fontWeight = FontWeight.Medium), maxLines = 2)
}
