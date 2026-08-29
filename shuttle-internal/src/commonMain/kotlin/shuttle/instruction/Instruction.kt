package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter
import shuttle.bytecode.DebugSymbols

/**
 * The `id` is not encoded.
 */
public sealed class Instruction {

    internal abstract val instructionId: InstructionId

    /**
     * Returns a string representation of this instruction.
     */
    public abstract fun toString(resolver: DebugSymbols?): String

    /**
     * Returns a string representation of this instruction.
     */
    override fun toString(): String = toString(null)
}

///////////////////////////////////////////////////////////////////////////
// Codecs
///////////////////////////////////////////////////////////////////////////

private val InstructionCodecs = InstructionId.entries.associate { id ->
    id.id to when (id) {
        InstructionId.Abort -> Abort.Codec
        InstructionId.CallBuiltinFunction -> CallBuiltinFunction.Codec
        InstructionId.CallProxyFunction -> CallProxyFunction.Codec
        InstructionId.JumpIfFalse -> JumpIfFalse.Codec
        InstructionId.JumpIfTrue -> JumpIfTrue.Codec
        InstructionId.Jump -> Jump.Codec
        InstructionId.ConstantLoad -> ConstantLoad.Codec
        InstructionId.InitializedLoad -> InitializedLoad.Codec
        InstructionId.InitializedStore -> InitializedStore.Codec
        InstructionId.ImportLoad -> ImportLoad.Codec
        InstructionId.ExportStore -> ExportStore.Codec
        InstructionId.ImportPull -> ImportPull.Codec
        InstructionId.ExportPush -> ExportPush.Codec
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

internal fun BufferReader.readInstruction(): Instruction {
    val id = readByte()

    val codec = checkNotNull(InstructionCodecs[id]) {
        "Unknown instruction identifier: $id"
    }

    return codec.read()
}