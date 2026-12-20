package app.lunarium

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.lunarium.ui.LunariumApp
import app.lunarium.ui.LunariumTab

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_TAB = "open_tab"
    }

    private var requestedTab by mutableStateOf<LunariumTab?>(null)
    private var moonResetSignal by mutableIntStateOf(0)
    private var stoppedInBackground = false
    private var resetOnBackgroundStop = false
    private var hasExplicitNewIntentTab = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        requestedTab = resolveTab(intent)

        setContent {
            LunariumApp(
                requestedTab = requestedTab,
                moonResetSignal = moonResetSignal,
                onConsumeRequestedTab = { requestedTab = null },
            )
        }
    }

    override fun onStart() {
        super.onStart()
        if (stoppedInBackground) {
            stoppedInBackground = false
            val alreadyReset = resetOnBackgroundStop
            resetOnBackgroundStop = false
            if (!alreadyReset && !hasExplicitNewIntentTab) {
                moonResetSignal++
            }
        } else {
            resetOnBackgroundStop = false
        }
        hasExplicitNewIntentTab = false
    }

    override fun onStop() {
        stoppedInBackground = true
        if (!isChangingConfigurations) {
            resetOnBackgroundStop = true
            moonResetSignal++
        }
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        stoppedInBackground = false
        resetOnBackgroundStop = false
        val tab = resolveTab(intent)
        if (tab != null) {
            hasExplicitNewIntentTab = true
            requestedTab = tab
        } else {
            hasExplicitNewIntentTab = false
            requestedTab = null
            moonResetSignal++
        }
    }

    private fun resolveTab(intent: Intent?): LunariumTab? {
        val raw = intent?.getStringExtra(EXTRA_OPEN_TAB) ?: return null
        return LunariumTab.entries.firstOrNull { it.name == raw }
    }
}
