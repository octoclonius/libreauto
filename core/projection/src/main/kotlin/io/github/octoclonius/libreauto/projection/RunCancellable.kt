package io.github.octoclonius.libreauto.projection

import kotlinx.coroutines.suspendCancellableCoroutine

internal suspend fun <T> runCancellable(cancel: () -> Unit, block: () -> T): T =
    suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancel() }
        continuation.resumeWith(runCatching(block))
    }
