package shuttle.value

import shuttle.codec.BooleanDecoder
import shuttle.codec.BooleanEncoder
import shuttle.codec.ByteArrayDecoder
import shuttle.codec.ByteArrayEncoder
import shuttle.codec.ByteDecoder
import shuttle.codec.ByteEncoder
import shuttle.codec.CharDecoder
import shuttle.codec.CharEncoder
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
import shuttle.codec.encode

public sealed class ValueType<T>(private val id: Byte) : Encoder<T>, Decoder<T> {

    public fun encodeValue(scope: Encoder.Scope, value: Value<T>) {
        encode(scope, value.value)
    }

    public abstract fun decodeValue(scope: Decoder.Scope): Value<T>

    ///////////////////////////////////////////////////////////////////////////
    // Types
    ///////////////////////////////////////////////////////////////////////////

    public object OfBoolean :
        ValueType<Boolean>(0),
        Encoder<Boolean> by BooleanEncoder,
        Decoder<Boolean> by BooleanDecoder {

        override fun decodeValue(scope: Decoder.Scope): Value<Boolean> =
            Value.OfBoolean(scope.decode())

        override fun toString(): String = "Boolean"
    }

    public object OfByte :
        ValueType<Byte>(1),
        Encoder<Byte> by ByteEncoder,
        Decoder<Byte> by ByteDecoder {

        override fun decodeValue(scope: Decoder.Scope): Value<Byte> =
            Value.OfByte(scope.decode())

        override fun toString(): String = "Byte"
    }

    public object OfShort :
        ValueType<Short>(2),
        Encoder<Short> by ShortEncoder,
        Decoder<Short> by ShortDecoder {

        override fun decodeValue(scope: Decoder.Scope): Value<Short> =
            Value.OfShort(scope.decode())

        override fun toString(): String = "Short"
    }

    public object OfInt :
        ValueType<Int>(3),
        Encoder<Int> by IntEncoder,
        Decoder<Int> by IntDecoder {

        override fun decodeValue(scope: Decoder.Scope): Value<Int> =
            Value.OfInt(scope.decode())

        override fun toString(): String = "Int"
    }

    public object OfLong :
        ValueType<Long>(4),
        Encoder<Long> by LongEncoder,
        Decoder<Long> by LongDecoder {

        override fun decodeValue(scope: Decoder.Scope): Value<Long> =
            Value.OfLong(scope.decode())

        override fun toString(): String = "Long"
    }

    public object OfFloat :
        ValueType<Float>(5),
        Encoder<Float> by FloatEncoder,
        Decoder<Float> by FloatDecoder {

        override fun decodeValue(scope: Decoder.Scope): Value<Float> =
            Value.OfFloat(scope.decode())

        override fun toString(): String = "Float"
    }

    public object OfDouble :
        ValueType<Double>(6),
        Encoder<Double> by DoubleEncoder,
        Decoder<Double> by DoubleDecoder {

        override fun decodeValue(scope: Decoder.Scope): Value<Double> =
            Value.OfDouble(scope.decode())

        override fun toString(): String = "Double"
    }

    public object OfChar :
        ValueType<Char>(6),
        Encoder<Char> by CharEncoder,
        Decoder<Char> by CharDecoder {

        override fun decodeValue(scope: Decoder.Scope): Value<Char> =
            Value.OfChar(scope.decode())

        override fun toString(): String = "Char"
    }

    public object OfString :
        ValueType<String>(8),
        Encoder<String> by StringEncoder,
        Decoder<String> by StringDecoder {

        override fun decodeValue(scope: Decoder.Scope): Value<String> =
            Value.OfString(scope.decode())

        override fun toString(): String = "String"
    }

    public object OfNullableString :
        ValueType<String?>(9),
        Encoder<String?> by NullableStringEncoder,
        Decoder<String?> by NullableStringDecoder {

        override fun decodeValue(scope: Decoder.Scope): Value<String?> =
            Value.OfNullableString(scope.decode())

        override fun toString(): String = "String?"
    }

    public object OfByteArray :
        ValueType<ByteArray>(7),
        Encoder<ByteArray> by ByteArrayEncoder,
        Decoder<ByteArray> by ByteArrayDecoder {

        override fun decodeValue(scope: Decoder.Scope): Value<ByteArray> =
            Value.OfByteArray(scope.decode())

        override fun toString(): String = "ByteArray"
    }

    public companion object Codec : Encoder<ValueType<*>>, Decoder<ValueType<*>> {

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

        override fun Encoder.Scope.encode(value: ValueType<*>) {
            encodeByte(value.id)
        }

        override fun Decoder.Scope.decode(): ValueType<*> {
            val id = decodeByte()

            return checkNotNull(ValueTypes[id]) {
                "Unknown value type: $id"
            }
        }
    }
}