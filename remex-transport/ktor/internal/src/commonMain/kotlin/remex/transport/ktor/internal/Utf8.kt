package remex.transport.ktor.internal

/**
 * Returns the string of the UTF-8 bytes from [start] to [end]. A malformed sequence becomes the
 * replacement char.
 */
internal expect fun ByteArray.utf8(start: Int, end: Int): String

/**
 * The length from which the encoder of the platform writes a string faster than the pass of the
 * sink, which writes an ASCII string char by char.
 */
internal expect val ENCODED_LENGTH: Int

/**
 * Writes [value] as a sink writes a string, its size then its UTF-8 bytes, with the encoder of
 * the platform.
 */
internal expect fun FrameSink.writeEncoded(value: String)
