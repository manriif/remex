package remex.internal.instruction

import remex.internal.bytecode.BufferReader
import remex.internal.bytecode.BufferWriter
import remex.internal.bytecode.Symbols

/**
 * How the leaves of an element are rebuilt for a place of a wider type. Kotlin lets a value fill a
 * place of its nullable type, but a nullable model, pair or triple has a presence leaf that the
 * value lacks. Each step reads the next leaf of the element, but [Present], which adds one.
 */
public sealed interface Widening {

    /**
     * Keeps the next leaf.
     */
    public data object Keep : Widening

    /**
     * Adds a present presence leaf, before the leaves of a value that a nullable place holds
     * behind one.
     */
    public data object Present : Widening

    /**
     * Widens the elements of the list or set that the next leaf holds, null staying null.
     *
     * @property element the steps of each element
     */
    public class Elements(public val element: List<Widening>) : Widening

    /**
     * Widens the entries of the map that the next leaf holds, null staying null.
     *
     * @property key the steps of each key
     * @property value the steps of each value
     */
    public class Entries(
        public val key: List<Widening>,
        public val value: List<Widening>
    ) : Widening
}

/**
 * Pops a list, a set or a map and pushes a new one of the same kind, whose elements the
 * [widening] rebuilds. The client gives one where a collection fills a place whose elements are
 * nullable and its own are not, like a `List<User>` given as a `List<User?>`.
 *
 * @property widening [Widening.Elements] for a list or a set, [Widening.Entries] for a map
 */
public class WidenInstruction(public val widening: Widening) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListWiden

    override fun toString(symbols: Symbols?): String = format("Widen the elements")

    internal companion object Codec : InstructionCodec<WidenInstruction> {

        private const val KEEP: Byte = 0
        private const val PRESENT: Byte = 1
        private const val ELEMENTS: Byte = 2
        private const val ENTRIES: Byte = 3

        override fun BufferWriter.write(value: WidenInstruction) {
            writeWidening(value.widening)
        }

        override fun BufferReader.read(): WidenInstruction = WidenInstruction(readWidening())

        private fun BufferWriter.writeWidening(widening: Widening) {
            when (widening) {
                Widening.Keep -> writeByte(KEEP)
                Widening.Present -> writeByte(PRESENT)

                is Widening.Elements -> {
                    writeByte(ELEMENTS)
                    writeSteps(widening.element)
                }

                is Widening.Entries -> {
                    writeByte(ENTRIES)
                    writeSteps(widening.key)
                    writeSteps(widening.value)
                }
            }
        }

        private fun BufferWriter.writeSteps(steps: List<Widening>) {
            writeShort(steps.size.toShort())
            steps.forEach { writeWidening(it) }
        }

        private fun BufferReader.readWidening(): Widening = when (val tag = readByte()) {
            KEEP -> Widening.Keep
            PRESENT -> Widening.Present
            ELEMENTS -> Widening.Elements(readSteps())
            ENTRIES -> Widening.Entries(readSteps(), readSteps())
            else -> throw IllegalArgumentException("Unknown widening $tag")
        }

        private fun BufferReader.readSteps(): List<Widening> = List(readShort().toInt()) {
            readWidening()
        }
    }
}
