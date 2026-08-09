package shuttle.instruction

import shuttle.bytecode.BytecodeReader
import shuttle.bytecode.BytecodeWriter

public class Path(
    public val deepness: Short,
    public val index: Short
) {

    internal companion object  {

        fun BytecodeWriter.writePath(value: Path) {
            writeShort(value.deepness)
            writeShort(value.index)
        }

        fun BytecodeReader.readPath(): Path = Path(
            deepness = readShort(),
            index = readShort()
        )
    }
}