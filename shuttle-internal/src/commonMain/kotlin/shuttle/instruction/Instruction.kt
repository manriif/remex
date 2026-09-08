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

private val InstructionCodecs = InstructionId.entries.associate { id ->
    id.ordinal.toByteChecking() to when (id) {
        InstructionId.Abort -> Abort.Codec
        InstructionId.Return -> Return.Codec
        InstructionId.CallBuiltin -> CallBuiltin.Codec
        InstructionId.CallProxy -> CallProxy.Codec
        InstructionId.JumpIfFalse -> JumpIfFalse.Codec
        InstructionId.JumpIfTrue -> JumpIfTrue.Codec
        InstructionId.Jump -> Jump.Codec
        InstructionId.CatchStart -> CatchStart.Codec
        InstructionId.CatchEnd -> CatchEnd.Codec
        InstructionId.CatchThrow -> CatchThrow.Codec
        InstructionId.CatchBuiltin -> CatchEvalBuiltin.Codec
        InstructionId.CatchProxy -> CatchEvalProxy.Codec
        InstructionId.ConstantLoad -> ConstantLoad.Codec
        InstructionId.InitializedLoad -> InitializedLoad.Codec
        InstructionId.InitializedStore -> InitializedStore.Codec
        InstructionId.UninitializedLoad -> UninitializedLoad.Codec
        InstructionId.UninitializedStore -> UninitializedStore.Codec
        InstructionId.ImportLoad -> ImportLoad.Codec
        InstructionId.ExportStore -> ExportStore.Codec
        InstructionId.ImportPull -> ImportPull.Codec
        InstructionId.ExportPush -> ExportPush.Codec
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