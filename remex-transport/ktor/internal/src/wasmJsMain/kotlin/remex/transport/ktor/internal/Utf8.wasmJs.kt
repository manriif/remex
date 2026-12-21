package remex.transport.ktor.internal

/**
 * The standard library builds a string char by char through a builder. An ASCII string, a char
 * per byte, is made from its chars at once.
 */
internal actual fun ByteArray.utf8(start: Int, end: Int): String {
    val chars = CharArray(end - start)

    for (index in start until end) {
        val byte = this[index].toInt()

        if (byte < 0) {
            return decodeToString(start, end)
        }

        chars[index - start] = Char(byte)
    }

    return chars.concatToString()
}

// The standard library encodes char by char too, into an array of its own, so the pass of the
// sink writes any ASCII string.
internal actual const val ENCODED_LENGTH: Int = Int.MAX_VALUE

// A string is laid out like the byte array of its UTF-8 bytes.
internal actual fun FrameSink.writeEncoded(value: String) =
    writeByteArray(value.encodeToByteArray())
