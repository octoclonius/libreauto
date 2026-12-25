package io.github.octoclonius.libreauto.privileged

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TeardownTest {

    @Test
    fun everyStepRunsWhenAnEarlierOneFails() {
        val ran = mutableListOf<String>()
        val failed = mutableListOf<String>()
        closeAll({ action, _ -> failed += action }) {
            step("first") { ran += "first" }
            step("second") { throw IllegalStateException("second") }
            step("third") { ran += "third" }
        }
        assertEquals(listOf("first", "third"), ran)
        assertEquals(listOf("second"), failed)
    }

    @Test
    fun aCloserClosesOnceInReverseOrder() {
        val closed = mutableListOf<String>()
        val closer = Closer("test")
        closer.register("first") { closed += "first" }
        closer.register("second") { closed += "second" }
        closer.close()
        closer.close()
        assertEquals(listOf("second", "first"), closed)
    }
}
