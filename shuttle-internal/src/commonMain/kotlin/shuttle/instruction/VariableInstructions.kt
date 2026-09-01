package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class VariableInstruction(public val index: Short) : Instruction() {

    internal abstract class Codec<I : VariableInstruction>(private val instantiate: (Short) -> I) :
        InstructionCodec<I> {

        override fun BufferWriter.write(value: I) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): I = instantiate(
            readShort()
        )
    }
}

public sealed class LoadInstruction(index: Short) : VariableInstruction(index)

public sealed class StoreInstruction(index: Short) : VariableInstruction(index)

///////////////////////////////////////////////////////////////////////////
// Constant
///////////////////////////////////////////////////////////////////////////

public class ConstantLoad(index: Short) : LoadInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ConstantLoad

    internal companion object : Codec<ConstantLoad>(::ConstantLoad)
}

///////////////////////////////////////////////////////////////////////////
// Initialized
///////////////////////////////////////////////////////////////////////////

public class InitializedLoad(index: Short) : LoadInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.InitializedLoad

    internal companion object : Codec<InitializedLoad>(::InitializedLoad)
}

public class InitializedStore(index: Short) : StoreInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.InitializedStore

    internal companion object : Codec<InitializedStore>(::InitializedStore)
}

///////////////////////////////////////////////////////////////////////////
// Uninitialized
///////////////////////////////////////////////////////////////////////////

public class UninitializedLoad(index: Short) : LoadInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.UninitializedLoad

    internal companion object : Codec<UninitializedLoad>(::UninitializedLoad)
}

public class UninitializedStore(index: Short) : StoreInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.UninitializedStore

    internal companion object : Codec<UninitializedStore>(::UninitializedStore)
}

///////////////////////////////////////////////////////////////////////////
// Import
///////////////////////////////////////////////////////////////////////////

public class ImportLoad(index: Short) : LoadInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ImportLoad

    internal companion object : Codec<ImportLoad>(::ImportLoad)
}

public class ImportPull(index: Short) : VariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ImportPull

    internal companion object : Codec<ImportPull>(::ImportPull)
}

///////////////////////////////////////////////////////////////////////////
// Export
///////////////////////////////////////////////////////////////////////////

public class ExportStore(index: Short) : StoreInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ExportStore

    internal companion object : Codec<ExportStore>(::ExportStore)
}

public class ExportPush(index: Short) : VariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ExportPush

    internal companion object : Codec<ExportPush>(::ExportPush)
}