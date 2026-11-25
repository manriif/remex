package shuttle.internal.codec

import shuttle.transport.Reader

/**
 * Decodes a [T].
 */
public fun interface Decoder<T> {

    /**
     * Constructs and returns a new [T].
     */
    public fun Reader.decode(): T
}

context(reader: Reader)
public fun <T> Decoder<T>.decode(): T = reader.decode()

public fun <T> Decoder<T>.decode(reader: Reader): T = reader.decode()
