package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class CallInstruction(public val identifier: Short) : Instruction() {

    internal abstract class Codec<I : CallInstruction>(private val instantiate: (Short) -> I) :
        InstructionCodec<I> {

        override fun BufferWriter.write(value: I) {
            writeShort(value.identifier)
        }

        override fun BufferReader.read(): I = instantiate(
            readShort()
        )
    }
}

public class CallBuiltinInstruction(identifier: Short) : CallInstruction(identifier) {

    override val instructionId: InstructionId
        get() = InstructionId.CallBuiltin

    internal companion object Codec :
        CallInstruction.Codec<CallBuiltinInstruction>(::CallBuiltinInstruction)
}

public class CallProxyInstruction(identifier: Short) : CallInstruction(identifier) {

    override val instructionId: InstructionId
        get() = InstructionId.CallProxy

    internal companion object Codec :
        CallInstruction.Codec<CallProxyInstruction>(::CallProxyInstruction)
}