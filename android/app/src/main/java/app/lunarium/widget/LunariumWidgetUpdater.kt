package app.lunarium.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Triggers immediate Glance refresh across all Lunarium homescreen widgets.
 */
object LunariumWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun updateAll(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching { TodayPhaseWidget().updateAll(appContext) }
            runCatching { WeekAheadWidget().updateAll(appContext) }
            runCatching { FullMoonCountdownWidget().updateAll(appContext) }
        }
    }
}
