package io.github.octoclonius.libreauto.projection

import java.io.Closeable
import java.io.InputStream
import java.io.OutputStream

internal interface CarTransport : Closeable {
    val input: InputStream
    val output: OutputStream
}
