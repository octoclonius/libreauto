package io.github.octoclonius.libreauto.telecom

import java.util.concurrent.TimeUnit

fun callDurationSeconds(connectTimeMillis: Long, nowMillis: Long): Long =
    if (connectTimeMillis <= 0) 0
    else TimeUnit.MILLISECONDS.toSeconds((nowMillis - connectTimeMillis).coerceAtLeast(0))
