package shuttle.internal.instruction

import shuttle.internal.bytecode.BufferReader
import shuttle.internal.bytecode.BufferWriter

internal interface InstructionCodec<I : Instruction> {

    fun BufferWriter.write(value: I)

    fun BufferReader.read(): I
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

context(writer: BufferWriter)
internal fun <T : Instruction> InstructionCodec<T>.write(value: T) {
    writer.write(value)
}

context(reader: BufferReader)
internal fun <T : Instruction> InstructionCodec<T>.read(): T = reader.read()