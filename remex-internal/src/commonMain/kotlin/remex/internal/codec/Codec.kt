package remex.internal.codec

/**
 * Encodes and decodes the values of [T].
 */
public interface Codec<T> : Encoder<T>, Decoder<T>
