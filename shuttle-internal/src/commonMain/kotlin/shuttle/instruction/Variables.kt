package shuttle.instruction

import shuttle.bytecode.BytecodeReader
import shuttle.bytecode.BytecodeWriter
import shuttle.instruction.Path.Companion.readPath
import shuttle.instruction.Path.Companion.writePath

public class VariablePush(public val dataType: DataType) :
    Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.VariablePush

    internal companion object Codec : InstructionCodec<VariablePush> {

        override fun BytecodeWriter.write(value: VariablePush) {
            writeByte(value.dataType.id)
        }

        override fun BytecodeReader.read(): VariablePush = VariablePush(
            dataType = DataType.from(readByte())
        )
    }
}

public class VariableSelect(public val path: Path) :
    Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ValuePull

    internal companion object Codec : InstructionCodec<VariableSelect> {

        override fun BytecodeWriter.write(value: VariableSelect) {
            writePath(value.path)
        }

        override fun BytecodeReader.read(): VariableSelect = VariableSelect(
            path = readPath()
        )
    }
}