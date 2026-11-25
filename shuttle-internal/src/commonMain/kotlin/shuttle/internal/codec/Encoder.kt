package shuttle.internal.codec

import shuttle.transport.Writer

/**
 * Encodes a [T].
 */
public fun interface Encoder<T> {

    /**
     * Encodes the given [value].
     */
    public fun Writer.encode(value: T)
}

context(writer: Writer)
public fun <T> Encoder<T>.encode(value: T): Unit = writer.encode(value)

public fun <T> Encoder<T>.encode(writer: Writer, value: T): Unit = writer.encode(value)
