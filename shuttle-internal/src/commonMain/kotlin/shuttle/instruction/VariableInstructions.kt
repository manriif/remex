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

public class ConstantLoadInstruction(index: Short) : LoadInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ConstantLoad

    internal companion object Codec :
        VariableInstruction.Codec<ConstantLoadInstruction>(::ConstantLoadInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Initialized
///////////////////////////////////////////////////////////////////////////

public class InitializedLoadInstruction(index: Short) : LoadInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.InitializedLoad

    internal companion object Codec : VariableInstruction.Codec<InitializedLoadInstruction>(::InitializedLoadInstruction)
}

public class InitializedStoreInstruction(index: Short) : StoreInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.InitializedStore

    internal companion object Codec :
        VariableInstruction.Codec<InitializedStoreInstruction>(::InitializedStoreInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Uninitialized
///////////////////////////////////////////////////////////////////////////

public class UninitializedLoadInstruction(index: Short) : LoadInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.UninitializedLoad

    internal companion object Codec :
        VariableInstruction.Codec<UninitializedLoadInstruction>(::UninitializedLoadInstruction)
}

public class UninitializedStoreInstruction(index: Short) : StoreInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.UninitializedStore

    internal companion object Codec :
        VariableInstruction.Codec<UninitializedStoreInstruction>(::UninitializedStoreInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Import
///////////////////////////////////////////////////////////////////////////

public class ImportLoadInstruction(index: Short) : LoadInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ImportLoad

    internal companion object Codec :
        VariableInstruction.Codec<ImportLoadInstruction>(::ImportLoadInstruction)
}

public class ImportPullInstruction(index: Short) : VariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ImportPull

    internal companion object Codec :
        VariableInstruction.Codec<ImportPullInstruction>(::ImportPullInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Export
///////////////////////////////////////////////////////////////////////////

public class ExportStoreInstruction(index: Short) : StoreInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ExportStore

    internal companion object Codec :
        VariableInstruction.Codec<ExportStoreInstruction>(::ExportStoreInstruction)
}

public class ExportPushInstruction(index: Short) : VariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ExportPush

    internal companion object Codec :
        VariableInstruction.Codec<ExportPushInstruction>(::ExportPushInstruction)
}