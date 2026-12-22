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
import app.lunarium.data.UserProfilePrefs
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.MoonEphemerisTables
import app.lunarium.domain.astronomy.MyMoonBiorhythmMath
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.PersonalResonanceMath
import app.lunarium.domain.astronomy.PersonalTarotMath
import app.lunarium.domain.astronomy.TodayWidgetModel
import app.lunarium.domain.astronomy.WidgetForecastMath
import app.lunarium.ui.i18n.myMoonK10CopyFor
import java.util.Calendar
import kotlin.math.abs

class TodayPhaseWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(
        setOf(DpSize(56.dp, 56.dp), DpSize(130.dp, 56.dp), DpSize(195.dp, 56.dp), DpSize(250.dp, 56.dp)),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val nowMillis = System.currentTimeMillis()
        val localHour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
        val window = IntradayLunarWindow.forHour(localHour)
        val model = WidgetForecastMath.buildTodayModel(nowMillis)
        val copy = WidgetStrings.load(context)
        val profile = UserProfilePrefs.load(context)
        val isScience = profile.perceptionMode == PerceptionMode.SCIENCE
        val isMystic = profile.perceptionMode == PerceptionMode.MYSTIC
        val snapshot = PersonalResonanceMath.computeSnapshot(profile.birthYmd, nowMillis)
        val personalHeadline: String?
        val personalLine: String?
        if (!isScience && snapshot != null) {
            val bio = MyMoonBiorhythmMath.compute(snapshot.birthNoonMillis, nowMillis, curveDays = 0)
            val channel = PersonalBioChannel.dominantOf(bio.physical, bio.emotional, bio.intellectual)
            val criticalChannel = listOf(
                PersonalBioChannel.BODY to abs(bio.physical),
                PersonalBioChannel.EMOTION to abs(bio.emotional),
                PersonalBioChannel.MIND to abs(bio.intellectual),
            ).filter { it.second <= 0.14f }.minByOrNull { it.second }?.first
            val daysToReturn = snapshot.daysUntilNextReturn.coerceIn(0, 29)
            val dailyArcana = if (isMystic) {
                val synthesis = PersonalTarotMath.computeDailySynthesis(snapshot.birthNoonMillis, nowMillis)
                myMoonK10CopyFor(copy.lang).majorArcana.getOrNull(synthesis.arcanaIndex)?.name
            } else {
                null
            }
            val tomorrowPhase = MoonCalculator.info(nowMillis + MoonEphemerisTables.MS_PER_DAY.toLong()).phase
            val tomorrowAlign = PersonalResonanceMath.alignmentFraction(
                PersonalResonanceMath.phaseDeltaDeg(snapshot.birthPhase, tomorrowPhase),
            )
            val isRising = tomorrowAlign >= snapshot.alignmentFraction
            val birthKey = WidgetStrings.birthDateKey(profile.birthYmd)
            val epochDay = WidgetStrings.localEpochDay(nowMillis)
            val signal = WidgetPersonalSignal(
                isPeak = snapshot.isPeakWindow, isRising = isRising, alignmentPct = snapshot.alignmentPercent,
                channel = channel, birthDateKey = birthKey, localEpochDay = epochDay, isMystic = isMystic,
                daysToLunarReturn = daysToReturn, criticalChannel = criticalChannel, dailyArcana = dailyArcana,
                birthPhase = snapshot.birthPhase, todayPhase = model.moonInfo.phase,
                todayPhaseIndex = model.moonInfo.nameIndex, bioPhysical = bio.physical,
                bioEmotional = bio.emotional, bioIntellectual = bio.intellectual,
            )
            val (hl, line) = WidgetPersonalCopy.pick(copy.lang, signal)
            personalHeadline = hl
            personalLine = line
        } else {
            personalHeadline = null
            personalLine = null
        }
        val skyFacts = if (!isScience && snapshot == null) WidgetSkyFacts.forModel(copy, model) else null
        val moonBitmap = WidgetMoonRenderer.renderHeroBitmap(context, model.moonInfo.phase, model.moonInfo.illum)
        val gaugeBitmap = snapshot?.let {
            WidgetMoonRenderer.renderPersonalEnergyGauge(it.alignmentFraction, it.isPeakWindow, isMystic)
        }
        val underlineBitmap = snapshot?.let {
            val strength = (0.18f + it.alignmentFraction * 0.54f + it.resonanceStrength * 0.28f).coerceIn(0.18f, 1f)
            WidgetMoonRenderer.renderResonanceUnderlineBar(strength, isMystic)
        }
        provideContent {
            TodayPhaseContent(
                model, copy, window, moonBitmap, gaugeBitmap, underlineBitmap,
                isScience, isMystic, snapshot?.isPeakWindow == true, personalHeadline, personalLine, skyFacts,
            )
        }
    }
}

class TodayPhaseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayPhaseWidget()
}

@Composable
private fun TodayPhaseContent(
    model: TodayWidgetModel,
    copy: WidgetCopy,
    window: IntradayLunarWindow,
    moonBitmap: Bitmap,
    gaugeBitmap: Bitmap?,
    underlineBitmap: Bitmap?,
    isScience: Boolean,
    isMystic: Boolean,
    isPeak: Boolean,
    personalHeadline: String?,
    personalLine: String?,
    skyFacts: WidgetSkyFacts?,
) {
    val prefs = currentState<Preferences>()
    val opacityLevel = prefs[WidgetOpacityState.OPACITY_LEVEL_KEY] ?: WidgetOpacityState.DEFAULT_LEVEL
    val bgRes = WidgetOpacityState.backgroundDrawableFor(opacityLevel)
    val width = LocalSize.current.width
    val fullPhase = copy.phaseName(model.moonInfo.nameIndex)

    Box(
        modifier = GlanceModifier.fillMaxSize().background(ImageProvider(bgRes)).clickable(WidgetStrings.openTabAction("MOON")),
        contentAlignment = Alignment.Center,
    ) {
        when {
            width < 130.dp -> {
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
                            if (underlineBitmap != null) {
                                Spacer(GlanceModifier.height(1.dp))
                                GoldenBarImage(underlineBitmap, 3.5f, hPadDp = 8)
                            }
                            Text(
                                text = "${model.illumPercent}%",
                                style = TextStyle(color = WidgetTheme.PrimaryText, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                                maxLines = 1,
                            )
                        }
                        else -> {
                            Image(ImageProvider(moonBitmap), contentDescription = fullPhase, modifier = GlanceModifier.size(54.dp))
                        }
                    }
                }
            }
            width < 190.dp -> {
                Row(
                    modifier = GlanceModifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(ImageProvider(moonBitmap), contentDescription = fullPhase, modifier = GlanceModifier.size(50.dp))
                    Spacer(GlanceModifier.width(8.dp))
                    Column(modifier = GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = skyFacts?.headline ?: personalHeadline ?: copy.compactPhaseName(model.moonInfo.nameIndex),
                            style = TextStyle(color = WidgetTheme.PrimaryText, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                            modifier = GlanceModifier.padding(end = 14.dp),
                            maxLines = 1,
                        )
                        if (skyFacts != null) {
                            SkyFactsBlock(skyFacts, skyFacts.syzygyCompact, fontSizeSp = 10f)
                        } else if (!isScience) {
                            CompanionGaugeBlock(
                                gaugeBitmap = gaugeBitmap,
                                stateLine = personalLine ?: copy.personalStateLine(model.moonInfo.nameIndex, isPeak, isMystic),
                                gaugeHeightDp = 5,
                                fontSizeSp = 10f,
                            )
                        } else {
                            if (gaugeBitmap != null) { Spacer(GlanceModifier.height(2.dp)); GoldenBarImage(gaugeBitmap, 5f) }
                            Spacer(GlanceModifier.height(2.dp))
                            Text(
                                text = if (width >= 175.dp) {
                                    "${copy.ageShort} ${copy.formatAge(model.ageDays)} · ${copy.diurnalLine(window)}"
                                } else {
                                    "${copy.ageShort} ${copy.formatAge(model.ageDays)}"
                                },
                                style = TextStyle(color = WidgetTheme.SecondaryText, fontSize = 11.sp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            else -> {
                val moonSize = if (width >= 245.dp) 58.dp else 56.dp
                Row(
                    modifier = GlanceModifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(ImageProvider(moonBitmap), contentDescription = fullPhase, modifier = GlanceModifier.size(moonSize))
                    Spacer(GlanceModifier.width(10.dp))
                    Column(modifier = GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = skyFacts?.headlineFull ?: personalHeadline ?: fullPhase,
                            style = TextStyle(color = WidgetTheme.PrimaryText, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                            modifier = GlanceModifier.padding(end = 16.dp),
                            maxLines = 1,
                        )
                        if (skyFacts != null) {
                            SkyFactsBlock(skyFacts, if (width >= 245.dp) skyFacts.syzygyFull else skyFacts.syzygyCompact, fontSizeSp = 11f)
                        } else if (!isScience) {
                            CompanionGaugeBlock(
                                gaugeBitmap = gaugeBitmap,
                                stateLine = personalLine ?: copy.personalStateLine(model.moonInfo.nameIndex, isPeak, isMystic),
                                gaugeHeightDp = 6,
                                fontSizeSp = 11f,
                            )
                        } else {
                            val nextQuarterName = copy.quarterName(model.nextQuarter.quarter)
                            val nextQuarterDate = copy.formatShort(model.nextQuarter.epochMillis)
                            if (gaugeBitmap != null) { Spacer(GlanceModifier.height(1.dp)); GoldenBarImage(gaugeBitmap, 5f) }
                            Spacer(GlanceModifier.height(2.dp))
                            Text(
                                text = "${model.illumPercent}% · ${copy.diurnalLine(window)}",
                                style = TextStyle(color = WidgetTheme.SecondaryText, fontSize = 11.sp),
                                maxLines = 1,
                            )
                            Spacer(GlanceModifier.height(2.dp))
                            Text(
                                text = "${copy.quarterSymbol(model.nextQuarter.quarter)} $nextQuarterName · $nextQuarterDate",
                                style = TextStyle(color = WidgetTheme.Gold, fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        Box(modifier = GlanceModifier.fillMaxSize().padding(top = 3.dp, end = 3.dp), contentAlignment = Alignment.TopEnd) {
            OpacityToggleButton(WidgetOpacityState.KIND_TODAY)
        }
    }
}

@Composable
private fun GoldenBarImage(bitmap: Bitmap, heightDp: Float, hPadDp: Int = 0) {
    val mod = if (hPadDp > 0) GlanceModifier.fillMaxWidth().padding(horizontal = hPadDp.dp).height(heightDp.dp)
    else GlanceModifier.fillMaxWidth().height(heightDp.dp)
    Image(provider = ImageProvider(bitmap), contentDescription = null, modifier = mod, contentScale = ContentScale.FillBounds)
}

/** Pure sky facts (no birth date): lunar day + illumination, then Full/New Moon countdown; wraps on words. */
@Composable
private fun SkyFactsBlock(facts: WidgetSkyFacts, syzygy: String, fontSizeSp: Float) {
    Spacer(GlanceModifier.height(2.dp))
    Text(
        text = facts.dayLine,
        style = TextStyle(color = WidgetTheme.SecondaryText, fontSize = fontSizeSp.sp),
        maxLines = 1,
    )
    Text(
        text = syzygy,
        style = TextStyle(color = WidgetTheme.Gold, fontSize = fontSizeSp.sp, fontWeight = FontWeight.Medium),
        maxLines = 2,
    )
}

@Composable
private fun CompanionGaugeBlock(
    gaugeBitmap: Bitmap?,
    stateLine: String,
    gaugeHeightDp: Int,
    fontSizeSp: Float,
) {
    if (gaugeBitmap != null) {
        Spacer(GlanceModifier.height(2.dp))
        GoldenBarImage(gaugeBitmap, gaugeHeightDp.toFloat())
    }
    Spacer(GlanceModifier.height(2.dp))
    Text(
        text = stateLine,
        style = TextStyle(color = WidgetTheme.CompanionText, fontSize = fontSizeSp.sp),
        maxLines = 2,
    )
}
