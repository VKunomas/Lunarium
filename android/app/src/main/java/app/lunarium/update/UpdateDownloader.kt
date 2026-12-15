package app.lunarium.update

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean
import javax.net.ssl.HttpsURLConnection

sealed interface UpdateDownloadResult {
    data class Success(val version: String, val file: File) : UpdateDownloadResult
    data object Cancelled : UpdateDownloadResult
    data class Failed(val error: UpdateDownloadError) : UpdateDownloadResult
}

object UpdateDownloader {
    private const val UPDATES_DIR = "updates"
    private const val USER_AGENT = "Lunarium-Android"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MAX_REDIRECTS = 5
    private const val BUFFER_BYTES = 8192
    private const val PROGRESS_INTERVAL_MS = 80L
    private const val MAX_SUMS_BYTES = 262_144
    private val APK_FILE_REGEX = Regex("^Lunarium-v(.+)\\.apk$")

    fun downloadAndVerify(
        context: Context,
        rawVersion: String,
        cancelFlag: AtomicBoolean,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
        onVerifying: () -> Unit,
    ): UpdateDownloadResult {
        val clean = UpdateChecksum.normalizeVersion(rawVersion)
            ?: return UpdateDownloadResult.Failed(UpdateDownloadError.INVALID_RELEASE)
        val fileName = UpdateChecksum.releaseApkFileName(clean)
            ?: return UpdateDownloadResult.Failed(UpdateDownloadError.INVALID_RELEASE)
        val apkUrl = UpdateChecksum.releaseApkUrl(clean)
            ?: return UpdateDownloadResult.Failed(UpdateDownloadError.INVALID_RELEASE)
        val sumsUrl = UpdateChecksum.releaseSha256Url(clean)
            ?: return UpdateDownloadResult.Failed(UpdateDownloadError.INVALID_RELEASE)

        val dir = File(context.cacheDir, UPDATES_DIR)
        if (!dir.exists() && !dir.mkdirs()) {
            return UpdateDownloadResult.Failed(UpdateDownloadError.STORAGE)
        }
        val partFile = File(dir, "$fileName.part")
        val targetFile = File(dir, fileName)
        partFile.delete()

        val downloadError = downloadToPartFile(apkUrl, partFile, cancelFlag, onProgress)
        if (downloadError != null) {
            cleanupFiles(partFile, targetFile)
            return if (cancelFlag.get()) UpdateDownloadResult.Cancelled else UpdateDownloadResult.Failed(downloadError)
        }
        if (cancelFlag.get()) {
            cleanupFiles(partFile, targetFile)
            return UpdateDownloadResult.Cancelled
        }

        onVerifying()
        val sumsContent = try {
            fetchText(sumsUrl, cancelFlag)
        } catch (_: CancelledException) {
            cleanupFiles(partFile, targetFile)
            return UpdateDownloadResult.Cancelled
        } catch (_: IOException) {
            cleanupFiles(partFile, targetFile)
            return UpdateDownloadResult.Failed(UpdateDownloadError.NETWORK)
        }

        if (cancelFlag.get()) {
            cleanupFiles(partFile, targetFile)
            return UpdateDownloadResult.Cancelled
        }

        val expectedHex = UpdateChecksum.parseSha256Sums(sumsContent, fileName)
        val actualHex = try {
            FileInputStream(partFile).use { UpdateChecksum.sha256Hex(it) }
        } catch (_: IOException) {
            cleanupFiles(partFile, targetFile)
            return UpdateDownloadResult.Failed(UpdateDownloadError.STORAGE)
        }
        if (expectedHex == null || !UpdateChecksum.isSha256Match(actualHex, expectedHex)) {
            cleanupFiles(partFile, targetFile)
            return UpdateDownloadResult.Failed(UpdateDownloadError.CHECKSUM_MISMATCH)
        }

        if (!promotePartFile(partFile, targetFile)) {
            cleanupFiles(partFile, targetFile)
            return UpdateDownloadResult.Failed(UpdateDownloadError.STORAGE)
        }
        return UpdateDownloadResult.Success(clean, targetFile)
    }

    fun cleanStaleApks(context: Context, installedVersion: String) {
        val dir = File(context.cacheDir, UPDATES_DIR)
        if (!dir.isDirectory) return
        val files = dir.listFiles() ?: return
        for (file in files) {
            if (!file.isFile) continue
            val name = file.name
            if (name.endsWith(".part")) {
                file.delete()
                continue
            }
            val match = APK_FILE_REGEX.matchEntire(name)
            if (match == null) {
                file.delete()
                continue
            }
            val cachedVersion = UpdateChecksum.normalizeVersion(match.groupValues[1])
            if (cachedVersion == null || UpdateChecksum.isInstalledAtLeast(installedVersion, cachedVersion)) {
                file.delete()
            }
        }
    }

    private fun downloadToPartFile(
        apkUrl: String,
        partFile: File,
        cancelFlag: AtomicBoolean,
        onProgress: (Long, Long) -> Unit,
    ): UpdateDownloadError? {
        var conn: HttpsURLConnection? = null
        return try {
            conn = openHttpsConnection(apkUrl, cancelFlag)
            val code = conn.responseCode
            if (code !in 200..299) {
                return if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    UpdateDownloadError.INVALID_RELEASE
                } else {
                    UpdateDownloadError.NETWORK
                }
            }
            val totalBytes = conn.contentLengthLong
            var downloaded = 0L
            var lastEmitMs = 0L
            onProgress(0L, totalBytes)

            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(BUFFER_BYTES)
                    while (true) {
                        if (cancelFlag.get()) return UpdateDownloadError.NETWORK
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmitMs >= PROGRESS_INTERVAL_MS) {
                            lastEmitMs = now
                            onProgress(downloaded, totalBytes)
                        }
                    }
                    output.flush()
                }
            }
            onProgress(downloaded, totalBytes)
            null
        } catch (_: CancelledException) {
            UpdateDownloadError.NETWORK
        } catch (_: IOException) {
            UpdateDownloadError.NETWORK
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchText(urlString: String, cancelFlag: AtomicBoolean): String {
        var conn: HttpsURLConnection? = null
        try {
            conn = openHttpsConnection(urlString, cancelFlag)
            if (conn.responseCode !in 200..299) {
                throw IOException("HTTP ${conn.responseCode}")
            }
            val out = ByteArrayOutputStream()
            conn.inputStream.use { input ->
                val buffer = ByteArray(4096)
                var total = 0
                while (true) {
                    if (cancelFlag.get()) throw CancelledException()
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_SUMS_BYTES) throw IOException("Checksum file too large")
                    out.write(buffer, 0, read)
                }
            }
            return String(out.toByteArray(), StandardCharsets.UTF_8)
        } finally {
            conn?.disconnect()
        }
    }

    private fun openHttpsConnection(initialUrl: String, cancelFlag: AtomicBoolean): HttpsURLConnection {
        var currentUrl = URL(initialUrl)
        for (redirect in 0..MAX_REDIRECTS) {
            if (cancelFlag.get()) throw CancelledException()
            if (!currentUrl.protocol.equals("https", ignoreCase = true)) {
                throw IOException("Rejected non-HTTPS URL")
            }
            val rawConn = currentUrl.openConnection()
            val conn = rawConn as? HttpsURLConnection
                ?: throw IOException("Expected HttpsURLConnection")
            conn.instanceFollowRedirects = false
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.setRequestProperty("User-Agent", USER_AGENT)

            val code = conn.responseCode
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) throw IOException("Missing redirect Location")
                if (redirect == MAX_REDIRECTS) throw IOException("Too many redirects")
                currentUrl = URL(currentUrl, location)
                continue
            }
            return conn
        }
        throw IOException("Too many redirects")
    }

    private fun promotePartFile(partFile: File, targetFile: File): Boolean {
        if (partFile.renameTo(targetFile)) return true
        if (targetFile.exists() && !targetFile.delete()) return false
        return partFile.renameTo(targetFile)
    }

    private fun cleanupFiles(partFile: File, targetFile: File) {
        partFile.delete()
        targetFile.delete()
    }

    private class CancelledException : IOException()
}
