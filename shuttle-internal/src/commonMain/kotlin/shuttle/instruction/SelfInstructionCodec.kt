package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

internal abstract class SelfInstructionCodec<I : Instruction>(private val value: I) :
    InstructionCodec<I> {

    override fun BufferWriter.write(value: I) = Unit

    override fun BufferReader.read(): I = value
}