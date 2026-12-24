package io.github.octoclonius.libreauto.privileged

internal fun Throwable.containedFailure(): Throwable =
    when (this) {
        is Exception,
        is LinkageError -> this
        else -> throw this
    }
