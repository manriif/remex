package remex.internal.codec

import remex.transport.Reader

/**
 * Decodes a [T].
 */
public fun interface Decoder<T> {

    /**
     * Constructs and returns a new [T].
     */
    public fun Reader.decode(): T
}

/**
 * Decodes a value from the reader of the context.
 */
context(reader: Reader)
public fun <T> Decoder<T>.decode(): T = reader.decode()

/**
 * Decodes a value from [reader].
 */
public fun <T> Decoder<T>.decode(reader: Reader): T = reader.decode()
