package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public class ProcedureCall(
    public val scope: ProcedureScope,
    public val identifier: Short
) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ProcedureCall

    internal companion object Codec : InstructionCodec<ProcedureCall> {

        override fun BufferWriter.write(value: ProcedureCall) {
            writeByte(value.scope.id)
            writeShort(value.identifier)
        }

        override fun BufferReader.read(): ProcedureCall = ProcedureCall(
            scope = ProcedureScope.from(readByte()),
            identifier = readShort()
        )
    }
}