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
package remex.internal.session

import remex.internal.codec.decodeList
import remex.internal.codec.encodeCollection
import remex.internal.instruction.Widening
import remex.transport.Reader
import remex.transport.Writer

/**
 * A flow a program returned, which the server runs again at each collection.
 * Its producer starts at the entry, with the locals and inputs it reads, as they were when the
 * program returned. A flow it reads is a closure too.
 * A local holding a variable names it, so the closures sharing it share it again when collected.
 * The capacity is the one the program buffered the flow with, if any. A flow returned where one of
 * nullable values is widens each element it emits, see [Widening].
 *
 * @property entry the instruction index where the producer starts
 * @property locals the locals that the producer reads
 * @property inputs the inputs that the producer reads
 * @property capacity the capacity that the program buffered the flow with, if any
 * @property widening the steps that rebuild each element, if any
 */
public class FlowClosure(
    public val entry: Int,
    public val locals: List<Capture>,
    public val inputs: List<Capture>,
    public val capacity: Int?,
    public val widening: List<Widening>? = null
) {

    /**
     * The value of a local, by its index, and the variable holding it, if any.
     *
     * @property index the index of the local
     * @property leaf the value of the local
     * @property variable the variable that holds the value, if any
     */
    public class Capture(
        public val index: Short,
        public val leaf: Leaf?,
        public val variable: Int? = null
    )

    /**
     * Whether a capture holds a resource, which only the session that sent it resolves.
     */
    public fun holdsResource(): Boolean =
        locals.any { it.leaf.holdsResource() } || inputs.any { it.leaf.holdsResource() }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        /**
         * The collector a collected closure emits to, apart from the collectors of the input.
         */
        public const val COLLECTOR: Short = -1
    }
}

/**
 * Encodes [closure].
 */
public fun Writer.encodeClosure(closure: FlowClosure) {
    writeInt(closure.entry)
    encodeCaptures(closure.locals)
    encodeCaptures(closure.inputs)
    writeBoolean(closure.capacity != null)
    closure.capacity?.let(::writeInt)
    writeBoolean(closure.widening != null)
    closure.widening?.let { encodeSteps(it) }
}

/**
 * Decodes a closure.
 */
public fun Reader.decodeClosure(): FlowClosure = FlowClosure(
    entry = readInt(),
    locals = decodeCaptures(),
    inputs = decodeCaptures(),
    capacity = if (readBoolean()) readInt() else null,
    widening = if (readBoolean()) decodeSteps() else null
)

private fun Writer.encodeSteps(steps: List<Widening>): Unit = encodeCollection(steps) { step ->
    when (step) {
        Widening.Keep -> writeByte(KEEP)
        Widening.Present -> writeByte(PRESENT)

        is Widening.Elements -> {
            writeByte(ELEMENTS)
            encodeSteps(step.element)
        }

        is Widening.Entries -> {
            writeByte(ENTRIES)
            encodeSteps(step.key)
            encodeSteps(step.value)
        }
    }
}

private fun Reader.decodeSteps(): List<Widening> = decodeList {
    when (val tag = readByte()) {
        KEEP -> Widening.Keep
        PRESENT -> Widening.Present
        ELEMENTS -> Widening.Elements(decodeSteps())
        ENTRIES -> Widening.Entries(decodeSteps(), decodeSteps())
        else -> throw IllegalArgumentException("Unknown widening $tag")
    }
}

private const val KEEP: Byte = 0
private const val PRESENT: Byte = 1
private const val ELEMENTS: Byte = 2
private const val ENTRIES: Byte = 3

private fun Writer.encodeCaptures(captures: List<FlowClosure.Capture>) =
    encodeCollection(captures) { capture ->
        writeShort(capture.index)
        encodeLeaf(capture.leaf)
        writeBoolean(capture.variable != null)
        capture.variable?.let(::writeInt)
    }

private fun Reader.decodeCaptures(): List<FlowClosure.Capture> = decodeList {
    FlowClosure.Capture(
        index = readShort(),
        leaf = decodeLeaf(),
        variable = if (readBoolean()) readInt() else null
    )
}
