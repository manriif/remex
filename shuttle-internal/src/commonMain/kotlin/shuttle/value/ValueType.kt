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

public sealed class ValueType<T>(public val id: Byte) : Encoder<T>, Decoder<T> {

    public abstract fun toValue(value: T): Value<T>

    public object OfBoolean :
        ValueType<Boolean>(0),
        Encoder<Boolean> by BooleanEncoder,
        Decoder<Boolean> by BooleanDecoder {

        override fun toValue(value: Boolean): Value<Boolean> = Value.OfBoolean(value)

        override fun toString(): String = "Boolean"
    }

    public object OfByte :
        ValueType<Byte>(1),
        Encoder<Byte> by ByteEncoder,
        Decoder<Byte> by ByteDecoder {

        override fun toValue(value: Byte): Value<Byte> = Value.OfByte(value)

        override fun toString(): String = "Byte"
    }

    public object OfShort :
        ValueType<Short>(2),
        Encoder<Short> by ShortEncoder,
        Decoder<Short> by ShortDecoder {

        override fun toValue(value: Short): Value<Short> = Value.OfShort(value)

        override fun toString(): String = "Short"
    }

    public object OfInt :
        ValueType<Int>(3),
        Encoder<Int> by IntEncoder,
        Decoder<Int> by IntDecoder {

        override fun toValue(value: Int): Value<Int> = Value.OfInt(value)

        override fun toString(): String = "Int"
    }

    public object OfLong :
        ValueType<Long>(4),
        Encoder<Long> by LongEncoder,
        Decoder<Long> by LongDecoder {

        override fun toValue(value: Long): Value<Long> = Value.OfLong(value)

        override fun toString(): String = "Long"
    }

    public object OfFloat :
        ValueType<Float>(5),
        Encoder<Float> by FloatEncoder,
        Decoder<Float> by FloatDecoder {

        override fun toValue(value: Float): Value<Float> = Value.OfFloat(value)

        override fun toString(): String = "Float"
    }

    public object OfDouble :
        ValueType<Double>(6),
        Encoder<Double> by DoubleEncoder,
        Decoder<Double> by DoubleDecoder {

        override fun toValue(value: Double): Value<Double> = Value.OfDouble(value)

        override fun toString(): String = "Double"
    }

    public object OfByteArray :
        ValueType<ByteArray>(7),
        Encoder<ByteArray> by ByteArrayEncoder,
        Decoder<ByteArray> by ByteArrayDecoder {

        override fun toValue(value: ByteArray): Value<ByteArray> = Value.OfByteArray(value)

        override fun toString(): String = "ByteArray"
    }

    public object OfString :
        ValueType<String>(8),
        Encoder<String> by StringEncoder,
        Decoder<String> by StringDecoder {

        override fun toValue(value: String): Value<String> = Value.OfString(value)

        override fun toString(): String = "String"
    }

    public object OfNullableString :
        ValueType<String?>(9),
        Encoder<String?> by NullableStringEncoder,
        Decoder<String?> by NullableStringDecoder {

        override fun toValue(value: String?): Value<String?> = Value.OfNullableString(value)

        override fun toString(): String = "String?"
    }

    public companion object {

        private val ValueTypes = listOf(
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
        ).associateBy(ValueType<*>::id)

        public fun from(id: Byte): ValueType<*> = checkNotNull(ValueTypes[id]) {
            "Unknown data type: $id"
        }
    }
}