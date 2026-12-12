package io.github.octoclonius.libreauto.buildlogic

import org.gradle.api.GradleException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class VersionTest {

    @Test
    fun `the version code combines major, minor, and patch`() {
        assertEquals(AppVersion("0.1.0", 1_000), parseAppVersion("0.1.0"))
        assertEquals(AppVersion("1.2.3", 1_002_003), parseAppVersion("1.2.3"))
        assertEquals(AppVersion("0.999.999", 999_999), parseAppVersion("0.999.999"))
    }

    @Test
    fun `the version code rises with every release`() {
        val versions = listOf("0.1.0", "0.1.1", "0.2.0", "0.10.0", "1.0.0", "1.0.1", "2.0.0")
        val codes = versions.map { parseAppVersion(it).code }
        assertEquals(codes.sorted(), codes)
        assertEquals(codes.size, codes.toSet().size)
    }

    @Test
    fun `the file's trailing newline is ignored`() {
        assertEquals(AppVersion("0.1.0", 1_000), parseAppVersion("0.1.0\n"))
    }

    @Test
    fun `the largest major version still fits in an int`() {
        assertEquals(2_146_999_999, parseAppVersion("2146.999.999").code)
        assertRejected("2147.0.0")
    }

    @Test
    fun `minor and patch versions of a thousand or more are refused`() {
        assertRejected("0.1000.0")
        assertRejected("0.0.1000")
    }

    @Test
    fun `anything but major, minor, and patch is refused`() {
        assertRejected("")
        assertRejected("1")
        assertRejected("1.2")
        assertRejected("1.2.3.4")
        assertRejected("v1.2.3")
        assertRejected("1.2.3-rc.1")
        assertRejected("1.2.3+4")
        assertRejected("1.2.x")
        assertRejected("-1.2.3")
        assertRejected("1. 2.3")
        assertRejected("99999999999.0.0")
    }

    private fun assertRejected(text: String) {
        assertThrows(GradleException::class.java) { parseAppVersion(text) }
    }
}
