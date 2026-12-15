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
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import app.lunarium.domain.astronomy.TodayWidgetModel
import app.lunarium.domain.astronomy.WidgetForecastMath

class TodayPhaseWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(
        setOf(DpSize(56.dp, 56.dp), DpSize(140.dp, 56.dp)),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val nowMillis = System.currentTimeMillis()
        val model = WidgetForecastMath.buildTodayModel(nowMillis)
        val copy = WidgetStrings.load(context)
        val moonBitmap = WidgetMoonRenderer.renderHeroBitmap(
            context = context,
            phase = model.moonInfo.phase,
            illum = model.moonInfo.illum,
        )
        provideContent {
            TodayPhaseContent(model = model, copy = copy, moonBitmap = moonBitmap)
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
    moonBitmap: Bitmap,
) {
    val prefs = currentState<Preferences>()
    val opacityLevel = prefs[WidgetOpacityState.OPACITY_LEVEL_KEY] ?: WidgetOpacityState.DEFAULT_LEVEL
    val bgRes = WidgetOpacityState.backgroundDrawableFor(opacityLevel)
    val isCompact = LocalSize.current.width < 130.dp
    val phaseLabel = copy.phaseName(model.moonInfo.nameIndex)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(bgRes))
            .clickable(WidgetStrings.openTabAction("MOON")),
        contentAlignment = Alignment.Center,
    ) {
        if (isCompact) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(moonBitmap),
                    contentDescription = phaseLabel,
                    modifier = GlanceModifier.size(44.dp),
                )
                Text(
                    text = "${model.illumPercent}%",
                    style = TextStyle(
                        color = WidgetTheme.PrimaryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                )
            }
        } else {
            val nextQuarterName = copy.quarterName(model.nextQuarter.quarter)
            val nextQuarterDate = copy.formatShort(model.nextQuarter.epochMillis)
            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(moonBitmap),
                    contentDescription = phaseLabel,
                    modifier = GlanceModifier.size(56.dp),
                )
                Spacer(GlanceModifier.width(10.dp))
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = phaseLabel,
                        style = TextStyle(
                            color = WidgetTheme.PrimaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = "${copy.illumShort} ${model.illumPercent}% · ${copy.ageShort} ${copy.formatAge(model.ageDays)}",
                        style = TextStyle(
                            color = WidgetTheme.SecondaryText,
                            fontSize = 11.sp,
                        ),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = "${copy.nextQuarterLabel} ${copy.quarterSymbol(model.nextQuarter.quarter)} $nextQuarterName ($nextQuarterDate)",
                        style = TextStyle(
                            color = WidgetTheme.Gold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(top = 3.dp, end = 3.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
            OpacityToggleButton(WidgetOpacityState.KIND_TODAY)
        }
    }
}
