package shuttle.instruction

import shuttle.bytecode.BytecodeReader
import shuttle.bytecode.BytecodeWriter
import shuttle.instruction.VariablePath.Companion.readPath
import shuttle.instruction.VariablePath.Companion.writePath

public class VariableDeclare(public val dataType: DataType) :
    Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.VariableDeclare

    internal companion object Codec : InstructionCodec<VariableDeclare> {

        override fun BytecodeWriter.write(value: VariableDeclare) {
            writeByte(value.dataType.id)
        }

        override fun BytecodeReader.read(): VariableDeclare = VariableDeclare(
            dataType = DataType.from(readByte())
        )
    }
}

public class VariableLoad(public val path: VariablePath) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.VariableLoad

    internal object Codec : InstructionCodec<VariableLoad> {

        override fun BytecodeWriter.write(value: VariableLoad) {
            writePath(value.path)
        }

        override fun BytecodeReader.read(): VariableLoad = VariableLoad(
            path = readPath()
        )
    }
}

public class VariableStore(public val path: VariablePath) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.VariableStore

    internal object Codec : InstructionCodec<VariableStore> {

        override fun BytecodeWriter.write(value: VariableStore) {
            writePath(value.path)
        }

        override fun BytecodeReader.read(): VariableStore = VariableStore(
            path = readPath()
        )
    }
}

public class VariablePull(
    public val identifier: Short,
    public val path: VariablePath
) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.VariablePull

    internal companion object Codec : InstructionCodec<VariablePull> {

        override fun BytecodeWriter.write(value: VariablePull) {
            writeShort(value.identifier)
            writePath(value.path)
        }

        override fun BytecodeReader.read(): VariablePull = VariablePull(
            identifier = readShort(),
            path = readPath()
        )
    }
}

public class VariablePush(
    public val identifier: Short,
    public val path: VariablePath
) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.VariablePush

    internal companion object Codec : InstructionCodec<VariablePush> {

        override fun BytecodeWriter.write(value: VariablePush) {
            writeShort(value.identifier)
            writePath(value.path)
        }

        override fun BytecodeReader.read(): VariablePush = VariablePush(
            identifier = readShort(),
            path = readPath()
        )
    }
}