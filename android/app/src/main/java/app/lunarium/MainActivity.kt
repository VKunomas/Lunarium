package app.lunarium

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.lunarium.ui.LunariumApp
import app.lunarium.ui.LunariumTab
import app.lunarium.ui.UpdateUiState
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_TAB = "open_tab"
    }

    private lateinit var updateChecker: UpdateChecker
    private var updateState by mutableStateOf(UpdateUiState())
    private var requestedTab by mutableStateOf<LunariumTab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        updateChecker = UpdateChecker(this)
        updateState = parseUpdateState(updateChecker.configJson)
        requestedTab = resolveTab(intent)
        if (savedInstanceState == null && updateChecker.isAutoCheckEnabled()) {
            updateChecker.checkAsync(false) { json ->
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        updateState = parseUpdateState(json)
                    }
                }
            }
        }

        setContent {
            LunariumApp(
                updateState = updateState,
                requestedTab = requestedTab,
                onConsumeRequestedTab = { requestedTab = null },
                onToggleAutoUpdate = { enabled ->
                    updateChecker.setAutoCheckEnabled(enabled)
                    updateState = updateState.copy(autoCheck = enabled)
                },
                onCheckUpdatesNow = {
                    updateState = updateState.copy(status = "checking")
                    updateChecker.checkAsync(true) { json ->
                        runOnUiThread {
                            if (!isFinishing && !isDestroyed) {
                                updateState = parseUpdateState(json)
                            }
                        }
                    }
                },
                onDownloadUpdate = {
                    UpdateChecker.openReleases(this@MainActivity)
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        resolveTab(intent)?.let { requestedTab = it }
    }

    private fun resolveTab(intent: Intent?): LunariumTab? {
        val raw = intent?.getStringExtra(EXTRA_OPEN_TAB) ?: return null
        return LunariumTab.entries.firstOrNull { it.name == raw }
    }

    private fun parseUpdateState(json: String): UpdateUiState = try {
        val obj = JSONObject(json)
        UpdateUiState(
            version = obj.optString("version", updateChecker.installedVersion),
            autoCheck = obj.optBoolean("autoCheck", false),
            status = obj.optString("status", ""),
            latestVersion = obj.optString("latestVersion", ""),
            available = obj.optBoolean("available", false),
        )
    } catch (_: Exception) {
        UpdateUiState(version = updateChecker.installedVersion)
    }
}
