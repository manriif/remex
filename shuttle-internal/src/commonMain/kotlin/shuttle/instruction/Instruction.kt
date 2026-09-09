package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter
import shuttle.bytecode.DebugSymbols
import shuttle.toByteChecking

/**
 * The `id` is not encoded.
 */
public sealed class Instruction {

    internal abstract val instructionId: InstructionId

    /**
     * Returns a string representation of this instruction.
     */
    public /*abstract*/ fun toString(resolver: DebugSymbols?): String = TODO()

    /**
     * Returns a string representation of this instruction.
     */
    override fun toString(): String = toString(null)
}

///////////////////////////////////////////////////////////////////////////
// Codecs
///////////////////////////////////////////////////////////////////////////

@Suppress("UNCHECKED_CAST")
internal fun BufferWriter.writeInstruction(instruction: Instruction) {
    val id = instruction.instructionId.ordinal.toByteChecking()
    val codec = instruction.instructionId.codec as InstructionCodec<Instruction>

    writeByte(id)
    codec.write(instruction)
}

internal fun BufferReader.readInstruction(): Instruction {
    val id = InstructionId.entries.getOrElse(readByte().toInt()) { id ->
        throw IllegalStateException("Unknown instruction identifier: $id")
    }

    return id.codec.read()
}