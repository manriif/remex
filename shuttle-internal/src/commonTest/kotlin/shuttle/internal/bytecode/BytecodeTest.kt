package shuttle.internal.bytecode

import shuttle.internal.Message
import shuttle.internal.codec.encode
import shuttle.internal.instruction.CompareJumpInstruction
import shuttle.internal.instruction.Comparison
import shuttle.internal.instruction.ConstantLoadVariableInstruction
import shuttle.internal.instruction.DropStackInstruction
import shuttle.internal.instruction.DupStackInstruction
import shuttle.internal.instruction.Instruction
import shuttle.internal.instruction.LocalIncVariableInstruction
import shuttle.internal.instruction.NextStreamInstruction
import shuttle.internal.instruction.PullLocalStreamInstruction
import shuttle.internal.instruction.SwitchSealedInstruction
import shuttle.internal.instruction.ToJumpInstruction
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

        for (size in 0 until bytes.size) {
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

    with(message) { Bytecode.encode(bytecode) }
    return message.readByteArray()
}
