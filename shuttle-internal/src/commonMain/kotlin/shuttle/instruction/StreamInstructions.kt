package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter
import shuttle.bytecode.Symbols

public sealed class StreamInstruction : Instruction()

/**
 * Pushes the handle of the imported flow at the index.
 */
public class ImportStreamInstruction(public val stream: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamImport

    override fun toString(symbols: Symbols?): String =
        format("Import flow $stream", stream)

    internal companion object Codec : InstructionCodec<ImportStreamInstruction> {

        override fun BufferWriter.write(value: ImportStreamInstruction) {
            writeShort(value.stream)
        }

        override fun BufferReader.read(): ImportStreamInstruction = ImportStreamInstruction(
            stream = readShort()
        )
    }
}

/**
 * Pops an element, then its collection, and pushes the handle of the nested flow at the index.
 */
public class ImportNestedStreamInstruction(public val stream: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamImportNested

    override fun toString(symbols: Symbols?): String =
        format("Import the nested flow $stream of the element", stream)

    internal companion object Codec : InstructionCodec<ImportNestedStreamInstruction> {

        override fun BufferWriter.write(value: ImportNestedStreamInstruction) {
            writeShort(value.stream)
        }

        override fun BufferReader.read(): ImportNestedStreamInstruction =
            ImportNestedStreamInstruction(stream = readShort())
    }
}

/**
 * Pushes the handle of the client flow collector at the index.
 */
public class ImportCollectorStreamInstruction(public val collector: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamImportCollector

    override fun toString(symbols: Symbols?): String =
        format("Import flow collector $collector", collector)

    internal companion object Codec : InstructionCodec<ImportCollectorStreamInstruction> {

        override fun BufferWriter.write(value: ImportCollectorStreamInstruction) {
            writeShort(value.collector)
        }

        override fun BufferReader.read(): ImportCollectorStreamInstruction =
            ImportCollectorStreamInstruction(collector = readShort())
    }
}

/**
 * Starts a producer task at the next instruction with a copy of the current frame.
 * Its operand stack holds the collector handle of a new channel.
 * The current task pushes the flow handle of the channel and continues at the end index.
 */
public class ProduceStreamInstruction(public val endIndex: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamProduce

    override fun toString(symbols: Symbols?): String {
        val end = symbols.labelName(endIndex)
        return format("Produce a flow in a new task, then continue at $end", endIndex)
    }

    internal companion object Codec : InstructionCodec<ProduceStreamInstruction> {

        override fun BufferWriter.write(value: ProduceStreamInstruction) {
            writeShort(value.endIndex)
        }

        override fun BufferReader.read(): ProduceStreamInstruction = ProduceStreamInstruction(
            endIndex = readShort()
        )
    }
}

/**
 * Pops the element fields, the first one on top like call arguments, then a collector handle.
 * Emits the element and suspends until it is queued for the collector.
 */
public class EmitStreamInstruction(public val fields: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamEmit

    override fun toString(symbols: Symbols?): String =
        format("Emit the element", fields)

    internal companion object Codec : InstructionCodec<EmitStreamInstruction> {

        override fun BufferWriter.write(value: EmitStreamInstruction) {
            writeShort(value.fields)
        }

        override fun BufferReader.read(): EmitStreamInstruction = EmitStreamInstruction(
            fields = readShort()
        )
    }
}

/**
 * Pops a flow handle and pushes a new collection.
 */
public data object OpenStreamInstruction : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamOpen

    override fun toString(symbols: Symbols?): String =
        format("Start collecting the flow")

    internal object Codec : SelfInstructionCodec<OpenStreamInstruction>(OpenStreamInstruction)
}

/**
 * Pops a collection, suspends until its next element, and pushes whether it has one.
 * Then pushes the element.
 */
public data object NextStreamInstruction : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamNext

    override fun toString(symbols: Symbols?): String =
        format("Wait for the next element")

    internal object Codec : SelfInstructionCodec<NextStreamInstruction>(NextStreamInstruction)
}

/**
 * Pops an element, then its collection, and pushes the field at the index.
 */
public class PullStreamInstruction(public val field: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamPull

    override fun toString(symbols: Symbols?): String =
        format("Read field $field of the element", field)

    internal companion object Codec : InstructionCodec<PullStreamInstruction> {

        override fun BufferWriter.write(value: PullStreamInstruction) {
            writeShort(value.field)
        }

        override fun BufferReader.read(): PullStreamInstruction = PullStreamInstruction(
            field = readShort()
        )
    }
}

/**
 * Pops a collection and closes it. Closing before the end of a channel cancels its producer.
 */
public data object CloseStreamInstruction : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamClose

    override fun toString(symbols: Symbols?): String =
        format("Stop collecting the flow")

    internal object Codec : SelfInstructionCodec<CloseStreamInstruction>(CloseStreamInstruction)
}
