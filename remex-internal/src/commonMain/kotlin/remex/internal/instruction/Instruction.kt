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
 * The `id` is not encoded.
 */
public sealed class Instruction {

    internal abstract val instructionId: InstructionId

    /**
     * Returns a string representation of this instruction.
     */
    public abstract fun toString(symbols: Symbols?): String

    /**
     * Returns a string representation of this instruction.
     */
    final override fun toString(): String = toString(null)
}

///////////////////////////////////////////////////////////////////////////
// Description
///////////////////////////////////////////////////////////////////////////

/**
 * Formats the mnemonic and the raw operands, then what the instruction does, on a new line.
 */
internal fun Instruction.format(description: String, vararg operands: Any): String = buildString {
    append(instructionId.name)
    operands.forEach { append(' ').append(it) }
    append('\n').append(description)
}

internal fun Symbols?.labelName(index: Short): String =
    this?.instruction(index.toInt())?.takeIf { it.isNotEmpty() }?.joinToString(" / ") { it.name }
        ?: "instruction $index"

internal fun Symbols?.constantName(index: Short): String =
    this?.constant(index.toInt())?.name ?: "C$index"

internal fun Symbols?.localName(index: Short): String =
    this?.local(index.toInt())?.name ?: "L$index"

///////////////////////////////////////////////////////////////////////////
// Codecs
///////////////////////////////////////////////////////////////////////////

/**
 * Writes an instruction: its code, an unsigned byte, then its operands. So there may be up to 256
 * instructions.
 */
@Suppress("UNCHECKED_CAST")
internal fun BufferWriter.writeInstruction(instruction: Instruction) {
    val id = instruction.instructionId
    val codec = id.codec as InstructionCodec<Instruction>

    writeByte(id.code.toByte())
    codec.write(instruction)
}

/**
 * Reads an instruction, its code first.
 *
 * @throws IllegalStateException if no instruction has the code
 */
internal fun BufferReader.readInstruction(): Instruction {
    val code = readByte().toUByte()
    val id = InstructionId.of(code) ?: throw IllegalStateException("Unknown instruction $code")

    return id.codec.read()
}