package shuttle.internal.instruction

import shuttle.internal.bytecode.BufferReader
import shuttle.internal.bytecode.BufferWriter
import shuttle.internal.bytecode.Symbols

public sealed class StreamInstruction : Instruction()

/**
 * Pushes the handle of the imported flow at the index.
 */
public class ImportStreamInstruction(public val stream: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamImport

    override fun toString(symbols: Symbols?): String =
        format("Import flow $stream", stream)

    internal companion object Codec : ShortOperandCodec<ImportStreamInstruction>(
        operand = ImportStreamInstruction::stream,
        instantiate = ::ImportStreamInstruction
    )
}

/**
 * Pops an element handle and pushes the handle of its nested flow at the index.
 */
public class ImportNestedStreamInstruction(public val stream: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamImportNested

    override fun toString(symbols: Symbols?): String =
        format("Import the nested flow $stream of the element", stream)

    internal companion object Codec : ShortOperandCodec<ImportNestedStreamInstruction>(
        operand = ImportNestedStreamInstruction::stream,
        instantiate = ::ImportNestedStreamInstruction
    )
}

/**
 * Pushes the handle of the client flow collector at the index.
 */
public class ImportCollectorStreamInstruction(public val collector: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamImportCollector

    override fun toString(symbols: Symbols?): String =
        format("Import flow collector $collector", collector)

    internal companion object Codec : ShortOperandCodec<ImportCollectorStreamInstruction>(
        operand = ImportCollectorStreamInstruction::collector,
        instantiate = ::ImportCollectorStreamInstruction
    )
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
        return format("Create a flow of the next instructions, then continue at $end", endIndex)
    }

    internal companion object Codec : ShortOperandCodec<ProduceStreamInstruction>(
        operand = ProduceStreamInstruction::endIndex,
        instantiate = ::ProduceStreamInstruction
    )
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

    internal companion object Codec : ShortOperandCodec<EmitStreamInstruction>(
        operand = EmitStreamInstruction::fields,
        instantiate = ::EmitStreamInstruction
    )
}

/**
 * Pops a flow handle and pushes the handle of the same flow, whose producer runs up to the capacity
 * ahead of its collection, like Kotlin's buffer. The capacity is Kotlin's, `BUFFERED` included.
 */
public class BufferStreamInstruction(public val capacity: Int) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamBuffer

    override fun toString(symbols: Symbols?): String =
        format("Buffer the flow with capacity $capacity", capacity)

    internal companion object Codec : InstructionCodec<BufferStreamInstruction> {

        override fun BufferWriter.write(value: BufferStreamInstruction) {
            writeInt(value.capacity)
        }

        override fun BufferReader.read(): BufferStreamInstruction = BufferStreamInstruction(
            capacity = readInt()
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
}

/**
 * Pops a collection, suspends until its next element, and pushes whether it has one.
 * Then pushes the element handle, or null at the end.
 */
public data object NextStreamInstruction : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamNext

    override fun toString(symbols: Symbols?): String =
        format("Wait for the next element")
}

/**
 * Pops an element handle and pushes its field at the index.
 */
public class PullStreamInstruction(public val field: Short) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamPull

    override fun toString(symbols: Symbols?): String =
        format("Read field $field of the element", field)

    internal companion object Codec : ShortOperandCodec<PullStreamInstruction>(
        operand = PullStreamInstruction::field,
        instantiate = ::PullStreamInstruction
    )
}

/**
 * Pops a collection and closes it. Closing before the end of a channel cancels its producer.
 */
public data object CloseStreamInstruction : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamClose

    override fun toString(symbols: Symbols?): String =
        format("Stop collecting the flow")
}
