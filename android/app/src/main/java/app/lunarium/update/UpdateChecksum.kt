package app.lunarium.update

import java.io.InputStream
import java.math.BigInteger
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

object UpdateChecksum {
    private const val RELEASES_BASE = "https://github.com/VKunomas/Lunarium/releases/download"
    private val VERSION_PATTERN = Regex("^\\d+(\\.\\d+)*$")
    private val HEX_64_PATTERN = Regex("^[0-9a-fA-F]{64}$")
    private val SHA256_LINE_PATTERN = Regex("^\\s*([0-9a-fA-F]{64})\\s+\\*?(.+?)\\s*$")
    private val HEX_CHARS = "0123456789abcdef".toCharArray()

    fun normalizeVersion(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val clean = if (trimmed.startsWith('v') || trimmed.startsWith('V')) {
            trimmed.substring(1)
        } else {
            trimmed
        }
        return if (VERSION_PATTERN.matches(clean)) clean else null
    }

    fun releaseApkFileName(version: String): String? =
        normalizeVersion(version)?.let { "Lunarium-v$it.apk" }

    fun releaseApkUrl(version: String): String? =
        normalizeVersion(version)?.let { "$RELEASES_BASE/v$it/Lunarium-v$it.apk" }

    fun releaseSha256Url(version: String): String? =
        normalizeVersion(version)?.let { "$RELEASES_BASE/v$it/SHA256SUMS.txt" }

    fun parseSha256Sums(content: String, expectedFileName: String): String? {
        val target = expectedFileName.trim().removePrefix("./")
        if (target.isEmpty()) return null
        for (rawLine in content.lineSequence()) {
            val line = rawLine.trimEnd('\r')
            if (line.isBlank()) continue
            val match = SHA256_LINE_PATTERN.matchEntire(line) ?: continue
            val hex = match.groupValues[1]
            val fileName = match.groupValues[2].trim().removePrefix("./")
            if (fileName == target) {
                return hex.lowercase(Locale.US)
            }
        }
        return null
    }

    fun sha256Hex(stream: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
        return bytesToHex(digest.digest())
    }

    fun isSha256Match(actualHex: String, expectedHex: String): Boolean {
        if (!HEX_64_PATTERN.matches(actualHex) || !HEX_64_PATTERN.matches(expectedHex)) {
            return false
        }
        val actualBytes = actualHex.lowercase(Locale.US).toByteArray(StandardCharsets.US_ASCII)
        val expectedBytes = expectedHex.lowercase(Locale.US).toByteArray(StandardCharsets.US_ASCII)
        return MessageDigest.isEqual(actualBytes, expectedBytes)
    }

    fun compareVersions(a: String, b: String): Int {
        val pa = numericSegments(a)
        val pb = numericSegments(b)
        val count = maxOf(pa.size, pb.size)
        for (i in 0 until count) {
            val va = if (i < pa.size) pa[i] else BigInteger.ZERO
            val vb = if (i < pb.size) pb[i] else BigInteger.ZERO
            val cmp = va.compareTo(vb)
            if (cmp != 0) return cmp
        }
        return 0
    }

    fun isInstalledAtLeast(installed: String, cached: String): Boolean {
        val cleanInstalled = normalizeVersion(installed) ?: return false
        val cleanCached = normalizeVersion(cached) ?: return false
        return compareVersions(cleanInstalled, cleanCached) >= 0
    }

    private fun numericSegments(raw: String): List<BigInteger> {
        val cleaned = raw.trim().let {
            if (it.startsWith('v') || it.startsWith('V')) it.substring(1) else it
        }
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split(Regex("[^0-9]+"))
            .filter { it.isNotEmpty() }
            .map { BigInteger(it) }
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val chars = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            chars[i * 2] = HEX_CHARS[v ushr 4]
            chars[i * 2 + 1] = HEX_CHARS[v and 0x0F]
        }
        return String(chars)
    }
}
