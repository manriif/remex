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
package remex.internal.instruction

import remex.internal.bytecode.BufferReader
import remex.internal.bytecode.BufferWriter
import remex.internal.bytecode.Symbols

/**
 * The instructions that convert numbers.
 */
public sealed class ConversionInstruction : Instruction()

/**
 * Pops a value and pushes it converted to a Byte, like Kotlin toByte().
 */
public data object ByteConversionInstruction : ConversionInstruction(), UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = ToByte

    override fun toString(symbols: Symbols?): String =
        format("Convert to Byte")
}

/**
 * Pops a value and pushes it converted to a Short, like Kotlin toShort().
 */
public data object ShortConversionInstruction : ConversionInstruction(), UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = ToShort

    override fun toString(symbols: Symbols?): String =
        format("Convert to Short")
}

/**
 * Pops a value and pushes it converted to an Int, like Kotlin toInt().
 */
public data object IntConversionInstruction : ConversionInstruction(), UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = ToInt

    override fun toString(symbols: Symbols?): String =
        format("Convert to Int")
}

/**
 * Pops a value and pushes it converted to a Long, like Kotlin toLong().
 */
public data object LongConversionInstruction : ConversionInstruction(), UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = ToLong

    override fun toString(symbols: Symbols?): String =
        format("Convert to Long")
}

/**
 * Pops a value and pushes it converted to a Float, like Kotlin toFloat().
 */
public data object FloatConversionInstruction : ConversionInstruction(), UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = ToFloat

    override fun toString(symbols: Symbols?): String =
        format("Convert to Float")
}

/**
 * Pops a value and pushes it converted to a Double, like Kotlin toDouble().
 */
public data object DoubleConversionInstruction :
    ConversionInstruction(),
    UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = ToDouble

    override fun toString(symbols: Symbols?): String =
        format("Convert to Double")
}

/**
 * Pops a value and pushes it converted to a Char, like Kotlin toChar().
 */
public data object CharConversionInstruction : ConversionInstruction(), UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = ToChar

    override fun toString(symbols: Symbols?): String =
        format("Convert to Char")
}

/**
 * Pops a value and pushes its string, like Kotlin toString(). Null gives "null".
 */
public data object StringConversionInstruction :
    ConversionInstruction(),
    UnaryOperationInstruction {

    override val instructionId: InstructionId
        get() = ToString

    override fun toString(symbols: Symbols?): String =
        format("Convert to String")
}

/**
 * Pops the transfer leaves of a composite, the first one on top like call arguments, and pushes
 * the string of its value, like Kotlin toString(). The key is the one its service declared it
 * under, from its type, its mapper and the layout of its transfer.
 */
public class CompositeStringConversionInstruction(public val key: Long) : ConversionInstruction() {

    override val instructionId: InstructionId
        get() = CompositeToString

    override fun toString(symbols: Symbols?): String =
        format("Convert composite $key to String", key)

    internal companion object Codec : InstructionCodec<CompositeStringConversionInstruction> {

        override fun BufferWriter.write(value: CompositeStringConversionInstruction) {
            writeLong(value.key)
        }

        override fun BufferReader.read() = CompositeStringConversionInstruction(readLong())
    }
}
