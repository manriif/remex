package shuttle.instruction

import shuttle.bytecode.BytecodeReader
import shuttle.bytecode.BytecodeWriter

public data object RegistryPush : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.RegistryLoad

    internal object Codec : InstructionCodec<RegistryPush> {

        override fun BytecodeWriter.write(value: RegistryPush) = Unit

        override fun BytecodeReader.read(): RegistryPush = RegistryPush
    }
}

public data object RegistryPop : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.RegistryStore

    internal object Codec : InstructionCodec<RegistryPop> {

        override fun BytecodeWriter.write(value: RegistryPop) = Unit

        override fun BytecodeReader.read(): RegistryPop = RegistryPop
    }
}