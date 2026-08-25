package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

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
        InstructionId.Abort -> Abort.Codec
        InstructionId.ProcedureCall -> ProcedureCall.Codec
        InstructionId.JumpIfFalse -> JumpIfFalse.Codec
        InstructionId.JumpIfTrue -> JumpIfTrue.Codec
        InstructionId.Jump -> Jump.Codec
        InstructionId.FramePush -> FramePush.Codec
        InstructionId.FramePop -> FramePop.Codec
        InstructionId.ConstantLoad -> ConstantLoad.Codec
        InstructionId.LocalLoad -> LocalLoad.Codec
        InstructionId.LocalStore -> LocalStore.Codec
        InstructionId.ExternalImport -> ExternalImport.Codec
        InstructionId.ExternalExport -> ExternalExport.Codec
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
internal fun BufferWriter.writeInstruction(instruction: Instruction) {
    val id = instruction.instructionId.id
    val codec = instructionCodecForId(id) as InstructionCodec<Instruction>

    writeByte(id)
    codec.write(instruction)
}

internal fun BufferReader.readInstruction(): Instruction? {
    if (hasRemaining()) {
        val id = readByte()

        val codec = checkNotNull(InstructionCodecs[id]) {
            "Unknown instruction identifier: $id"
        }

        return codec.read()
    }

    return null
}