package shuttle.server.interpreter

import shuttle.internal.value.Value
import shuttle.internal.value.ValueType

// A value the interpreter holds in its locals and on its stack.
// Each kind implements the operations Kotlin defines for it. Anything else is invalid bytecode.
internal sealed class RuntimeValue {

    // The value as its ValueType codec reads and writes it.
    abstract val value: Any?

    ///////////////////////////////////////////////////////////////////////////
    // Kinds
    ///////////////////////////////////////////////////////////////////////////

    open fun asBoolean(): Boolean = mismatch("Boolean")

    open fun asByte(): Byte = mismatch("Byte")

    open fun asShort(): Short = mismatch("Short")

    open fun asInt(): Int = mismatch("Int")

    open fun asLong(): Long = mismatch("Long")

    open fun asFloat(): Float = mismatch("Float")

    open fun asDouble(): Double = mismatch("Double")

    open fun asChar(): Char = mismatch("Char")

    open fun asString(): String = mismatch("String")

    open fun asByteArray(): ByteArray = mismatch("ByteArray")

    open fun asHandle(): Any = mismatch("handle")

    ///////////////////////////////////////////////////////////////////////////
    // Conversions
    ///////////////////////////////////////////////////////////////////////////

    open fun toByte(): Byte = unsupported("toByte")

    open fun toShort(): Short = unsupported("toShort")

    open fun toInt(): Int = unsupported("toInt")

    open fun toLong(): Long = unsupported("toLong")

    open fun toFloat(): Float = unsupported("toFloat")

    open fun toDouble(): Double = unsupported("toDouble")

    open fun toChar(): Char = unsupported("toChar")

    // Like Kotlin toString().
    open fun text(): String = value.toString()

    ///////////////////////////////////////////////////////////////////////////
    // Operations
    ///////////////////////////////////////////////////////////////////////////

    open fun plus(other: RuntimeValue): RuntimeValue = unsupported("plus")

    open fun minus(other: RuntimeValue): RuntimeValue = unsupported("minus")

    open fun times(other: RuntimeValue): RuntimeValue = unsupported("times")

    open fun div(other: RuntimeValue): RuntimeValue = unsupported("div")

    open fun rem(other: RuntimeValue): RuntimeValue = unsupported("rem")

    open fun negate(): RuntimeValue = unsupported("unaryMinus")

    open fun increment(): RuntimeValue = unsupported("inc")

    open fun decrement(): RuntimeValue = unsupported("dec")

    open fun and(other: RuntimeValue): RuntimeValue = unsupported("and")

    open fun or(other: RuntimeValue): RuntimeValue = unsupported("or")

    open fun xor(other: RuntimeValue): RuntimeValue = unsupported("xor")

    open fun inv(): RuntimeValue = unsupported("inv")

    open fun shl(count: Int): RuntimeValue = unsupported("shl")

    open fun shr(count: Int): RuntimeValue = unsupported("shr")

    open fun ushr(count: Int): RuntimeValue = unsupported("ushr")

    open fun compareTo(other: RuntimeValue): Int = unsupported("compareTo")

    // Like Kotlin ==.
    open fun equalTo(other: RuntimeValue): Boolean = value == other.value

    open fun size(): Int = unsupported("size")

    open fun get(index: Int): RuntimeValue = unsupported("get")

    private fun mismatch(expected: String): Nothing =
        invalid("Expected a $expected value, found ${this::class.simpleName}")

    protected fun unsupported(operation: String): Nothing =
        invalid("${this::class.simpleName} does not support $operation")

    ///////////////////////////////////////////////////////////////////////////
    // Leaves
    ///////////////////////////////////////////////////////////////////////////

    // A value that can leave the server. Handles stay on it.
    sealed class LeafValue : RuntimeValue() {

        // The value with its type, as typed leaves carry it. Null for null.
        abstract val leaf: Value<*>?
    }

    ///////////////////////////////////////////////////////////////////////////
    // Null, Boolean
    ///////////////////////////////////////////////////////////////////////////

    data object Null : LeafValue() {

        override val value: Nothing? = null
        override val leaf: Value<*>? = null

        override fun text(): String = "null"
    }

    class OfBoolean(override val value: Boolean) : LeafValue() {

        override val leaf: Value.OfBoolean
            get() = Value.OfBoolean(value)

        override fun asBoolean(): Boolean = value

        override fun and(other: RuntimeValue): RuntimeValue = OfBoolean(value and other.asBoolean())

        override fun or(other: RuntimeValue): RuntimeValue = OfBoolean(value or other.asBoolean())

        override fun xor(other: RuntimeValue): RuntimeValue = OfBoolean(value xor other.asBoolean())

        override fun compareTo(other: RuntimeValue): Int = value.compareTo(other.asBoolean())
    }

    ///////////////////////////////////////////////////////////////////////////
    // Numbers
    ///////////////////////////////////////////////////////////////////////////

    // Mixed operands are promoted like Kotlin: to Int at least, then to the wider rank.
    sealed class Numeric : LeafValue() {

        abstract override val value: Number
        abstract val rank: NumberRank

        override fun toByte(): Byte = value.toByte()

        override fun toShort(): Short = value.toShort()

        override fun toInt(): Int = value.toInt()

        override fun toLong(): Long = value.toLong()

        override fun toFloat(): Float = value.toFloat()

        override fun toDouble(): Double = value.toDouble()

        override fun toChar(): Char = value.toInt().toChar()

        override fun plus(other: RuntimeValue): RuntimeValue =
            rank(other).plus(this, numeric(other))

        override fun minus(other: RuntimeValue): RuntimeValue =
            rank(other).minus(this, numeric(other))

        override fun times(other: RuntimeValue): RuntimeValue =
            rank(other).times(this, numeric(other))

        override fun div(other: RuntimeValue): RuntimeValue = rank(other).div(this, numeric(other))

        override fun rem(other: RuntimeValue): RuntimeValue = rank(other).rem(this, numeric(other))

        override fun compareTo(other: RuntimeValue): Int =
            rank(other).compare(this, numeric(other))

        override fun equalTo(other: RuntimeValue): Boolean =
            other is Numeric && rank(other).equal(this, other)

        private fun rank(other: RuntimeValue): NumberRank =
            maxOf(NumberRank.Int, rank, numeric(other).rank)

        private fun numeric(other: RuntimeValue): Numeric =
            other as? Numeric ?: invalid("Expected a number, found ${other::class.simpleName}")
    }

    class OfByte(override val value: Byte) : Numeric() {

        override val rank: NumberRank
            get() = NumberRank.Int

        override val leaf: Value.OfByte
            get() = Value.OfByte(value)

        override fun asByte(): Byte = value

        override fun negate(): RuntimeValue = OfInt(-value)

        override fun increment(): RuntimeValue = OfByte(value.inc())

        override fun decrement(): RuntimeValue = OfByte(value.dec())
    }

    class OfShort(override val value: Short) : Numeric() {

        override val rank: NumberRank
            get() = NumberRank.Int

        override val leaf: Value.OfShort
            get() = Value.OfShort(value)

        override fun asShort(): Short = value

        override fun negate(): RuntimeValue = OfInt(-value)

        override fun increment(): RuntimeValue = OfShort(value.inc())

        override fun decrement(): RuntimeValue = OfShort(value.dec())
    }

    class OfInt(override val value: Int) : Numeric() {

        override val rank: NumberRank
            get() = NumberRank.Int

        override val leaf: Value.OfInt
            get() = Value.OfInt(value)

        override fun asInt(): Int = value

        override fun negate(): RuntimeValue = OfInt(-value)

        override fun increment(): RuntimeValue = OfInt(value.inc())

        override fun decrement(): RuntimeValue = OfInt(value.dec())

        override fun and(other: RuntimeValue): RuntimeValue = OfInt(value and other.asInt())

        override fun or(other: RuntimeValue): RuntimeValue = OfInt(value or other.asInt())

        override fun xor(other: RuntimeValue): RuntimeValue = OfInt(value xor other.asInt())

        override fun inv(): RuntimeValue = OfInt(value.inv())

        override fun shl(count: Int): RuntimeValue = OfInt(value shl count)

        override fun shr(count: Int): RuntimeValue = OfInt(value shr count)

        override fun ushr(count: Int): RuntimeValue = OfInt(value ushr count)
    }

    class OfLong(override val value: Long) : Numeric() {

        override val rank: NumberRank
            get() = NumberRank.Long

        override val leaf: Value.OfLong
            get() = Value.OfLong(value)

        override fun asLong(): Long = value

        override fun negate(): RuntimeValue = OfLong(-value)

        override fun increment(): RuntimeValue = OfLong(value.inc())

        override fun decrement(): RuntimeValue = OfLong(value.dec())

        override fun and(other: RuntimeValue): RuntimeValue = OfLong(value and other.asLong())

        override fun or(other: RuntimeValue): RuntimeValue = OfLong(value or other.asLong())

        override fun xor(other: RuntimeValue): RuntimeValue = OfLong(value xor other.asLong())

        override fun inv(): RuntimeValue = OfLong(value.inv())

        override fun shl(count: Int): RuntimeValue = OfLong(value shl count)

        override fun shr(count: Int): RuntimeValue = OfLong(value shr count)

        override fun ushr(count: Int): RuntimeValue = OfLong(value ushr count)
    }

    class OfFloat(override val value: Float) : Numeric() {

        override val rank: NumberRank
            get() = NumberRank.Float

        override val leaf: Value.OfFloat
            get() = Value.OfFloat(value)

        override fun asFloat(): Float = value

        override fun negate(): RuntimeValue = OfFloat(-value)

        override fun increment(): RuntimeValue = OfFloat(value.inc())

        override fun decrement(): RuntimeValue = OfFloat(value.dec())
    }

    class OfDouble(override val value: Double) : Numeric() {

        override val rank: NumberRank
            get() = NumberRank.Double

        override val leaf: Value.OfDouble
            get() = Value.OfDouble(value)

        override fun asDouble(): Double = value

        override fun negate(): RuntimeValue = OfDouble(-value)

        override fun increment(): RuntimeValue = OfDouble(value.inc())

        override fun decrement(): RuntimeValue = OfDouble(value.dec())
    }

    ///////////////////////////////////////////////////////////////////////////
    // Text
    ///////////////////////////////////////////////////////////////////////////

    // Char + Int gives a Char, Char - Char gives an Int, like Kotlin.
    class OfChar(override val value: Char) : LeafValue() {

        override val leaf: Value.OfChar
            get() = Value.OfChar(value)

        override fun asChar(): Char = value

        override fun toByte(): Byte = value.code.toByte()

        override fun toShort(): Short = value.code.toShort()

        override fun toInt(): Int = value.code

        override fun toLong(): Long = value.code.toLong()

        override fun toFloat(): Float = value.code.toFloat()

        override fun toDouble(): Double = value.code.toDouble()

        override fun toChar(): Char = value

        override fun plus(other: RuntimeValue): RuntimeValue = OfChar(value + other.asInt())

        override fun minus(other: RuntimeValue): RuntimeValue =
            if (other is OfChar) OfInt(value - other.value) else OfChar(value - other.asInt())

        override fun increment(): RuntimeValue = OfChar(value.inc())

        override fun decrement(): RuntimeValue = OfChar(value.dec())

        override fun compareTo(other: RuntimeValue): Int = value.compareTo(other.asChar())
    }

    // A String on the left concatenates anything, like Kotlin String.plus(Any?).
    class OfString(override val value: String) : LeafValue() {

        override val leaf: Value.OfString
            get() = Value.OfString(value)

        override fun asString(): String = value

        override fun text(): String = value

        override fun plus(other: RuntimeValue): RuntimeValue = OfString(value + other.text())

        override fun compareTo(other: RuntimeValue): Int = value.compareTo(other.asString())

        override fun size(): Int = value.length

        override fun get(index: Int): RuntimeValue = OfChar(value[index])
    }

    class OfByteArray(override val value: ByteArray) : LeafValue() {

        override val leaf: Value.OfByteArray
            get() = Value.OfByteArray(value)

        override fun asByteArray(): ByteArray = value

        override fun text(): String = value.contentToString()

        override fun size(): Int = value.size

        override fun get(index: Int): RuntimeValue = OfByte(value[index])
    }

    ///////////////////////////////////////////////////////////////////////////
    // Handles
    ///////////////////////////////////////////////////////////////////////////

    // A task, mutex, throwable, flow, collector or collection, held directly.
    // Handles never leave the server, so the program drops them like any other value.
    // Handles compare like Kotlin's ==, by the objects they hold, so a resource passed as a handle
    // equals the resource.
    class OfHandle(override val value: Any) : RuntimeValue() {

        override fun asHandle(): Any = value

        override fun equalTo(other: RuntimeValue): Boolean =
            other is OfHandle && held(value) == held(other.value)

        private fun held(value: Any): Any = (value as? HeldObject)?.value ?: value
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        // Wraps a value decoded with its type.
        // The type decides, since Kotlin/JS cannot tell a Byte from an Int at runtime.
        fun of(type: ValueType<*>, value: Any?): RuntimeValue = when (type) {
            is ValueType.OfNullable<*> -> if (value == null) Null else of(type.inner, value)
            ValueType.OfBoolean -> OfBoolean(value as Boolean)
            ValueType.OfByte -> OfByte(value as Byte)
            ValueType.OfShort -> OfShort(value as Short)
            ValueType.OfInt -> OfInt(value as Int)
            ValueType.OfLong -> OfLong(value as Long)
            ValueType.OfFloat -> OfFloat(value as Float)
            ValueType.OfDouble -> OfDouble(value as Double)
            ValueType.OfChar -> OfChar(value as Char)
            ValueType.OfString -> OfString(value as String)
            ValueType.OfByteArray -> OfByteArray(value as ByteArray)
            is Handle -> invalid("A handle cannot come from the client")
            ValueType.OfResource -> invalid("A resource comes from the client by its id")

            is ValueType.Elements, ValueType.OfMap ->
                invalid("A collection comes from the client as its leaves")

            ValueType.OfFlow -> invalid("A flow comes from the client as a closure")
            ValueType.OfSealed -> invalid("A sealed value comes from the client as its leaves")
        }

        fun of(leaf: Value<*>?): RuntimeValue =
            if (leaf == null) Null else of(leaf.type, leaf.value)
    }
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

// A program only the client checked decides what leaves the server, so a handle is invalid.
internal fun RuntimeValue.asLeafValue(): RuntimeValue.LeafValue =
    this as? RuntimeValue.LeafValue ?: invalid("A handle cannot leave the server")

internal inline fun <T> RuntimeValue.orNull(read: RuntimeValue.() -> T): T? =
    if (this == Null) null else read()
