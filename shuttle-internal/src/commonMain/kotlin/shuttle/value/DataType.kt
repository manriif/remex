package shuttle.value

import shuttle.codec.BooleanDecoder
import shuttle.codec.BooleanEncoder
import shuttle.codec.ByteArrayDecoder
import shuttle.codec.ByteArrayEncoder
import shuttle.codec.ByteDecoder
import shuttle.codec.ByteEncoder
import shuttle.codec.Decoder
import shuttle.codec.DoubleDecoder
import shuttle.codec.DoubleEncoder
import shuttle.codec.Encoder
import shuttle.codec.FloatDecoder
import shuttle.codec.FloatEncoder
import shuttle.codec.IntDecoder
import shuttle.codec.IntEncoder
import shuttle.codec.LongDecoder
import shuttle.codec.LongEncoder
import shuttle.codec.NullableStringDecoder
import shuttle.codec.NullableStringEncoder
import shuttle.codec.ShortDecoder
import shuttle.codec.ShortEncoder
import shuttle.codec.StringDecoder
import shuttle.codec.StringEncoder

public sealed class DataType<T>(public val id: Byte) : Encoder<T>, Decoder<T> {

    public data object OfBoolean :
        DataType<Boolean>(0),
        Encoder<Boolean> by BooleanEncoder,
        Decoder<Boolean> by BooleanDecoder

    public data object OfByte :
        DataType<Byte>(1),
        Encoder<Byte> by ByteEncoder,
        Decoder<Byte> by ByteDecoder

    public data object OfShort :
        DataType<Short>(2),
        Encoder<Short> by ShortEncoder,
        Decoder<Short> by ShortDecoder

    public data object OfInt :
        DataType<Int>(3),
        Encoder<Int> by IntEncoder,
        Decoder<Int> by IntDecoder

    public data object OfLong :
        DataType<Long>(4),
        Encoder<Long> by LongEncoder,
        Decoder<Long> by LongDecoder

    public data object OfFloat :
        DataType<Float>(5),
        Encoder<Float> by FloatEncoder,
        Decoder<Float> by FloatDecoder

    public data object OfDouble :
        DataType<Double>(6),
        Encoder<Double> by DoubleEncoder,
        Decoder<Double> by DoubleDecoder

    public data object OfByteArray :
        DataType<ByteArray>(7),
        Encoder<ByteArray> by ByteArrayEncoder,
        Decoder<ByteArray> by ByteArrayDecoder

    public data object OfString :
        DataType<String>(8),
        Encoder<String> by StringEncoder,
        Decoder<String> by StringDecoder

    public data object OfNullableString :
        DataType<String?>(9),
        Encoder<String?> by NullableStringEncoder,
        Decoder<String?> by NullableStringDecoder

    public companion object {

        private val DataTypes = listOf(
            OfBoolean,
            OfByte,
            OfShort,
            OfInt,
            OfLong,
            OfFloat,
            OfDouble,
            OfByteArray,
            OfString,
            OfNullableString
        ).associateBy(DataType<*>::id)

        public fun from(id: Byte): DataType<*> = checkNotNull(DataTypes[id]) {
            "Unknown data type: $id"
        }
    }
}