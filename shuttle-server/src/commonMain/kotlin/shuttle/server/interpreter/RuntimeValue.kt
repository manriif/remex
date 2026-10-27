package shuttle.server.interpreter

import shuttle.value.ValueType

// A value the interpreter holds in its locals and on its stack.
// Each kind converts only to itself. A mismatch means the bytecode is invalid.
internal sealed class RuntimeValue {

    // The value as its ValueType codec reads and writes it.
    abstract val value: Any?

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

    private fun mismatch(expected: String): Nothing =
        error("Expected a $expected value, found ${this::class.simpleName}")

    ///////////////////////////////////////////////////////////////////////////
    // Kinds
    ///////////////////////////////////////////////////////////////////////////

    data object Null : RuntimeValue() {

        override val value: Nothing? = null
    }

    class OfBoolean(override val value: Boolean) : RuntimeValue() {

        override fun asBoolean(): Boolean = value
    }

    class OfByte(override val value: Byte) : RuntimeValue() {

        override fun asByte(): Byte = value
    }

    class OfShort(override val value: Short) : RuntimeValue() {

        override fun asShort(): Short = value
    }

    class OfInt(override val value: Int) : RuntimeValue() {

        override fun asInt(): Int = value
    }

    class OfLong(override val value: Long) : RuntimeValue() {

        override fun asLong(): Long = value
    }

    class OfFloat(override val value: Float) : RuntimeValue() {

        override fun asFloat(): Float = value
    }

    class OfDouble(override val value: Double) : RuntimeValue() {

        override fun asDouble(): Double = value
    }

    class OfChar(override val value: Char) : RuntimeValue() {

        override fun asChar(): Char = value
    }

    class OfString(override val value: String) : RuntimeValue() {

        override fun asString(): String = value
    }

    class OfByteArray(override val value: ByteArray) : RuntimeValue() {

        override fun asByteArray(): ByteArray = value
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        // Wraps a value decoded with its type. Handles are Ints.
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
            is ValueType.Handle -> OfInt(value as Int)
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

internal inline fun <T> RuntimeValue.orNull(read: RuntimeValue.() -> T): T? =
    if (this == RuntimeValue.Null) null else read()
