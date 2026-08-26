package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public class CallFunction(
    public val scope: FunctionScope,
    public val identifier: Short
) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.CallFunction

    internal companion object Codec : InstructionCodec<CallFunction> {

        override fun BufferWriter.write(value: CallFunction) {
            writeByte(value.scope.id)
            writeShort(value.identifier)
        }

        override fun BufferReader.read(): CallFunction = CallFunction(
            scope = FunctionScope.from(readByte()),
            identifier = readShort()
        )
    }
}

public class CallProgram(
    public val identifier: Short
) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.CallProgram

    internal companion object Codec : InstructionCodec<CallProgram> {

        override fun BufferWriter.write(value: CallProgram) {
            writeShort(value.identifier)
        }

        override fun BufferReader.read(): CallProgram = CallProgram(
            identifier = readShort()
        )
    }
}