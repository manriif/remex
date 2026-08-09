package shuttle.instruction

import shuttle.bytecode.BytecodeReader
import shuttle.bytecode.BytecodeWriter

public class ProcedureCall(public val identifier: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ProcedureCall

    internal companion object Codec : InstructionCodec<ProcedureCall> {

        override fun BytecodeWriter.write(value: ProcedureCall) {
            writeShort(value.identifier)
        }

        override fun BytecodeReader.read(): ProcedureCall = ProcedureCall(
            identifier = readShort()
        )
    }
}