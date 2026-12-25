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

import remex.internal.Message
import remex.internal.codec.encode
import remex.internal.instruction.CompareJumpInstruction
import remex.internal.instruction.Comparison
import remex.internal.instruction.ConstantLoadVariableInstruction
import remex.internal.instruction.DropStackInstruction
import remex.internal.instruction.DupStackInstruction
import remex.internal.instruction.Instruction
import remex.internal.instruction.LocalIncVariableInstruction
import remex.internal.instruction.NextStreamInstruction
import remex.internal.instruction.PullLocalStreamInstruction
import remex.internal.instruction.SwitchSealedInstruction
import remex.internal.instruction.ToJumpInstruction
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The server decodes the bytecode a client sends, so a bytecode it cannot read fails as invalid,
// whatever it holds.
class BytecodeTest {

    private val instructions = listOf(
        DropStackInstruction,
        ToJumpInstruction(3),
        ConstantLoadVariableInstruction(7),
        SwitchSealedInstruction(first = 1, targets = listOf(4, 5), default = 6),
        DupStackInstruction,
        NextStreamInstruction(collection = 1, element = 2, index = 0),
        PullLocalStreamInstruction(local = 2, field = 3),
        CompareJumpInstruction(Comparison.LessOrEqual, 1),
        LocalIncVariableInstruction(4)
    )

    // Decoding then encoding again gives the same bytes.
    @Test
    fun roundTrip() {
        val bytes = instructions.bytes()
        val decoded = Bytecode(bytes).instructions().toList()

        assertEquals(instructions.size, decoded.size)
        assertContentEquals(bytes, decoded.bytes())
    }

    // Cut anywhere, the bytecode decodes up to the cut or fails as invalid.
    @Test
    fun truncated() {
        val bytes = instructions.bytes()

        for (size in bytes.indices) {
            try {
                val _ = Bytecode(bytes.copyOf(size)).instructions().toList()
            } catch (_: InvalidBytecodeException) {
                // The cut went through an instruction.
            }
        }
    }

    @Test
    fun unknownInstruction() {
        val bytecode = Bytecode(byteArrayOf(-1))
        assertFailsWith<InvalidBytecodeException> { val _ = bytecode.instructions().toList() }
    }
}

private fun List<Instruction>.bytes(): ByteArray {
    val message = Message()
    val bytecode = Bytecode.build { forEach(::addInstruction) }

    context(message) { Bytecode.encode(bytecode) }
    return message.readByteArray()
}
