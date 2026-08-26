package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public data object Abort : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.Abort

    internal object Codec : InstructionCodec<Abort> {

        override fun BufferWriter.write(value: Abort) {}

        override fun BufferReader.read(): Abort = Abort
    }
}