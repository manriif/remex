package shuttle.instruction

import shuttle.bytecode.BytecodeReader
import shuttle.bytecode.BytecodeWriter
import shuttle.instruction.Path.Companion.readPath
import shuttle.instruction.Path.Companion.writePath

public class ValuePull(
    public val id: Int,
    public val path: Path
) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ValuePull

    internal companion object Codec : InstructionCodec<ValuePull> {

        override fun BytecodeWriter.write(value: ValuePull) {
            writeInt(value.id)
            writePath(value.path)
        }

        override fun BytecodeReader.read(): ValuePull = ValuePull(
            id = readInt(),
            path = readPath()
        )
    }
}

public class ValuePush(
    public val id: Int,
    public val path: Path
) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ValuePush

    internal companion object Codec : InstructionCodec<ValuePush> {

        override fun BytecodeWriter.write(value: ValuePush) {
            writeInt(value.id)
            writePath(value.path)
        }

        override fun BytecodeReader.read(): ValuePush = ValuePush(
            id = readInt(),
            path = readPath()
        )
    }
}