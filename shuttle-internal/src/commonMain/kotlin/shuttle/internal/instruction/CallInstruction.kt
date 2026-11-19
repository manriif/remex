package shuttle.internal.instruction

import shuttle.internal.bytecode.BufferReader
import shuttle.internal.bytecode.BufferWriter
import shuttle.internal.bytecode.Symbols

/**
 * Pops the arguments, the first one on top, calls the function and pushes its result.
 */
public class CallInstruction(
    public val namespace: Short,
    public val identifier: Short
) : Instruction() {

    override val instructionId: InstructionId
        get() = Call

    override fun toString(symbols: Symbols?): String =
        format("Call function $identifier of service $namespace", namespace, identifier)

    internal companion object Codec : InstructionCodec<CallInstruction> {

        override fun BufferWriter.write(value: CallInstruction) {
            writeShort(value.namespace)
            writeShort(value.identifier)
        }

        override fun BufferReader.read(): CallInstruction = CallInstruction(
            namespace = readShort(),
            identifier = readShort()
        )
    }
}