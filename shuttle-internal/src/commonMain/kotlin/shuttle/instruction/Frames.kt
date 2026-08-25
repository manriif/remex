package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public data object FramePush : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.FramePush

    internal object Codec : InstructionCodec<FramePush> {

        override fun BufferWriter.write(value: FramePush) = Unit

        override fun BufferReader.read(): FramePush = FramePush
    }
}

public data object FramePop : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.FramePop

    internal object Codec : InstructionCodec<FramePop> {

        override fun BufferWriter.write(value: FramePop) = Unit

        override fun BufferReader.read(): FramePop = FramePop
    }
}