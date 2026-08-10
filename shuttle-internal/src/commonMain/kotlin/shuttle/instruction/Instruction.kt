package shuttle.instruction

import shuttle.bytecode.BytecodeReader
import shuttle.bytecode.BytecodeWriter

/**
 * The `id` is not encoded.
 */
public sealed class Instruction {

    internal abstract val instructionId: InstructionId
}

///////////////////////////////////////////////////////////////////////////
// Codecs
///////////////////////////////////////////////////////////////////////////

private val InstructionCodecs = InstructionId.entries.associate { id ->
    id.id to when (id) {
        InstructionId.ProcedureCall -> ProcedureCall.Codec
        InstructionId.ScopePush -> ScopePush.Codec
        InstructionId.ScopePop -> ScopePop.Codec
        InstructionId.VariableLoad -> VariableLoad.Codec
        InstructionId.VariableStore -> VariableStore.Codec
        InstructionId.VariableDeclare -> VariableDeclare.Codec
        InstructionId.VariablePull -> VariablePull.Codec
        InstructionId.VariablePush -> VariablePush.Codec
    }
}

private fun instructionCodecForId(id: Byte): InstructionCodec<*> =
    checkNotNull(InstructionCodecs[id]) {
        "Unknown instruction identifier: $id"
    }

///////////////////////////////////////////////////////////////////////////
// IO
///////////////////////////////////////////////////////////////////////////

@Suppress("UNCHECKED_CAST")
public fun BytecodeWriter.writeInstruction(instruction: Instruction) {
    val id = instruction.instructionId.id
    val codec = instructionCodecForId(id) as InstructionCodec<Instruction>

    writeByte(id)
    codec.write(instruction)
}

public fun BytecodeReader.readInstruction(): Instruction? {
    if (hasRemaining()) {
        val id = readByte()

        val codec = checkNotNull(InstructionCodecs[id]) {
            "Unknown instruction identifier: $id"
        }

        return codec.read()
    }

    return null
}