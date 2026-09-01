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
    id.ordinal.toByteChecking() to when (id) {
        InstructionId.Abort -> Abort.Codec
        InstructionId.CallBuiltinFunction -> CallBuiltinFunction
        InstructionId.CallProxyFunction -> CallProxyFunction
        InstructionId.JumpIfFalse -> JumpIfFalse
        InstructionId.JumpIfTrue -> JumpIfTrue
        InstructionId.Jump -> Jump
        InstructionId.ConstantLoad -> ConstantLoad
        InstructionId.InitializedLoad -> InitializedLoad
        InstructionId.InitializedStore -> InitializedStore
        InstructionId.UninitializedLoad -> UninitializedLoad
        InstructionId.UninitializedStore -> UninitializedStore
        InstructionId.ImportLoad -> ImportLoad
        InstructionId.ExportStore -> ExportStore
        InstructionId.ImportPull -> ImportPull
        InstructionId.ExportPush -> ExportPush
    }
}

private fun instructionCodecForId(id: Byte) = checkNotNull(InstructionCodecs[id]) {
    "Unknown instruction identifier: $id"
}

@Suppress("UNCHECKED_CAST")
internal fun BufferWriter.writeInstruction(instruction: Instruction) {
    val id = instruction.instructionId.ordinal.toByteChecking()
    val codec = instructionCodecForId(id) as InstructionCodec<Instruction>

    writeByte(id)
    codec.write(instruction)
}

internal fun BufferReader.readInstruction(): Instruction {
    val id = readByte()
    val codec = instructionCodecForId(id)

    return codec.read()
}