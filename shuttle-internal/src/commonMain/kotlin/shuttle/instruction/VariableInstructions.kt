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
// Local
///////////////////////////////////////////////////////////////////////////

public class LocalLoadVariableInstruction(index: Short) : LoadVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = LocalLoad

    internal companion object Codec :
        VariableInstruction.Codec<LocalLoadVariableInstruction>(::LocalLoadVariableInstruction)
}

public class LocalStoreVariableInstruction(index: Short) : StoreVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = LocalStore

    internal companion object Codec :
        VariableInstruction.Codec<LocalStoreVariableInstruction>(::LocalStoreVariableInstruction)
}

// Puts a new cell holding the popped value into the variable. Used for mutable variables.
// Loads and stores on that variable then go through the cell, which tasks launched later share.
public class LocalDeclareVariableInstruction(index: Short) : StoreVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = LocalDeclare

    internal companion object Codec :
        VariableInstruction.Codec<LocalDeclareVariableInstruction>(::LocalDeclareVariableInstruction)
}

public class LocalPullVariableInstruction(index: Short) : VariableInstruction(index) {

    override val instructionId: InstructionId
        get() = LocalPull

    internal companion object Codec :
        VariableInstruction.Codec<LocalPullVariableInstruction>(::LocalPullVariableInstruction)
}

public class LocalPushVariableInstruction(index: Short) : VariableInstruction(index) {

    override val instructionId: InstructionId
        get() = LocalPush

    internal companion object Codec :
        VariableInstruction.Codec<LocalPushVariableInstruction>(::LocalPushVariableInstruction)
}