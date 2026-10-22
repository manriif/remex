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
    // Builtins
    ///////////////////////////////////////////////////////////////////////////

    public sealed class Builtin<T : Any>(id: Byte) : NonNullable<T>(id) {

        public abstract override fun decodeValue(scope: Decoder.Scope): Value.Builtin<T>

        public abstract override fun toValue(value: T): Value.Builtin<T>
    }

    public object OfBoolean :
        Builtin<Boolean>(BOOLEAN_ID),
        Codec<Boolean> by BooleanCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfBoolean =
            Value.OfBoolean(scope.decode())

        override fun toValue(value: Boolean): Value.OfBoolean =
            Value.OfBoolean(value)

        override fun toString(): String = "Boolean"
    }

    public object OfByte :
        Builtin<Byte>(BYTE_ID),
        Codec<Byte> by ByteCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfByte =
            Value.OfByte(scope.decode())

        override fun toValue(value: Byte): Value.OfByte =
            Value.OfByte(value)

        override fun toString(): String = "Byte"
    }

    public object OfShort :
        Builtin<Short>(SHORT_ID),
        Codec<Short> by ShortCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfShort =
            Value.OfShort(scope.decode())

        override fun toValue(value: Short): Value.OfShort =
            Value.OfShort(value)

        override fun toString(): String = "Short"
    }

    public object OfInt :
        Builtin<Int>(INT_ID),
        Codec<Int> by IntCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfInt =
            Value.OfInt(scope.decode())

        override fun toValue(value: Int): Value.OfInt =
            Value.OfInt(value)

        override fun toString(): String = "Int"
    }

    public object OfLong :
        Builtin<Long>(LONG_ID),
        Codec<Long> by LongCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfLong =
            Value.OfLong(scope.decode())

        override fun toValue(value: Long): Value.OfLong =
            Value.OfLong(value)

        override fun toString(): String = "Long"
    }

    public object OfFloat :
        Builtin<Float>(FLOAT_ID),
        Codec<Float> by FloatCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfFloat =
            Value.OfFloat(scope.decode())

        override fun toValue(value: Float): Value.OfFloat =
            Value.OfFloat(value)

        override fun toString(): String = "Float"
    }

    public object OfDouble :
        Builtin<Double>(DOUBLE_ID),
        Codec<Double> by DoubleCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfDouble =
            Value.OfDouble(scope.decode())

        override fun toValue(value: Double): Value.OfDouble =
            Value.OfDouble(value)

        override fun toString(): String = "Double"
    }

    public object OfChar :
        Builtin<Char>(CHAR_ID),
        Codec<Char> by CharCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfChar =
            Value.OfChar(scope.decode())

        override fun toValue(value: Char): Value.OfChar =
            Value.OfChar(value)

        override fun toString(): String = "Char"
    }

    public object OfString :
        Builtin<String>(STRING_ID),
        Codec<String> by StringCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfString =
            Value.OfString(scope.decode())

        override fun toValue(value: String): Value.OfString =
            Value.OfString(value)

        override fun toString(): String = "String"
    }

    public object OfByteArray :
        Builtin<ByteArray>(BYTEARRAY_ID),
        Codec<ByteArray> by ByteArrayCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfByteArray =
            Value.OfByteArray(scope.decode())

        override fun toValue(value: ByteArray): Value.OfByteArray =
            Value.OfByteArray(value)

        override fun toString(): String = "ByteArray"
    }

    ///////////////////////////////////////////////////////////////////////////
    // Handles
    ///////////////////////////////////////////////////////////////////////////

    public sealed class Handle(id: Byte) :
        NonNullable<Int>(id),
        Codec<Int> by IntCodec {

        override fun decodeValue(scope: Decoder.Scope): Value.OfInt =
            Value.OfInt(scope.decode())

        override fun toValue(value: Int): Value.OfInt =
            Value.OfInt(value)
    }

    public object OfThrowable : Handle(THROWABLE_ID) {

        override fun toString(): String = "Throwable"
    }

    public object OfFlow : Handle(FLOW_ID) {

        override fun toString(): String = "Flow"
    }

    public object OfFlowCollector : Handle(FLOW_COLLECTOR_ID) {

        override fun toString(): String = "FlowCollector"
    }

    public object OfMutex : Handle(MUTEX_ID) {

        override fun toString(): String = "Mutex"
    }

    public sealed class JobHandle(id: Byte): Handle(id)

    public object OfJob : JobHandle(JOB_ID) {

        override fun toString(): String = "Job"
    }

    public object OfDeferred : JobHandle(DEFERRED_ID) {

        override fun toString(): String = "Deferred"
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nullable
    ///////////////////////////////////////////////////////////////////////////

    public sealed class NonNullable<T: Any>(id: Byte): ValueType<T>(id)

    public class OfNullable<T : Any> internal constructor(public val inner: NonNullable<T>) :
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

        private const val BOOLEAN_ID: Byte = 0
        private const val BYTE_ID: Byte = 1
        private const val SHORT_ID: Byte = 2
        private const val INT_ID: Byte = 3
        private const val LONG_ID: Byte = 4
        private const val FLOAT_ID: Byte = 5
        private const val DOUBLE_ID: Byte = 6
        private const val CHAR_ID: Byte = 7
        private const val STRING_ID: Byte = 8
        private const val BYTEARRAY_ID: Byte = 9
        private const val THROWABLE_ID: Byte = 10
        private const val FLOW_ID: Byte = 11
        private const val MUTEX_ID: Byte = 12
        private const val JOB_ID: Byte = 13
        private const val DEFERRED_ID: Byte = 14
        private const val FLOW_COLLECTOR_ID: Byte = 15

        // Lazy, because the type objects are still being initialized while this companion is.
        private val BuiltinTypes: Map<Byte, Builtin<*>> by lazy {
            listOf(
                OfBoolean,
                OfByte,
                OfShort,
                OfInt,
                OfLong,
                OfFloat,
                OfDouble,
                OfChar,
                OfString,
                OfByteArray,
            ).associateBy(ValueType<*>::id)
        }

        private val ValueTypes: Map<Byte, NonNullable<*>> by lazy {
            BuiltinTypes + listOf(
                OfThrowable,
                OfFlow,
                OfFlowCollector,
                OfMutex,
                OfJob,
                OfDeferred
            ).associateBy(ValueType<*>::id)
        }

        public val BuiltinCodec: Codec<Builtin<*>> = Codec(
            encoder = { value ->
                encodeByte(value.id)
            },
            decoder = {
                val id = decodeByte()

                checkNotNull(BuiltinTypes[id]) {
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

        public fun <T : Any> nullable(inner: Builtin<T>): ValueType<T?> = OfNullable(inner)
    }
}