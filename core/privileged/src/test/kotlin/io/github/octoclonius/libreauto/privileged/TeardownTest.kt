package io.github.octoclonius.libreauto.privileged

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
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

    @Test
    fun whatWasMadeIsUndoneWhenALaterPartFails() {
        val closed = mutableListOf<String>()
        assertThrows(IllegalStateException::class.java) {
            closingOnFailure("test") { closer ->
                closer.register("first") { closed += "first" }
                closer.register("second") { closed += "second" }
                throw IllegalStateException("third")
            }
        }
        assertEquals(listOf("second", "first"), closed)
    }

    @Test
    fun nothingIsUndoneWhenAllPartsAreMade() {
        val closed = mutableListOf<String>()
        val closer =
            closingOnFailure("test") { closer ->
                closer.register("first") { closed += "first" }
                closer
            }
        assertEquals(emptyList<String>(), closed)
        closer.close()
        assertEquals(listOf("first"), closed)
    }
}
