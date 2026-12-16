package app.lunarium.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.padding
import androidx.glance.layout.size
import app.lunarium.R

internal object WidgetOpacityState {
    const val DEFAULT_LEVEL = 2
    const val KIND_TODAY = "today"
    const val KIND_WEEK = "week"
    const val KIND_COUNTDOWN = "countdown"

    val OPACITY_LEVEL_KEY = intPreferencesKey("widget_opacity_level")
    val WIDGET_KIND_KEY = ActionParameters.Key<String>("widget_kind")

    fun nextLevel(current: Int): Int = ((current % 4) + 4 + 1) % 4

    fun backgroundDrawableFor(level: Int): Int = when (level) {
        0 -> R.drawable.widget_card_bg
        1 -> R.drawable.widget_card_bg_70
        2 -> R.drawable.widget_card_bg_35
        else -> R.drawable.widget_card_bg_0
    }
}

class CycleWidgetOpacityAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[WidgetOpacityState.OPACITY_LEVEL_KEY] ?: WidgetOpacityState.DEFAULT_LEVEL
            prefs[WidgetOpacityState.OPACITY_LEVEL_KEY] = WidgetOpacityState.nextLevel(current)
        }
        when (parameters[WidgetOpacityState.WIDGET_KIND_KEY]) {
            WidgetOpacityState.KIND_TODAY -> TodayPhaseWidget().update(context, glanceId)
            WidgetOpacityState.KIND_WEEK -> WeekAheadWidget().update(context, glanceId)
            WidgetOpacityState.KIND_COUNTDOWN -> FullMoonCountdownWidget().update(context, glanceId)
            else -> {
                TodayPhaseWidget().update(context, glanceId)
                WeekAheadWidget().update(context, glanceId)
                FullMoonCountdownWidget().update(context, glanceId)
            }
        }
    }
}

@Composable
internal fun OpacityToggleButton(widgetKind: String) {
    Box(
        modifier = GlanceModifier
            .size(24.dp)
            .clickable(
                actionRunCallback<CycleWidgetOpacityAction>(
                    actionParametersOf(WidgetOpacityState.WIDGET_KIND_KEY to widgetKind),
                ),
            )
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_opacity),
            contentDescription = "Widget appearance settings",
            modifier = GlanceModifier.size(13.dp),
        )
    }
}
