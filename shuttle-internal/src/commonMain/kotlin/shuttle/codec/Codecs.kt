package shuttle.codec

public val BooleanCodec: Codec<Boolean> = Codec(
    encoder = Encoder(Encoder.Scope::encodeBoolean),
    decoder = Decoder(Decoder.Scope::decodeBoolean)
)

public val ByteCodec: Codec<Byte> = Codec(
    encoder = Encoder(Encoder.Scope::encodeByte),
    decoder = Decoder(Decoder.Scope::decodeByte)
)

public val ShortCodec: Codec<Short> = Codec(
    encoder = Encoder(Encoder.Scope::encodeShort),
    decoder = Decoder(Decoder.Scope::decodeShort)
)

public val IntCodec: Codec<Int> = Codec(
    encoder = Encoder(Encoder.Scope::encodeInt),
    decoder = Decoder(Decoder.Scope::decodeInt)
)

public val LongCodec: Codec<Long> = Codec(
    encoder = Encoder(Encoder.Scope::encodeLong),
    decoder = Decoder(Decoder.Scope::decodeLong)
)

public val FloatCodec: Codec<Float> = Codec(
    encoder = Encoder(Encoder.Scope::encodeFloat),
    decoder = Decoder(Decoder.Scope::decodeFloat)
)

public val DoubleCodec: Codec<Double> = Codec(
    encoder = Encoder(Encoder.Scope::encodeDouble),
    decoder = Decoder(Decoder.Scope::decodeDouble)
)

public val CharCodec: Codec<Char> = Codec(
    encoder = Encoder(Encoder.Scope::encodeChar),
    decoder = Decoder(Decoder.Scope::decodeChar)
)

public val StringCodec: Codec<String> = Codec(
    encoder = Encoder(Encoder.Scope::encodeString),
    decoder = { decodeString()!! }
)

public val NullableStringCodec: Codec<String?> = Codec(
    encoder = Encoder(Encoder.Scope::encodeString),
    decoder = Decoder(Decoder.Scope::decodeString)
)

public val ByteArrayCodec: Codec<ByteArray> = Codec(
    encoder = Encoder(Encoder.Scope::encodeByteArray),
    decoder = Decoder(Decoder.Scope::decodeByteArray)
)