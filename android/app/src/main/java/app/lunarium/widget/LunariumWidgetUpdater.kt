package app.lunarium.widget

import android.content.BroadcastReceiver
import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Triggers immediate Glance refresh across all Lunarium homescreen widgets.
 * Provides [updateFromBroadcast] using `goAsync()` so broadcast-triggered updates finish cleanly.
 */
object LunariumWidgetUpdater {
    const val DEFAULT_TIMEOUT_MS = 8_000L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun updateAll(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            updateAllAwait(appContext)
        }
    }

    suspend fun updateAllAwait(context: Context, timeoutMs: Long = DEFAULT_TIMEOUT_MS): Boolean {
        val appContext = context.applicationContext
        return withTimeoutOrNull(timeoutMs) {
            runCatching { TodayPhaseWidget().updateAll(appContext) }
            runCatching { WeekAheadWidget().updateAll(appContext) }
            runCatching { FullMoonCountdownWidget().updateAll(appContext) }
            true
        } ?: false
    }

    fun updateFromBroadcast(
        receiver: BroadcastReceiver,
        context: Context,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS,
        block: suspend () -> Unit = {},
    ) {
        val appContext = context.applicationContext
        val pending = runCatching { receiver.goAsync() }.getOrNull()
        scope.launch {
            try {
                runCatching { block() }
                updateAllAwait(appContext, timeoutMs)
            } finally {
                runCatching { pending?.finish() }
            }
        }
    }
}
