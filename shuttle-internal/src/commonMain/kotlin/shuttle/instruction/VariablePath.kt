package shuttle.instruction

import shuttle.bytecode.BytecodeReader
import shuttle.bytecode.BytecodeWriter

public class VariablePath(
    public val deepness: Short,
    public val slot: Short
) {

    internal companion object  {

        fun BytecodeWriter.writePath(value: VariablePath) {
            writeShort(value.deepness)
            writeShort(value.slot)
        }

        fun BytecodeReader.readPath(): VariablePath = VariablePath(
            deepness = readShort(),
            slot = readShort()
        )
    }
}