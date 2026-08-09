package shuttle.instruction

import shuttle.bytecode.BytecodeReader
import shuttle.bytecode.BytecodeWriter

internal interface InstructionCodec<I : Instruction> {

    fun BytecodeWriter.write(value: I)

    fun BytecodeReader.read(): I
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

context(writer: BytecodeWriter)
internal fun <T : Instruction> InstructionCodec<T>.write(value: T) {
    writer.write(value)
}

context(reader: BytecodeReader)
internal fun <T : Instruction> InstructionCodec<T>.read(): T = reader.read()