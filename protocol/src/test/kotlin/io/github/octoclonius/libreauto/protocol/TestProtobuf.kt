package io.github.octoclonius.libreauto.protocol

fun varint(number: Int, value: Int): ByteArray = varint(number, value.toLong())

fun varint(number: Int, value: Long): ByteArray = tag(number, 0) + rawVarint(value)

fun string(number: Int, value: String): ByteArray = lengthDelimited(number, value.toByteArray())

fun packed(number: Int, vararg values: Int): ByteArray =
    lengthDelimited(
        number,
        values.map { rawVarint(it.toLong()) }.fold(ByteArray(0), ByteArray::plus),
    )

fun message(number: Int, vararg fields: ByteArray): ByteArray =
    lengthDelimited(number, fields.fold(ByteArray(0), ByteArray::plus))

private fun lengthDelimited(number: Int, body: ByteArray): ByteArray =
    tag(number, 2) + rawVarint(body.size.toLong()) + body

private fun tag(number: Int, wireType: Int): ByteArray =
    rawVarint(number.toLong() shl 3 or wireType.toLong())

private fun rawVarint(value: Long): ByteArray {
    val bytes = mutableListOf<Byte>()
    var rest = value
    while (rest and 0x7FL.inv() != 0L) {
        bytes += (rest and 0x7F or 0x80).toByte()
        rest = rest ushr 7
    }
    bytes += rest.toByte()
    return bytes.toByteArray()
}
