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
import app.lunarium.ui.UpdateUiState
import app.lunarium.update.ApkInstaller
import app.lunarium.update.UpdateActions
import app.lunarium.update.UpdateChecksum
import app.lunarium.update.UpdateDownloadError
import app.lunarium.update.UpdateDownloadResult
import app.lunarium.update.UpdateDownloadState
import app.lunarium.update.UpdateDownloader
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_TAB = "open_tab"
    }

    private var updateChecker: UpdateChecker? = null
    private var updateState by mutableStateOf(UpdateUiState())
    private var downloadState by mutableStateOf<UpdateDownloadState>(UpdateDownloadState.Idle)
    private var requestedTab by mutableStateOf<LunariumTab?>(null)
    private var moonResetSignal by mutableIntStateOf(0)
    private var stoppedInBackground = false
    private var resetOnBackgroundStop = false
    private var hasExplicitNewIntentTab = false

    private var activeDownloadCancel: AtomicBoolean? = null
    private var pendingInstallVersion: String? = null
    private var pendingInstallApkPath: String? = null
    private var awaitingInstallPermission = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        requestedTab = resolveTab(intent)

        val actions = if (BuildConfig.SELF_UPDATE_ENABLED) {
            val checker = UpdateChecker(this).also { updateChecker = it }
            updateState = parseUpdateState(checker.configJson, checker.installedVersion)

            Thread(
                { UpdateDownloader.cleanStaleApks(applicationContext, checker.installedVersion) },
                "lunarium-apk-clean",
            ).apply { isDaemon = true }.start()

            if (savedInstanceState == null && checker.isAutoCheckEnabled()) {
                checker.checkAsync(false) { json ->
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) {
                            updateState = parseUpdateState(json, checker.installedVersion)
                        }
                    }
                }
            }

            UpdateActions(
                onToggleAutoUpdate = { enabled ->
                    updateChecker?.let {
                        it.setAutoCheckEnabled(enabled)
                        updateState = updateState.copy(autoCheck = enabled)
                    }
                },
                onCheckUpdatesNow = {
                    val c = updateChecker ?: return@UpdateActions
                    updateState = updateState.copy(status = "checking")
                    c.checkAsync(true) { json ->
                        runOnUiThread {
                            if (!isFinishing && !isDestroyed) {
                                updateState = parseUpdateState(json, c.installedVersion)
                            }
                        }
                    }
                },
                onDownloadUpdate = ::startInAppUpdate,
                onCancelDownload = ::cancelInAppUpdate,
                onInstallDownloaded = ::installPendingOrReadyApk,
                onOpenInstallSettings = ::openInstallPermissionSettings,
            )
        } else {
            updateState = UpdateUiState(version = BuildConfig.VERSION_NAME)
            UpdateActions({}, {}, {}, {}, {}, {})
        }

        setContent {
            LunariumApp(
                updateState = updateState,
                downloadState = downloadState,
                updateActions = actions,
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
            if (!alreadyReset && !hasExplicitNewIntentTab && !awaitingInstallPermission) {
                moonResetSignal++
            }
        } else {
            resetOnBackgroundStop = false
        }
        hasExplicitNewIntentTab = false
    }

    override fun onStop() {
        stoppedInBackground = true
        if (!isChangingConfigurations && !awaitingInstallPermission) {
            resetOnBackgroundStop = true
            moonResetSignal++
        }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        if (!BuildConfig.SELF_UPDATE_ENABLED || !awaitingInstallPermission) return
        awaitingInstallPermission = false
        val version = pendingInstallVersion ?: return
        val path = pendingInstallApkPath ?: return
        val apkFile = File(path)
        if (ApkInstaller.canRequestPackageInstalls(this) && apkFile.isFile) {
            launchReadyInstaller(version, apkFile)
        }
    }

    override fun onDestroy() {
        activeDownloadCancel?.set(true)
        activeDownloadCancel = null
        super.onDestroy()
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

    private fun startInAppUpdate() {
        if (!BuildConfig.SELF_UPDATE_ENABLED) return
        if (downloadState is UpdateDownloadState.Downloading || downloadState is UpdateDownloadState.Verifying) {
            return
        }
        val cleanVersion = UpdateChecksum.normalizeVersion(updateState.latestVersion)
        if (cleanVersion == null) {
            downloadState = UpdateDownloadState.Error("", UpdateDownloadError.INVALID_RELEASE)
            return
        }

        val cancelFlag = AtomicBoolean(false)
        activeDownloadCancel = cancelFlag
        pendingInstallVersion = null
        pendingInstallApkPath = null
        awaitingInstallPermission = false
        downloadState = UpdateDownloadState.Downloading(cleanVersion, 0L, -1L)

        val worker = Thread({
            val result = UpdateDownloader.downloadAndVerify(
                context = applicationContext,
                rawVersion = cleanVersion,
                cancelFlag = cancelFlag,
                onProgress = { downloaded, total ->
                    runOnUiThread {
                        if (!isDestroyed && !cancelFlag.get()) {
                            downloadState = UpdateDownloadState.Downloading(cleanVersion, downloaded, total)
                        }
                    }
                },
                onVerifying = {
                    runOnUiThread {
                        if (!isDestroyed && !cancelFlag.get()) {
                            downloadState = UpdateDownloadState.Verifying(cleanVersion)
                        }
                    }
                },
            )
            runOnUiThread {
                if (activeDownloadCancel === cancelFlag) activeDownloadCancel = null
                if (isDestroyed) return@runOnUiThread
                when (result) {
                    is UpdateDownloadResult.Success -> {
                        pendingInstallVersion = result.version
                        pendingInstallApkPath = result.file.absolutePath
                        if (ApkInstaller.canRequestPackageInstalls(this@MainActivity)) {
                            launchReadyInstaller(result.version, result.file)
                        } else {
                            awaitingInstallPermission = true
                            downloadState = UpdateDownloadState.PermissionRequired(result.version, result.file.absolutePath)
                            ApkInstaller.openUnknownAppSourcesSettings(this@MainActivity)
                        }
                    }
                    UpdateDownloadResult.Cancelled -> downloadState = UpdateDownloadState.Idle
                    is UpdateDownloadResult.Failed -> downloadState = UpdateDownloadState.Error(cleanVersion, result.error)
                }
            }
        }, "lunarium-apk-download")
        worker.isDaemon = true
        worker.start()
    }

    private fun cancelInAppUpdate() {
        if (!BuildConfig.SELF_UPDATE_ENABLED) return
        activeDownloadCancel?.set(true)
        activeDownloadCancel = null
        awaitingInstallPermission = false
        pendingInstallVersion = null
        pendingInstallApkPath = null
        downloadState = UpdateDownloadState.Idle
    }

    private fun installPendingOrReadyApk() {
        if (!BuildConfig.SELF_UPDATE_ENABLED) return
        val ready = downloadState as? UpdateDownloadState.ReadyToInstall
        val version = ready?.version ?: pendingInstallVersion ?: ""
        val path = ready?.filePath ?: pendingInstallApkPath
        val apkFile = path?.let(::File)
        if (apkFile == null || !apkFile.isFile) {
            downloadState = UpdateDownloadState.Error(version, UpdateDownloadError.INSTALLER_UNAVAILABLE)
            return
        }
        pendingInstallVersion = version
        pendingInstallApkPath = path
        if (ApkInstaller.canRequestPackageInstalls(this)) {
            launchReadyInstaller(version, apkFile)
        } else {
            awaitingInstallPermission = true
            downloadState = UpdateDownloadState.PermissionRequired(version, path)
            ApkInstaller.openUnknownAppSourcesSettings(this)
        }
    }

    private fun openInstallPermissionSettings() {
        if (!BuildConfig.SELF_UPDATE_ENABLED) return
        awaitingInstallPermission = true
        ApkInstaller.openUnknownAppSourcesSettings(this)
    }

    private fun launchReadyInstaller(version: String, apkFile: File) {
        if (!BuildConfig.SELF_UPDATE_ENABLED) return
        downloadState = UpdateDownloadState.ReadyToInstall(version, apkFile.absolutePath)
        if (!ApkInstaller.launchInstaller(this, apkFile)) {
            downloadState = UpdateDownloadState.Error(version, UpdateDownloadError.INSTALLER_UNAVAILABLE)
        }
    }

    private fun resolveTab(intent: Intent?): LunariumTab? {
        val raw = intent?.getStringExtra(EXTRA_OPEN_TAB) ?: return null
        return LunariumTab.entries.firstOrNull { it.name == raw }
    }

    private fun parseUpdateState(json: String, installedVersion: String): UpdateUiState = try {
        val obj = JSONObject(json)
        UpdateUiState(
            version = obj.optString("version", installedVersion),
            autoCheck = obj.optBoolean("autoCheck", false),
            status = obj.optString("status", ""),
            latestVersion = obj.optString("latestVersion", ""),
            available = obj.optBoolean("available", false),
        )
    } catch (_: Exception) {
        UpdateUiState(version = installedVersion)
    }
}
