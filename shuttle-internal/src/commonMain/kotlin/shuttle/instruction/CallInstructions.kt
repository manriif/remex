package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public class CallBuiltinFunction(
    public val identifier: Short
) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.CallBuiltinFunction

    internal companion object Codec : InstructionCodec<CallBuiltinFunction> {

        override fun BufferWriter.write(value: CallBuiltinFunction) {
            writeShort(value.identifier)
        }

        override fun BufferReader.read(): CallBuiltinFunction = CallBuiltinFunction(
            identifier = readShort()
        )
    }
}

public class CallProxyFunction(
    public val identifier: Short
) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.CallProxyFunction

    internal companion object Codec : InstructionCodec<CallProxyFunction> {

        override fun BufferWriter.write(value: CallProxyFunction) {
            writeShort(value.identifier)
        }

        override fun BufferReader.read(): CallProxyFunction = CallProxyFunction(
            identifier = readShort()
        )
    }
}