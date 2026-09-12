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

public sealed class LoadVariableInstruction(index: Short) : VariableInstruction(index)

public sealed class StoreVariableInstruction(index: Short) : VariableInstruction(index)

///////////////////////////////////////////////////////////////////////////
// Constant
///////////////////////////////////////////////////////////////////////////

public class ConstantLoadVariableInstruction(index: Short) : LoadVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ConstantLoad

    internal companion object Codec :
        VariableInstruction.Codec<ConstantLoadVariableInstruction>(::ConstantLoadVariableInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Initialized
///////////////////////////////////////////////////////////////////////////

public class InitializedLoadVariableInstruction(index: Short) : LoadVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.InitializedLoad

    internal companion object Codec : VariableInstruction.Codec<InitializedLoadVariableInstruction>(::InitializedLoadVariableInstruction)
}

public class InitializedStoreVariableInstruction(index: Short) : StoreVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.InitializedStore

    internal companion object Codec :
        VariableInstruction.Codec<InitializedStoreVariableInstruction>(::InitializedStoreVariableInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Uninitialized
///////////////////////////////////////////////////////////////////////////

public class UninitializedLoadVariableInstruction(index: Short) : LoadVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.UninitializedLoad

    internal companion object Codec :
        VariableInstruction.Codec<UninitializedLoadVariableInstruction>(::UninitializedLoadVariableInstruction)
}

public class UninitializedStoreVariableInstruction(index: Short) : StoreVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.UninitializedStore

    internal companion object Codec :
        VariableInstruction.Codec<UninitializedStoreVariableInstruction>(::UninitializedStoreVariableInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Import
///////////////////////////////////////////////////////////////////////////

public class ImportLoadVariableInstruction(index: Short) : LoadVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ImportLoad

    internal companion object Codec :
        VariableInstruction.Codec<ImportLoadVariableInstruction>(::ImportLoadVariableInstruction)
}

public class PullVariableInstruction(index: Short) : VariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ImportPull

    internal companion object Codec :
        VariableInstruction.Codec<PullVariableInstruction>(::PullVariableInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Export
///////////////////////////////////////////////////////////////////////////

public class ExportStoreVariableInstruction(index: Short) : StoreVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ExportStore

    internal companion object Codec :
        VariableInstruction.Codec<ExportStoreVariableInstruction>(::ExportStoreVariableInstruction)
}

public class PushVariableInstruction(index: Short) : VariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InstructionId.ExportPush

    internal companion object Codec :
        VariableInstruction.Codec<PushVariableInstruction>(::PushVariableInstruction)
}