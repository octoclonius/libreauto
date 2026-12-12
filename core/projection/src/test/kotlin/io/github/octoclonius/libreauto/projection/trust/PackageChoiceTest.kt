package io.github.octoclonius.libreauto.projection.trust

import androidx.datastore.core.CorruptionException
import io.github.octoclonius.libreauto.datastore.JsonSerializer
import io.github.octoclonius.libreauto.datastore.read
import io.github.octoclonius.libreauto.datastore.readBack
import kotlinx.serialization.builtins.nullable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class PackageChoiceTest {

    private val serializer = JsonSerializer(PackageChoice.serializer().nullable, null)

    @Test
    fun aSavedChoiceReadsBack() {
        val choice = PackageChoice("com.example.provider", byteArrayOf(1, -2, 3))
        assertEquals(choice, readBack(serializer, choice))
    }

    @Test
    fun aCertificateProviderSavedBeforeReadsAsTheSameChoice() {
        assertEquals(
            PackageChoice("com.example.provider", byteArrayOf(1, -2, 3)),
            read(serializer, """{"packageName":"com.example.provider","signer":[1,-2,3]}"""),
        )
    }

    @Test
    fun noChoiceReadsBackAsNone() {
        assertNull(readBack(serializer, null))
    }

    @Test
    fun anUnreadableChoiceIsCorrupt() {
        assertThrows<CorruptionException> {
            read(serializer, """{"packageName":"com.example.provider"}""")
        }
        assertThrows<CorruptionException> { read(serializer, "not json") }
    }
}
