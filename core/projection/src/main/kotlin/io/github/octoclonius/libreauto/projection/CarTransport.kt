package io.github.octoclonius.libreauto.projection

import java.io.Closeable
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.suspendCancellableCoroutine

internal interface CarTransport : Closeable {
    val input: InputStream
    val output: OutputStream
}

internal suspend fun <T> CarTransport.runCancellable(block: () -> T): T =
    suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { close() }
        continuation.resumeWith(runCatching(block))
    }
