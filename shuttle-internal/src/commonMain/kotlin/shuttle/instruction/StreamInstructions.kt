package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class StreamInstruction : Instruction()

public class OpenStreamInstruction(public val stream: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamOpen

    internal companion object Codec : InstructionCodec<OpenStreamInstruction> {

        override fun BufferWriter.write(value: OpenStreamInstruction) {
            writeShort(value.stream)
        }

        override fun BufferReader.read(): OpenStreamInstruction = OpenStreamInstruction(
            stream = readShort()
        )
    }
}

public class OpenNestedStreamInstruction(public val stream: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamOpenNested

    internal companion object Codec : InstructionCodec<OpenNestedStreamInstruction> {

        override fun BufferWriter.write(value: OpenNestedStreamInstruction) {
            writeShort(value.stream)
        }

        override fun BufferReader.read(): OpenNestedStreamInstruction = OpenNestedStreamInstruction(
            stream = readShort()
        )
    }
}

public data object NextStreamInstruction : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamNext

    internal object Codec : SelfInstructionCodec<NextStreamInstruction>(NextStreamInstruction)
}

public class PullStreamInstruction(public val field: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamPull

    internal companion object Codec : InstructionCodec<PullStreamInstruction> {

        override fun BufferWriter.write(value: PullStreamInstruction) {
            writeShort(value.field)
        }

        override fun BufferReader.read(): PullStreamInstruction = PullStreamInstruction(
            field = readShort()
        )
    }
}

public data object CloseStreamInstruction : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamClose

    internal object Codec : SelfInstructionCodec<CloseStreamInstruction>(CloseStreamInstruction)
}
