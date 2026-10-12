package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public class CallInstruction(
    public val scope: Short,
    public val identifier: Short
) : Instruction() {

    override val instructionId: InstructionId
        get() = Call

    internal companion object Codec : InstructionCodec<CallInstruction> {

        override fun BufferWriter.write(value: CallInstruction) {
            writeShort(value.scope)
            writeShort(value.identifier)
        }

        override fun BufferReader.read(): CallInstruction = CallInstruction(
            scope = readShort(),
            identifier = readShort()
        )
    }
}