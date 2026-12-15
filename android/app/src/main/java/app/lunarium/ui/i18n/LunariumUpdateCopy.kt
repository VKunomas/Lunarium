package app.lunarium.ui.i18n

import app.lunarium.update.UpdateDownloadError
import java.util.Locale

data class LunariumUpdateCopy(
    val lang: AppLanguage,
    val updateToPrefix: String,
    val downloadingPrefix: String,
    val mbUnit: String,
    val verifying: String,
    val readyToInstallPrefix: String,
    val install: String,
    val cancel: String,
    val retry: String,
    val permissionHint: String,
    val openSettings: String,
    val errorNetwork: String,
    val errorChecksum: String,
    val errorInvalidRelease: String,
    val errorInstaller: String,
    val errorStorage: String,
) {
    fun updateToLabel(version: String): String =
        if (version.isNotBlank()) "$updateToPrefix v$version" else updateToPrefix

    fun downloadingProgress(downloadedBytes: Long, totalBytes: Long): String {
        val loc = if (lang == AppLanguage.RU) Locale.forLanguageTag("ru-RU") else Locale.US
        val dlMb = String.format(loc, "%.1f", downloadedBytes.toDouble() / 1_048_576.0)
        if (totalBytes > 0L) {
            val totMb = String.format(loc, "%.1f", totalBytes.toDouble() / 1_048_576.0)
            val pct = ((downloadedBytes * 100L) / totalBytes).coerceIn(0L, 100L)
            return "$downloadingPrefix $dlMb / $totMb $mbUnit ($pct%)"
        }
        return "$downloadingPrefix $dlMb $mbUnit"
    }

    fun readyLabel(version: String): String =
        if (version.isNotBlank()) "$readyToInstallPrefix v$version" else readyToInstallPrefix

    fun errorMessage(error: UpdateDownloadError): String = when (error) {
        UpdateDownloadError.NETWORK -> errorNetwork
        UpdateDownloadError.CHECKSUM_MISMATCH -> errorChecksum
        UpdateDownloadError.INVALID_RELEASE -> errorInvalidRelease
        UpdateDownloadError.INSTALLER_UNAVAILABLE -> errorInstaller
        UpdateDownloadError.STORAGE -> errorStorage
    }
}

private val RU_UPDATE_COPY = LunariumUpdateCopy(
    lang = AppLanguage.RU,
    updateToPrefix = "Обновить до",
    downloadingPrefix = "Скачивание…",
    mbUnit = "МБ",
    verifying = "Проверка файла…",
    readyToInstallPrefix = "Готово к установке:",
    install = "Установить",
    cancel = "Отмена",
    retry = "Повторить",
    permissionHint = "Разрешите установку приложений из этого источника в настройках, чтобы продолжить обновление.",
    openSettings = "Открыть настройки",
    errorNetwork = "Не удалось скачать обновление. Проверьте подключение и попробуйте снова.",
    errorChecksum = "Файл обновления не прошёл проверку целостности и был удалён.",
    errorInvalidRelease = "Не удалось определить файл обновления для этой версии.",
    errorInstaller = "Не удалось открыть системный установщик для этого файла.",
    errorStorage = "Не удалось сохранить файл обновления во временный кэш.",
)

private val EN_UPDATE_COPY = LunariumUpdateCopy(
    lang = AppLanguage.EN,
    updateToPrefix = "Update to",
    downloadingPrefix = "Downloading…",
    mbUnit = "MB",
    verifying = "Verifying file…",
    readyToInstallPrefix = "Ready to install:",
    install = "Install",
    cancel = "Cancel",
    retry = "Retry",
    permissionHint = "Allow installing apps from this source in Settings to continue the update.",
    openSettings = "Open settings",
    errorNetwork = "Could not download the update. Check your connection and try again.",
    errorChecksum = "The downloaded file failed integrity verification and was removed.",
    errorInvalidRelease = "Could not resolve a valid update package for this release.",
    errorInstaller = "Could not open the system package installer for this file.",
    errorStorage = "Could not save the update file to temporary cache.",
)

fun updateCopyFor(lang: AppLanguage): LunariumUpdateCopy = when (lang) {
    AppLanguage.RU -> RU_UPDATE_COPY
    AppLanguage.EN -> EN_UPDATE_COPY
}
