package io.github.octoclonius.libreauto.teardown

fun Throwable.containedFailure(): Throwable =
    when (this) {
        is Exception,
        is LinkageError -> this
        else -> throw this
    }
