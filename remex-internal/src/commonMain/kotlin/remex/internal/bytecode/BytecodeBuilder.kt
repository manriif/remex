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
package remex.internal.bytecode

import remex.internal.instruction.Instruction
import remex.internal.instruction.writeInstruction
import remex.utils.closeable.UnsafeCloseableScope

/**
 * Encodes the instructions that [Bytecode.build] adds, one after the other. The build closes it
 * once done, so a builder kept past its block fails.
 */
internal class BytecodeBuilder :
    Bytecode.Builder,
    UnsafeCloseableScope() {

    private val writer = BufferWriter()

    override fun addInstruction(instruction: Instruction) = notClosed {
        writer.writeInstruction(instruction)
    }

    /**
     * Returns the bytecode of the instructions added so far.
     */
    fun build(): Bytecode = notClosed {
        Bytecode(writer.toByteArray())
    }
}
