package app.lunarium.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

class UpdateChecksumTest {
    @Test
    fun normalizeVersionAcceptsValidFormsAndRejectsTraversal() {
        assertEquals("1.0.2", UpdateChecksum.normalizeVersion("1.0.2"))
        assertEquals("1.0.2", UpdateChecksum.normalizeVersion("v1.0.2"))
        assertEquals("1.0.2", UpdateChecksum.normalizeVersion("  V1.0.2  "))
        assertEquals("2.10.0", UpdateChecksum.normalizeVersion("v2.10.0"))
        assertEquals("3", UpdateChecksum.normalizeVersion("3"))

        assertNull(UpdateChecksum.normalizeVersion(""))
        assertNull(UpdateChecksum.normalizeVersion("   "))
        assertNull(UpdateChecksum.normalizeVersion("v"))
        assertNull(UpdateChecksum.normalizeVersion("vv1.0.2"))
        assertNull(UpdateChecksum.normalizeVersion("1.0.2-beta"))
        assertNull(UpdateChecksum.normalizeVersion("../1.0.2"))
        assertNull(UpdateChecksum.normalizeVersion("1.0.2/evil"))
        assertNull(UpdateChecksum.normalizeVersion("1..2"))
        assertNull(UpdateChecksum.normalizeVersion(".1.2"))
        assertNull(UpdateChecksum.normalizeVersion("1.2."))
    }

    @Test
    fun releaseFileNameAndUrlsMatchReleaseConvention() {
        assertEquals("Lunarium-v1.0.2.apk", UpdateChecksum.releaseApkFileName("v1.0.2"))
        assertEquals(
            "https://github.com/VKunomas/Lunarium/releases/download/v1.0.2/Lunarium-v1.0.2.apk",
            UpdateChecksum.releaseApkUrl("1.0.2"),
        )
        assertEquals(
            "https://github.com/VKunomas/Lunarium/releases/download/v1.0.2/SHA256SUMS.txt",
            UpdateChecksum.releaseSha256Url("v1.0.2"),
        )
        assertNull(UpdateChecksum.releaseApkFileName("../bad"))
        assertNull(UpdateChecksum.releaseApkUrl("../bad"))
        assertNull(UpdateChecksum.releaseSha256Url("../bad"))
    }

    @Test
    fun parseSha256SumsHandlesStandardFormatsAndRejectsInvalid() {
        val hashA = "A".repeat(64)
        val hashB = "0123456789abcdef".repeat(4)
        val content = """
            $hashA  Lunarium-v1.0.1.apk
            $hashB *./Lunarium-v1.0.2.apk
        """.trimIndent().replace("\n", "\r\n")

        assertEquals(hashA.lowercase(), UpdateChecksum.parseSha256Sums(content, "Lunarium-v1.0.1.apk"))
        assertEquals(hashB, UpdateChecksum.parseSha256Sums(content, "Lunarium-v1.0.2.apk"))
        assertNull(UpdateChecksum.parseSha256Sums(content, "Lunarium-v1.0.3.apk"))
        assertNull(UpdateChecksum.parseSha256Sums(content, ""))

        val shortHashContent = "abcd  Lunarium-v1.0.2.apk"
        assertNull(UpdateChecksum.parseSha256Sums(shortHashContent, "Lunarium-v1.0.2.apk"))

        val singleSpaceContent = "$hashB Lunarium-v1.0.2.apk\n"
        assertEquals(hashB, UpdateChecksum.parseSha256Sums(singleSpaceContent, "Lunarium-v1.0.2.apk"))
    }

    @Test
    fun sha256HexMatchesKnownVectors() {
        val empty = ByteArrayInputStream(ByteArray(0))
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            UpdateChecksum.sha256Hex(empty),
        )

        val abc = ByteArrayInputStream("abc".toByteArray(StandardCharsets.UTF_8))
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            UpdateChecksum.sha256Hex(abc),
        )
    }

    @Test
    fun isSha256MatchIsCaseInsensitiveAndStrictOnFormat() {
        val lower = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        val upper = lower.uppercase()
        val other = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ae"

        assertTrue(UpdateChecksum.isSha256Match(lower, upper))
        assertFalse(UpdateChecksum.isSha256Match(lower, other))
        assertFalse(UpdateChecksum.isSha256Match(lower.drop(1), upper.drop(1)))
        assertFalse(UpdateChecksum.isSha256Match("z".repeat(64), "z".repeat(64)))
    }

    @Test
    fun compareVersionsAndInstalledAtLeastUseNumericSegments() {
        assertTrue(UpdateChecksum.compareVersions("1.10.0", "1.2.0") > 0)
        assertTrue(UpdateChecksum.compareVersions("1.2.0", "1.10.0") < 0)
        assertEquals(0, UpdateChecksum.compareVersions("1.0", "1.0.0"))
        assertEquals(0, UpdateChecksum.compareVersions("v1.0.2", "1.0.2"))

        assertTrue(UpdateChecksum.isInstalledAtLeast("1.0.2", "1.0.2"))
        assertTrue(UpdateChecksum.isInstalledAtLeast("1.0.2", "1.0.1"))
        assertTrue(UpdateChecksum.isInstalledAtLeast("1.10.0", "1.2.0"))
        assertFalse(UpdateChecksum.isInstalledAtLeast("1.0.1", "1.0.2"))
        assertFalse(UpdateChecksum.isInstalledAtLeast("1.2.0", "1.10.0"))
        assertFalse(UpdateChecksum.isInstalledAtLeast("bad", "1.0.1"))
        assertFalse(UpdateChecksum.isInstalledAtLeast("1.0.2", "bad"))
    }
}
