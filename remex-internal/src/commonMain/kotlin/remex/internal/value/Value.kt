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
package remex.internal.value

import kotlin.jvm.JvmInline

/**
 * A builtin value with its type, as held by the constants of a program.
 */
public sealed interface Value<V : Any> {

    /**
     * The backed value.
     */
    public val value: V

    /**
     * Type of the [value].
     */
    public val type: ValueType.Builtin<V>

    /**
     * Holds a [Boolean].
     */
    @JvmInline
    public value class OfBoolean(override val value: Boolean) : Value<Boolean> {

        override val type: ValueType.OfBoolean
            get() = ValueType.OfBoolean

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Byte].
     */
    @JvmInline
    public value class OfByte(override val value: Byte) : Value<Byte> {

        override val type: ValueType.OfByte
            get() = ValueType.OfByte

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Short].
     */
    @JvmInline
    public value class OfShort(override val value: Short) : Value<Short> {

        override val type: ValueType.OfShort
            get() = ValueType.OfShort

        override fun toString(): String = value.toString()
    }

    /**
     * Holds an [Int].
     */
    @JvmInline
    public value class OfInt(override val value: Int) : Value<Int> {

        override val type: ValueType.OfInt
            get() = ValueType.OfInt

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Long].
     */
    @JvmInline
    public value class OfLong(override val value: Long) : Value<Long> {

        override val type: ValueType.OfLong
            get() = ValueType.OfLong

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Float].
     */
    @JvmInline
    public value class OfFloat(override val value: Float) : Value<Float> {

        override val type: ValueType.OfFloat
            get() = ValueType.OfFloat

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Double].
     */
    @JvmInline
    public value class OfDouble(override val value: Double) : Value<Double> {

        override val type: ValueType.OfDouble
            get() = ValueType.OfDouble

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [Char].
     */
    @JvmInline
    public value class OfChar(override val value: Char) : Value<Char> {

        override val type: ValueType.OfChar
            get() = ValueType.OfChar

        override fun toString(): String = value.toString()
    }

    /**
     * Holds a [String].
     */
    @JvmInline
    public value class OfString(override val value: String) : Value<String> {

        override val type: ValueType.OfString
            get() = ValueType.OfString

        override fun toString(): String = buildString {
            append('"')

            value.forEach { char ->
                when (char) {
                    '"' -> append("\\\"")
                    '\\' -> append("\\\\")
                    '\n' -> append("\\n")
                    '\t' -> append("\\t")
                    else -> append(char)
                }
            }

            append('"')
        }
    }

    /**
     * Holds a [ByteArray].
     */
    @Suppress("ArrayInDataClass")
    @JvmInline
    public value class OfByteArray(override val value: ByteArray) : Value<ByteArray> {

        override val type: ValueType.OfByteArray
            get() = ValueType.OfByteArray

        override fun toString(): String = value.contentToString()
    }
}
