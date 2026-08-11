package shuttle.instruction

import shuttle.bytecode.BytecodeReader
import shuttle.bytecode.BytecodeWriter

public class FunctionCall(public val identifier: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.CallBegin

    internal companion object Codec : InstructionCodec<FunctionCall> {

        override fun BytecodeWriter.write(value: FunctionCall) {
            writeShort(value.identifier)
        }

        override fun BytecodeReader.read(): FunctionCall = FunctionCall(
            identifier = readShort()
        )
    }
}