package io.github.octoclonius.libreauto.teardown

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class TeardownTest {

    @Test
    fun everyStepRunsWhenAnEarlierOneFails() {
        val ran = mutableListOf<String>()
        val failed = mutableListOf<String>()
        with(Teardown { action, _ -> failed += action }) {
            step("first") { ran += "first" }
            step("second") { throw IllegalStateException("second") }
            step("third") { ran += "third" }
        }
        assertEquals(listOf("first", "third"), ran)
        assertEquals(listOf("second"), failed)
    }

    @Test
    fun theFailureIsReportedWithItsCause() {
        val failure = IllegalArgumentException("broken")
        var reported: Throwable? = null
        Teardown { _, cause -> reported = cause }.step("step") { throw failure }
        assertEquals(failure, reported)
    }

    @Test
    fun aMissingMethodIsAFailedStep() {
        val ran = mutableListOf<String>()
        val failed = mutableListOf<String>()
        with(Teardown { action, _ -> failed += action }) {
            step("first") { throw NoSuchMethodError("first") }
            step("second") { ran += "second" }
        }
        assertEquals(listOf("second"), ran)
        assertEquals(listOf("first"), failed)
    }

    @Test
    fun anyOtherErrorIsThrownOn() {
        assertThrows(OutOfMemoryError::class.java) {
            Teardown { _, _ -> }.step("step") { throw OutOfMemoryError() }
        }
    }
}
