package app.lunarium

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
import app.lunarium.ui.UpdateUiState
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    private lateinit var updateChecker: UpdateChecker
    private var updateState by mutableStateOf(UpdateUiState())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        updateChecker = UpdateChecker(this)
        updateState = parseUpdateState(updateChecker.configJson)
        if (savedInstanceState == null) {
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

    private fun parseUpdateState(json: String): UpdateUiState = try {
        val obj = JSONObject(json)
        UpdateUiState(
            version = obj.optString("version", updateChecker.installedVersion),
            autoCheck = obj.optBoolean("autoCheck", true),
            status = obj.optString("status", ""),
            latestVersion = obj.optString("latestVersion", ""),
            available = obj.optBoolean("available", false),
        )
    } catch (_: Exception) {
        UpdateUiState(version = updateChecker.installedVersion)
    }
}
