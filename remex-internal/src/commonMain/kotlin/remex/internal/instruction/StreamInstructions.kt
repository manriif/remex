/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.internal.instruction

import remex.internal.bytecode.BufferReader
import remex.internal.bytecode.BufferWriter
import remex.internal.bytecode.Symbols

/**
 * The instructions that produce, collect and emit flows.
 */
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
 * Pushes a flow of the next instructions and continues at the end index. Each collection runs
 * them as a producer task, from a copy of the current frame, with the collector handle on its
 * stack. A stepped producer emits only from its own task, so its collection runs it in place, one
 * element at a time.
 *
 * @property endIndex the instruction index after the producer
 * @property stepped whether the producer emits only from its own task, so that its collection runs
 * it in place
 */
public class ProduceStreamInstruction(
    public val endIndex: Short,
    public val stepped: Boolean
) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamProduce

    override fun toString(symbols: Symbols?): String {
        val end = symbols.labelName(endIndex)
        val run = if (stepped) "stepped by its collection" else "run apart"

        val description = "Create a flow of the next instructions, $run, then continue at $end"

        return format(description, endIndex, stepped)
    }

    internal companion object Codec : InstructionCodec<ProduceStreamInstruction> {

        override fun BufferWriter.write(value: ProduceStreamInstruction) {
            writeShort(value.endIndex)
            writeByte(if (value.stepped) 1 else 0)
        }

        override fun BufferReader.read(): ProduceStreamInstruction = ProduceStreamInstruction(
            endIndex = readShort(),
            stepped = readByte() != 0.toByte()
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
 * Suspends until the next element of the collection in a local. Writes its handle, or null at the
 * end, to the element local, then continues at the instruction index when there was one.
 *
 * @property collection the local of the collection
 * @property element the local that receives the handle of the element
 * @property index the instruction index to continue at when there was an element
 */
public class NextStreamInstruction(
    public val collection: Short,
    public val element: Short,
    public val index: Short
) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamNext

    override fun toString(symbols: Symbols?): String {
        val description = "Wait for the next element of ${symbols.localName(collection)} into " +
                "${symbols.localName(element)}, then jump to ${symbols.labelName(index)} if any"

        return format(description, "L$collection", "L$element", index)
    }

    internal companion object Codec : InstructionCodec<NextStreamInstruction> {

        override fun BufferWriter.write(value: NextStreamInstruction) {
            writeShort(value.collection)
            writeShort(value.element)
            writeShort(value.index)
        }

        override fun BufferReader.read(): NextStreamInstruction = NextStreamInstruction(
            collection = readShort(),
            element = readShort(),
            index = readShort()
        )
    }
}

/**
 * Pops an element handle and pushes its field at the index.
 *
 * @property field the index of the field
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
 * Pushes the field at the index of the element whose handle is in the local.
 *
 * @property local the local of the handle of the element
 * @property field the index of the field
 */
public class PullLocalStreamInstruction(
    public val local: Short,
    public val field: Short
) : StreamInstruction() {

    override val instructionId: InstructionId
        get() = StreamPullLocal

    override fun toString(symbols: Symbols?): String =
        format("Read field $field of the element in ${symbols.localName(local)}", "L$local", field)

    internal companion object Codec : InstructionCodec<PullLocalStreamInstruction> {

        override fun BufferWriter.write(value: PullLocalStreamInstruction) {
            writeShort(value.local)
            writeShort(value.field)
        }

        override fun BufferReader.read(): PullLocalStreamInstruction =
            PullLocalStreamInstruction(local = readShort(), field = readShort())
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
}
