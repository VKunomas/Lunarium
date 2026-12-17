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
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.TodayWidgetModel
import app.lunarium.domain.astronomy.WidgetForecastMath
import java.util.Calendar

class TodayPhaseWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(
        setOf(DpSize(56.dp, 56.dp), DpSize(140.dp, 56.dp), DpSize(240.dp, 56.dp)),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val nowMillis = System.currentTimeMillis()
        val localHour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
        val window = IntradayLunarWindow.forHour(localHour)
        val model = WidgetForecastMath.buildTodayModel(nowMillis)
        val copy = WidgetStrings.load(context)
        val moonBitmap = WidgetMoonRenderer.renderHeroBitmap(
            context = context,
            phase = model.moonInfo.phase,
            illum = model.moonInfo.illum,
        )
        provideContent {
            TodayPhaseContent(model = model, copy = copy, window = window, moonBitmap = moonBitmap)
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
                    Image(ImageProvider(moonBitmap), contentDescription = fullPhase, modifier = GlanceModifier.size(44.dp))
                    Text(
                        text = "${model.illumPercent}%",
                        style = TextStyle(color = WidgetTheme.PrimaryText, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                        maxLines = 1,
                    )
                }
            }
            width < 230.dp -> {
                Row(
                    modifier = GlanceModifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(ImageProvider(moonBitmap), contentDescription = fullPhase, modifier = GlanceModifier.size(48.dp))
                    Spacer(GlanceModifier.width(8.dp))
                    Column(modifier = GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = copy.compactPhaseName(model.moonInfo.nameIndex),
                            style = TextStyle(color = WidgetTheme.PrimaryText, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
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
            else -> {
                val nextQuarterName = copy.quarterName(model.nextQuarter.quarter)
                val nextQuarterDate = copy.formatShort(model.nextQuarter.epochMillis)
                Row(
                    modifier = GlanceModifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(ImageProvider(moonBitmap), contentDescription = fullPhase, modifier = GlanceModifier.size(56.dp))
                    Spacer(GlanceModifier.width(10.dp))
                    Column(modifier = GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = fullPhase,
                            style = TextStyle(color = WidgetTheme.PrimaryText, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                        Spacer(GlanceModifier.height(2.dp))
                        Text(
                            text = "${copy.illumShort} ${model.illumPercent}% · ${copy.diurnalLine(window)}",
                            style = TextStyle(color = WidgetTheme.SecondaryText, fontSize = 11.sp),
                            maxLines = 1,
                        )
                        Spacer(GlanceModifier.height(2.dp))
                        Text(
                            text = "${copy.nextQuarterLabel} ${copy.quarterSymbol(model.nextQuarter.quarter)} $nextQuarterName ($nextQuarterDate)",
                            style = TextStyle(color = WidgetTheme.Gold, fontSize = 10.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Box(modifier = GlanceModifier.fillMaxSize().padding(top = 3.dp, end = 3.dp), contentAlignment = Alignment.TopEnd) {
            OpacityToggleButton(WidgetOpacityState.KIND_TODAY)
        }
    }
}
