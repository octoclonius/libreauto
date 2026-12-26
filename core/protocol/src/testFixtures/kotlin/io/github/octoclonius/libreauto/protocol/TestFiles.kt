package io.github.octoclonius.libreauto.protocol

private object TestFiles

fun testFile(name: String): ByteArray =
    checkNotNull(TestFiles::class.java.getResourceAsStream(name)) { name }.use { it.readBytes() }
