package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class RuntimeInstruction: Instruction() {

    internal abstract class Codec<I: RuntimeInstruction>(private val value: I) :
        InstructionCodec<I> {

        override fun BufferWriter.write(value: I) = Unit

        override fun BufferReader.read(): I = value
    }
}

public data object Abort : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.Abort

    internal object Codec : RuntimeInstruction.Codec<Abort>(Abort)
}

public data object Return : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.Return

    internal object Codec : RuntimeInstruction.Codec<Return>(Return)
}