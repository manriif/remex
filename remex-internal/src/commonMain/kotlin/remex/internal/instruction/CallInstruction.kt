package remex.internal.instruction

import remex.internal.bytecode.BufferReader
import remex.internal.bytecode.BufferWriter
import remex.internal.bytecode.Symbols

/**
 * Pops the arguments, the first one on top, calls the function and pushes its result.
 *
 * @property namespace the namespace of the service of the function
 * @property identifier the identifier of the function in its service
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