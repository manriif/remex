package shuttle.codec

internal class DefaultCodec<T>(
    encoder: Encoder<T>,
    decoder: Decoder<T>
) : Codec<T>,
    Encoder<T> by encoder,
    Decoder<T> by decoder