/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.server.interpreter

import remex.internal.value.Value
import remex.internal.value.ValueType

/**
 * A value the interpreter holds in its locals and on its stack.
 * Each kind implements the operations Kotlin defines for it. Anything else is invalid bytecode.
 */
internal sealed class RuntimeValue {

    /**
     * The value as its ValueType codec reads and writes it.
     */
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

    /**
     * Like Kotlin toString().
     */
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

    /**
     * Like Kotlin ==.
     */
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

    /**
     * A value that can leave the server. Handles stay on it.
     */
    sealed class LeafValue : RuntimeValue() {

        /**
         * The value with its type, as typed leaves carry it. Null for null.
         */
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

    class OfBoolean private constructor(override val value: Boolean) : LeafValue() {

        override val leaf: Value.OfBoolean
            get() = Value.OfBoolean(value)

        override fun asBoolean(): Boolean = value

        override fun xor(other: RuntimeValue): RuntimeValue = OfBoolean(value xor other.asBoolean())

        override fun compareTo(other: RuntimeValue): Int = value.compareTo(other.asBoolean())

        companion object {

            private val True = OfBoolean(true)
            private val False = OfBoolean(false)

            // Nothing compares values by identity, so two instances serve every program.
            operator fun invoke(value: Boolean): OfBoolean = if (value) True else False
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Numbers
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Mixed operands are promoted like Kotlin: to the wider rank, Int at least, which Byte and
     * Short rank as. The narrow conversions go through Int, like Kotlin advises.
     */
    sealed class Numeric(val rank: NumberRank) : LeafValue() {

        abstract override val value: Number

        abstract override fun toInt(): Int

        abstract override fun toLong(): Long

        abstract override fun toFloat(): Float

        abstract override fun toDouble(): Double

        override fun toByte(): Byte = toInt().toByte()

        override fun toShort(): Short = toInt().toShort()

        override fun toChar(): Char = toInt().toChar()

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

        // By position, which costs no call to compareTo on JS.
        private fun rank(other: RuntimeValue): NumberRank {
            val otherRank = numeric(other).rank
            return if (rank.ordinal >= otherRank.ordinal) rank else otherRank
        }

        private fun numeric(other: RuntimeValue): Numeric =
            other as? Numeric ?: invalid("Expected a number, found ${other::class.simpleName}")
    }

    class OfByte(private val byte: Byte) : Numeric(NumberRank.Int) {

        override val value: Byte
            get() = byte

        override val leaf: Value.OfByte
            get() = Value.OfByte(byte)

        override fun toInt(): Int = byte.toInt()

        override fun toLong(): Long = byte.toLong()

        override fun toFloat(): Float = byte.toFloat()

        override fun toDouble(): Double = byte.toDouble()

        override fun asByte(): Byte = byte

        override fun negate(): RuntimeValue = OfInt(-byte)

        override fun increment(): RuntimeValue = OfByte(byte.inc())

        override fun decrement(): RuntimeValue = OfByte(byte.dec())
    }

    class OfShort(private val short: Short) : Numeric(NumberRank.Int) {

        override val value: Short
            get() = short

        override val leaf: Value.OfShort
            get() = Value.OfShort(short)

        override fun toInt(): Int = short.toInt()

        override fun toLong(): Long = short.toLong()

        override fun toFloat(): Float = short.toFloat()

        override fun toDouble(): Double = short.toDouble()

        override fun asShort(): Short = short

        override fun negate(): RuntimeValue = OfInt(-short)

        override fun increment(): RuntimeValue = OfShort(short.inc())

        override fun decrement(): RuntimeValue = OfShort(short.dec())
    }

    class OfInt(private val int: Int) : Numeric(NumberRank.Int) {

        override val value: Int
            get() = int

        override val leaf: Value.OfInt
            get() = Value.OfInt(int)

        override fun toInt(): Int = int

        override fun toLong(): Long = int.toLong()

        override fun toFloat(): Float = int.toFloat()

        override fun toDouble(): Double = int.toDouble()

        override fun asInt(): Int = int

        override fun negate(): RuntimeValue = OfInt(-int)

        override fun increment(): RuntimeValue = OfInt(int.inc())

        override fun decrement(): RuntimeValue = OfInt(int.dec())

        override fun and(other: RuntimeValue): RuntimeValue = OfInt(int and other.asInt())

        override fun or(other: RuntimeValue): RuntimeValue = OfInt(int or other.asInt())

        override fun xor(other: RuntimeValue): RuntimeValue = OfInt(int xor other.asInt())

        override fun inv(): RuntimeValue = OfInt(int.inv())

        override fun shl(count: Int): RuntimeValue = OfInt(int shl count)

        override fun shr(count: Int): RuntimeValue = OfInt(int shr count)

        override fun ushr(count: Int): RuntimeValue = OfInt(int ushr count)
    }

    class OfLong(private val long: Long) : Numeric(NumberRank.Long) {

        override val value: Long
            get() = long

        override val leaf: Value.OfLong
            get() = Value.OfLong(long)

        override fun toInt(): Int = long.toInt()

        override fun toLong(): Long = long

        override fun toFloat(): Float = long.toFloat()

        override fun toDouble(): Double = long.toDouble()

        override fun asLong(): Long = long

        override fun negate(): RuntimeValue = OfLong(-long)

        override fun increment(): RuntimeValue = OfLong(long.inc())

        override fun decrement(): RuntimeValue = OfLong(long.dec())

        override fun and(other: RuntimeValue): RuntimeValue = OfLong(long and other.asLong())

        override fun or(other: RuntimeValue): RuntimeValue = OfLong(long or other.asLong())

        override fun xor(other: RuntimeValue): RuntimeValue = OfLong(long xor other.asLong())

        override fun inv(): RuntimeValue = OfLong(long.inv())

        override fun shl(count: Int): RuntimeValue = OfLong(long shl count)

        override fun shr(count: Int): RuntimeValue = OfLong(long shr count)

        override fun ushr(count: Int): RuntimeValue = OfLong(long ushr count)
    }

    class OfFloat(private val float: Float) : Numeric(NumberRank.Float) {

        override val value: Float
            get() = float

        override val leaf: Value.OfFloat
            get() = Value.OfFloat(float)

        override fun toInt(): Int = float.toInt()

        override fun toLong(): Long = float.toLong()

        override fun toFloat(): Float = float

        override fun toDouble(): Double = float.toDouble()

        override fun asFloat(): Float = float

        override fun negate(): RuntimeValue = OfFloat(-float)

        override fun increment(): RuntimeValue = OfFloat(float.inc())

        override fun decrement(): RuntimeValue = OfFloat(float.dec())
    }

    class OfDouble(private val double: Double) : Numeric(NumberRank.Double) {

        override val value: Double
            get() = double

        override val leaf: Value.OfDouble
            get() = Value.OfDouble(double)

        override fun toInt(): Int = double.toInt()

        override fun toLong(): Long = double.toLong()

        override fun toFloat(): Float = double.toFloat()

        override fun toDouble(): Double = double

        override fun asDouble(): Double = double

        override fun negate(): RuntimeValue = OfDouble(-double)

        override fun increment(): RuntimeValue = OfDouble(double.inc())

        override fun decrement(): RuntimeValue = OfDouble(double.dec())
    }

    ///////////////////////////////////////////////////////////////////////////
    // Text
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Char + Int gives a Char, Char - Char gives an Int, like Kotlin.
     */
    class OfChar(private val char: Char) : LeafValue() {

        override val value: Char
            get() = char

        override val leaf: Value.OfChar
            get() = Value.OfChar(char)

        override fun asChar(): Char = char

        override fun toByte(): Byte = char.code.toByte()

        override fun toShort(): Short = char.code.toShort()

        override fun toInt(): Int = char.code

        override fun toLong(): Long = char.code.toLong()

        override fun toFloat(): Float = char.code.toFloat()

        override fun toDouble(): Double = char.code.toDouble()

        override fun toChar(): Char = char

        override fun plus(other: RuntimeValue): RuntimeValue = OfChar(char + other.asInt())

        override fun minus(other: RuntimeValue): RuntimeValue =
            if (other is OfChar) OfInt(char - other.char) else OfChar(char - other.asInt())

        override fun increment(): RuntimeValue = OfChar(char.inc())

        override fun decrement(): RuntimeValue = OfChar(char.dec())

        override fun compareTo(other: RuntimeValue): Int = char.compareTo(other.asChar())
    }

    class OfString(override val value: String) : LeafValue() {

        override val leaf: Value.OfString
            get() = Value.OfString(value)

        // The measure of memory that counted the value last.
        private var counter: Any? = null

        /**
         * Whether the measure counted the value already. It is counted from now on.
         */
        fun counted(measure: Any): Boolean = (counter === measure).also { counter = measure }

        override fun asString(): String = value

        override fun text(): String = value

        override fun compareTo(other: RuntimeValue): Int = value.compareTo(other.asString())

        override fun size(): Int = value.length

        override fun get(index: Int): RuntimeValue = OfChar(value[index])
    }

    class OfByteArray(override val value: ByteArray) : LeafValue() {

        override val leaf: Value.OfByteArray
            get() = Value.OfByteArray(value)

        // The measure of memory that counted the value last.
        private var counter: Any? = null

        /**
         * Whether the measure counted the value already. It is counted from now on.
         */
        fun counted(measure: Any): Boolean = (counter === measure).also { counter = measure }

        override fun asByteArray(): ByteArray = value

        override fun text(): String = value.contentToString()

        override fun size(): Int = value.size

        override fun get(index: Int): RuntimeValue = OfByte(value[index])
    }

    ///////////////////////////////////////////////////////////////////////////
    // Handles
    ///////////////////////////////////////////////////////////////////////////

    /**
     * A task, mutex, throwable, flow, collector or collection, held directly.
     * Handles never leave the server, so the program drops them like any other value.
     * Handles compare like Kotlin's ==, by the objects they hold, so a resource passed as a handle
     * equals the resource.
     */
    class OfHandle(override val value: Any) : RuntimeValue() {

        // The measure of memory that counted the value last.
        private var counter: Any? = null

        /**
         * Whether the measure counted the value already. It is counted from now on.
         */
        fun counted(measure: Any): Boolean = (counter === measure).also { counter = measure }

        override fun asHandle(): Any = value

        override fun equalTo(other: RuntimeValue): Boolean =
            other is OfHandle && held(value) == held(other.value)

        private fun held(value: Any): Any = (value as? HeldObject)?.value ?: value
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        /**
         * Wraps a value decoded with its type.
         * The type decides, since Kotlin/JS cannot tell a Byte from an Int at runtime.
         */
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

/**
 * Returns this value as a leaf that leaves the server. A program that only the client checked
 * decides what leaves, so a handle is invalid bytecode.
 */
internal fun RuntimeValue.asLeafValue(): RuntimeValue.LeafValue =
    this as? RuntimeValue.LeafValue ?: invalid("A handle cannot leave the server")

internal inline fun <T> RuntimeValue.orNull(read: RuntimeValue.() -> T): T? =
    if (this is Null) null else read()

/**
 * The object a handle holds. The client types every handle, so another type is invalid bytecode.
 */
internal inline fun <reified T> resolve(handle: RuntimeValue): T =
    handle.asHandle() as? T ?: invalid("The handle is not a ${T::class.simpleName}")
