package shuttle.instruction

import shuttle.bytecode.BytecodeReader
import shuttle.bytecode.BytecodeWriter

public data object ScopePush : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ScopePush

    internal object Codec : InstructionCodec<ScopePush> {

        override fun BytecodeWriter.write(value: ScopePush) = Unit

        override fun BytecodeReader.read(): ScopePush = ScopePush
    }
}

public data object ScopePop : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ScopePop

    internal object Codec : InstructionCodec<ScopePop> {

        override fun BytecodeWriter.write(value: ScopePop) = Unit

        override fun BytecodeReader.read(): ScopePop = ScopePop
    }
}