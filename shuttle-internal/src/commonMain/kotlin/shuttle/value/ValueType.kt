package shuttle.value

import shuttle.codec.BooleanCodec
import shuttle.codec.ByteArrayCodec
import shuttle.codec.ByteCodec
import shuttle.codec.CharCodec
import shuttle.codec.Codec
import shuttle.codec.Decoder
import shuttle.codec.DoubleCodec
import shuttle.codec.Encoder
import shuttle.codec.FloatCodec
import shuttle.codec.IntCodec
import shuttle.codec.LongCodec
import shuttle.codec.NullableStringCodec
import shuttle.codec.ShortCodec
import shuttle.codec.StringCodec
import shuttle.codec.encode

public sealed class ValueType<T>(private val id: Byte) : Codec<T> {

    public fun encodeValue(scope: Encoder.Scope, value: Value<T>) {
        encode(scope, value.value)
    }

    public abstract fun decodeValue(scope: Decoder.Scope): Value<T>

    public abstract fun toValue(value: T): Value<T>

    ///////////////////////////////////////////////////////////////////////////
    // Types
    ///////////////////////////////////////////////////////////////////////////

    public object OfBoolean : ValueType<Boolean>(0), Codec<Boolean> by BooleanCodec {

        override fun decodeValue(scope: Decoder.Scope): Value<Boolean> =
            Value.OfBoolean(scope.decode())

        override fun toValue(value: Boolean): Value<Boolean> = 
            Value.OfBoolean(value)

        override fun toString(): String = "Boolean"
    }

    public object OfByte : ValueType<Byte>(1), Codec<Byte> by ByteCodec {

        override fun decodeValue(scope: Decoder.Scope): Value<Byte> =
            Value.OfByte(scope.decode())

        override fun toValue(value: Byte): Value<Byte> = 
            Value.OfByte(value)

        override fun toString(): String = "Byte"
    }

    public object OfShort : ValueType<Short>(2), Codec<Short> by ShortCodec {

        override fun decodeValue(scope: Decoder.Scope): Value<Short> =
            Value.OfShort(scope.decode())

        override fun toValue(value: Short): Value<Short> = 
            Value.OfShort(value)

        override fun toString(): String = "Short"
    }

    public object OfInt : ValueType<Int>(3), Codec<Int> by IntCodec {

        override fun decodeValue(scope: Decoder.Scope): Value<Int> =
            Value.OfInt(scope.decode())

        override fun toValue(value: Int): Value<Int> =
            Value.OfInt(value)

        override fun toString(): String = "Int"
    }

    public object OfLong : ValueType<Long>(4), Codec<Long> by LongCodec {

        override fun decodeValue(scope: Decoder.Scope): Value<Long> =
            Value.OfLong(scope.decode())

        override fun toValue(value: Long): Value<Long> =
            Value.OfLong(value)

        override fun toString(): String = "Long"
    }

    public object OfFloat : ValueType<Float>(5), Codec<Float> by FloatCodec {

        override fun decodeValue(scope: Decoder.Scope): Value<Float> =
            Value.OfFloat(scope.decode())

        override fun toValue(value: Float): Value<Float> =
            Value.OfFloat(value)

        override fun toString(): String = "Float"
    }

    public object OfDouble : ValueType<Double>(6), Codec<Double> by DoubleCodec {

        override fun decodeValue(scope: Decoder.Scope): Value<Double> =
            Value.OfDouble(scope.decode())

        override fun toValue(value: Double): Value<Double> =
            Value.OfDouble(value)

        override fun toString(): String = "Double"
    }

    public object OfChar : ValueType<Char>(7), Codec<Char> by CharCodec {

        override fun decodeValue(scope: Decoder.Scope): Value<Char> =
            Value.OfChar(scope.decode())

        override fun toValue(value: Char): Value<Char> =
            Value.OfChar(value)

        override fun toString(): String = "Char"
    }

    public object OfString : ValueType<String>(8), Codec<String> by StringCodec {

        override fun decodeValue(scope: Decoder.Scope): Value<String> =
            Value.OfString(scope.decode())

        override fun toValue(value: String): Value<String> =
            Value.OfString(value)

        override fun toString(): String = "String"
    }

    public object OfNullableString : ValueType<String?>(9), Codec<String?> by NullableStringCodec {

        override fun decodeValue(scope: Decoder.Scope): Value<String?> =
            Value.OfNullableString(scope.decode())

        override fun toValue(value: String?): Value<String?> =
            Value.OfNullableString(value)

        override fun toString(): String = "String?"
    }

    public object OfByteArray : ValueType<ByteArray>(10), Codec<ByteArray> by ByteArrayCodec {

        override fun decodeValue(scope: Decoder.Scope): Value<ByteArray> =
            Value.OfByteArray(scope.decode())

        override fun toValue(value: ByteArray): Value<ByteArray> =
            Value.OfByteArray(value)

        override fun toString(): String = "ByteArray"
    }

    public companion object : Codec<ValueType<*>> {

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