package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class StreamInstruction : Instruction()

public class ImportStreamInstruction(public val stream: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamImport

    internal companion object Codec : InstructionCodec<ImportStreamInstruction> {

        override fun BufferWriter.write(value: ImportStreamInstruction) {
            writeShort(value.stream)
        }

        override fun BufferReader.read(): ImportStreamInstruction = ImportStreamInstruction(
            stream = readShort()
        )
    }
}

public class ImportNestedStreamInstruction(public val stream: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamImportNested

    internal companion object Codec : InstructionCodec<ImportNestedStreamInstruction> {

        override fun BufferWriter.write(value: ImportNestedStreamInstruction) {
            writeShort(value.stream)
        }

        override fun BufferReader.read(): ImportNestedStreamInstruction = ImportNestedStreamInstruction(
            stream = readShort()
        )
    }
}

public class ImportCollectorStreamInstruction(public val collector: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamImportCollector

    internal companion object Codec : InstructionCodec<ImportCollectorStreamInstruction> {

        override fun BufferWriter.write(value: ImportCollectorStreamInstruction) {
            writeShort(value.collector)
        }

        override fun BufferReader.read(): ImportCollectorStreamInstruction = ImportCollectorStreamInstruction(
            collector = readShort()
        )
    }
}

public data object OpenStreamInstruction : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamOpen

    internal object Codec : SelfInstructionCodec<OpenStreamInstruction>(OpenStreamInstruction)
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
