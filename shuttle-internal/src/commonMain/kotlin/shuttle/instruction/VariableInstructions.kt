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
        get() = ConstantLoad

    internal companion object Codec :
        VariableInstruction.Codec<ConstantLoadVariableInstruction>(::ConstantLoadVariableInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Initialized
///////////////////////////////////////////////////////////////////////////

public class InitializedLoadVariableInstruction(index: Short) : LoadVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InitializedLoad

    internal companion object Codec :
        VariableInstruction.Codec<InitializedLoadVariableInstruction>(::InitializedLoadVariableInstruction)
}

public class InitializedStoreVariableInstruction(index: Short) : StoreVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = InitializedStore

    internal companion object Codec :
        VariableInstruction.Codec<InitializedStoreVariableInstruction>(::InitializedStoreVariableInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Uninitialized
///////////////////////////////////////////////////////////////////////////

public class UninitializedLoadVariableInstruction(index: Short) : LoadVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = UninitializedLoad

    internal companion object Codec :
        VariableInstruction.Codec<UninitializedLoadVariableInstruction>(::UninitializedLoadVariableInstruction)
}

public class UninitializedStoreVariableInstruction(index: Short) : StoreVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = UninitializedStore

    internal companion object Codec :
        VariableInstruction.Codec<UninitializedStoreVariableInstruction>(::UninitializedStoreVariableInstruction)
}

public class UninitializedPullVariableInstruction(index: Short) : VariableInstruction(index) {

    override val instructionId: InstructionId
        get() = UninitializedPull

    internal companion object Codec :
        VariableInstruction.Codec<UninitializedPullVariableInstruction>(::UninitializedPullVariableInstruction)
}

public class UninitializedPushVariableInstruction(index: Short) : VariableInstruction(index) {

    override val instructionId: InstructionId
        get() = UninitializedPush

    internal companion object Codec :
        VariableInstruction.Codec<UninitializedPushVariableInstruction>(::UninitializedPushVariableInstruction)
}