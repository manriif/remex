package remex.transport.ktor.internal

internal actual fun ByteArray.utf8(start: Int, end: Int): String = decodeToString(start, end)

internal actual const val ENCODED_LENGTH: Int = 16

// A string is laid out like the byte array of its UTF-8 bytes.
internal actual fun FrameSink.writeEncoded(value: String) =
    writeByteArray(value.encodeToByteArray())
