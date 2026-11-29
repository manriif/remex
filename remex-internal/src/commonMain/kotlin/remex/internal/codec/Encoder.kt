package remex.internal.codec

import remex.transport.Writer

/**
 * Encodes a [T].
 */
public fun interface Encoder<T> {

    /**
     * Encodes the given [value].
     */
    public fun Writer.encode(value: T)
}

/**
 * Encodes [value] into the writer of the context.
 */
context(writer: Writer)
public fun <T> Encoder<T>.encode(value: T): Unit = writer.encode(value)

/**
 * Encodes [value] into [writer].
 */
public fun <T> Encoder<T>.encode(writer: Writer, value: T): Unit = writer.encode(value)
