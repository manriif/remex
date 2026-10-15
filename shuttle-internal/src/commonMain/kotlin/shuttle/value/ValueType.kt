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
import shuttle.codec.ShortCodec
import shuttle.codec.StringCodec
import shuttle.codec.decode
import shuttle.codec.encode

public sealed class ValueType<T>(internal val id: Byte) : Codec<T> {

    public fun encodeValue(scope: Encoder.Scope, value: Value<T>) {
        encode(scope, value.value)
    }

    public abstract fun decodeValue(scope: Decoder.Scope): Value<T>

    public abstract fun toValue(value: T): Value<T>

    ///////////////////////////////////////////////////////////////////////////
    // Primitives
    ///////////////////////////////////////////////////////////////////////////

    public sealed class Primitive<T: Any>(id: Byte) : ValueType<T>(id) {

        public abstract override fun decodeValue(scope: Decoder.Scope): Value.Primitive<T>

        public abstract override fun toValue(value: T): Value.Primitive<T>
    }

    public object OfBoolean : Primitive<Boolean>(0), Codec<Boolean> by BooleanCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfBoolean =
            Value.OfBoolean(scope.decode())

        override fun toValue(value: Boolean): Value.OfBoolean =
            Value.OfBoolean(value)

        override fun toString(): String = "Boolean"
    }

    public object OfByte : Primitive<Byte>(1), Codec<Byte> by ByteCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfByte =
            Value.OfByte(scope.decode())

        override fun toValue(value: Byte): Value.OfByte =
            Value.OfByte(value)

        override fun toString(): String = "Byte"
    }

    public object OfShort : Primitive<Short>(2), Codec<Short> by ShortCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfShort =
            Value.OfShort(scope.decode())

        override fun toValue(value: Short): Value.OfShort =
            Value.OfShort(value)

        override fun toString(): String = "Short"
    }

    public object OfInt : Primitive<Int>(3), Codec<Int> by IntCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfInt =
            Value.OfInt(scope.decode())

        override fun toValue(value: Int): Value.OfInt =
            Value.OfInt(value)

        override fun toString(): String = "Int"
    }

    public object OfLong : Primitive<Long>(4), Codec<Long> by LongCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfLong =
            Value.OfLong(scope.decode())

        override fun toValue(value: Long): Value.OfLong =
            Value.OfLong(value)

        override fun toString(): String = "Long"
    }

    public object OfFloat : Primitive<Float>(5), Codec<Float> by FloatCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfFloat =
            Value.OfFloat(scope.decode())

        override fun toValue(value: Float): Value.OfFloat =
            Value.OfFloat(value)

        override fun toString(): String = "Float"
    }

    public object OfDouble : Primitive<Double>(6), Codec<Double> by DoubleCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfDouble =
            Value.OfDouble(scope.decode())

        override fun toValue(value: Double): Value.OfDouble =
            Value.OfDouble(value)

        override fun toString(): String = "Double"
    }

    public object OfChar : Primitive<Char>(7), Codec<Char> by CharCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfChar =
            Value.OfChar(scope.decode())

        override fun toValue(value: Char): Value.OfChar =
            Value.OfChar(value)

        override fun toString(): String = "Char"
    }

    public object OfString : Primitive<String>(8), Codec<String> by StringCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfString =
            Value.OfString(scope.decode())

        override fun toValue(value: String): Value.OfString =
            Value.OfString(value)

        override fun toString(): String = "String"
    }

    public object OfByteArray : Primitive<ByteArray>(10), Codec<ByteArray> by ByteArrayCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfByteArray =
            Value.OfByteArray(scope.decode())

        override fun toValue(value: ByteArray): Value.OfByteArray =
            Value.OfByteArray(value)

        override fun toString(): String = "ByteArray"
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nullable
    ///////////////////////////////////////////////////////////////////////////

    public class OfNullable<T : Any> internal constructor(public val inner: Primitive<T>) :
        ValueType<T?>((inner.id.toInt() or NULLABLE_FLAG).toByte()) {

        override fun Encoder.Scope.encode(value: T?) {
            encodeBoolean(value != null)

            if (value != null) {
                inner.encode(this, value)
            }
        }

        override fun Decoder.Scope.decode(): T? =
            if (decodeBoolean()) inner.decode(this) else null

        override fun decodeValue(scope: Decoder.Scope): Value.OfNullable<T> =
            Value.OfNullable(if (scope.decodeBoolean()) inner.decodeValue(scope) else null, this)

        override fun toValue(value: T?): Value.OfNullable<T> =
            Value.OfNullable(value?.let(inner::toValue), this)

        override fun equals(other: Any?): Boolean = other is OfNullable<*> && other.inner == inner

        override fun hashCode(): Int = inner.hashCode() + 1

        override fun toString(): String = "$inner?"
    }

    ///////////////////////////////////////////////////////////////////////////
    // Codec
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        // The high bit of a type id marks a nullable type, so nullable types cannot be nested.
        private const val NULLABLE_FLAG = 0x80

        private val ValueTypes = listOf(
            OfBoolean,
            OfByte,
            OfShort,
            OfInt,
            OfLong,
            OfFloat,
            OfDouble,
            OfChar,
            OfString,
            OfByteArray
        ).associateBy(ValueType<*>::id)

        public val PrimitiveCodec: Codec<Primitive<*>> = Codec(
            encoder = { value ->
                encodeByte(value.id)
            },
            decoder = {
                val id = decodeByte()

                checkNotNull(ValueTypes[id]) {
                    "Unknown value type: $id"
                }
            }
        )

        public val Codec: Codec<ValueType<*>> = Codec(
            encoder = { value ->
                encodeByte(value.id)
            },
            decoder = {
                val id = decodeByte()
                val innerId = (id.toInt() and NULLABLE_FLAG.inv()).toByte()

                val inner = checkNotNull(ValueTypes[innerId]) {
                    "Unknown value type: $id"
                }

                if (id == innerId) inner else OfNullable(inner)
            }
        )

        public fun <T : Any> nullable(inner: Primitive<T>): ValueType<T?> = OfNullable(inner)
    }
}