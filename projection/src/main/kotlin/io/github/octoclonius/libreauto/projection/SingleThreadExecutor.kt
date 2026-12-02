package io.github.octoclonius.libreauto.projection

import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

internal fun singleThreadExecutor(name: String): ExecutorService =
    Executors.newSingleThreadExecutor {
        Thread(it, name).apply { isDaemon = true }
    }
