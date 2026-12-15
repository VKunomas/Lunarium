package app.lunarium.update

enum class UpdateDownloadError {
    NETWORK,
    CHECKSUM_MISMATCH,
    INVALID_RELEASE,
    INSTALLER_UNAVAILABLE,
    STORAGE,
}

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState

    data class Downloading(
        val version: String,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateDownloadState

    data class Verifying(val version: String) : UpdateDownloadState

    data class ReadyToInstall(val version: String, val filePath: String) : UpdateDownloadState

    data class PermissionRequired(val version: String, val filePath: String) : UpdateDownloadState

    data class Error(val version: String, val reason: UpdateDownloadError) : UpdateDownloadState
}

data class UpdateActions(
    val onToggleAutoUpdate: (Boolean) -> Unit,
    val onCheckUpdatesNow: () -> Unit,
    val onDownloadUpdate: () -> Unit,
    val onCancelDownload: () -> Unit,
    val onInstallDownloaded: () -> Unit,
    val onOpenInstallSettings: () -> Unit,
)
