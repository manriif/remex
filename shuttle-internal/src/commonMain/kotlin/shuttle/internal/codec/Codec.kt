package shuttle.internal.codec

import shuttle.transport.Reader
import shuttle.transport.Writer

public interface Codec<T> : Encoder<T>, Decoder<T>

///////////////////////////////////////////////////////////////////////////
// Encoding
///////////////////////////////////////////////////////////////////////////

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

///////////////////////////////////////////////////////////////////////////
// Decoding
///////////////////////////////////////////////////////////////////////////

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
