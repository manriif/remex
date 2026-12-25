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

internal interface InstructionCodec<I : Instruction> {

    fun BufferWriter.write(value: I)

    fun BufferReader.read(): I
}

///////////////////////////////////////////////////////////////////////////
// Short operand
///////////////////////////////////////////////////////////////////////////

internal abstract class ShortOperandCodec<I : Instruction>(
    private val operand: (I) -> Short,
    private val instantiate: (Short) -> I
) : InstructionCodec<I> {

    override fun BufferWriter.write(value: I) {
        writeShort(operand(value))
    }

    override fun BufferReader.read(): I = instantiate(readShort())
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

context(writer: BufferWriter)
internal fun <T : Instruction> InstructionCodec<T>.write(value: T) {
    writer.write(value)
}

context(reader: BufferReader)
internal fun <T : Instruction> InstructionCodec<T>.read(): T = reader.read()