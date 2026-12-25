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

import remex.internal.codec.Codec
import remex.internal.codec.decode
import remex.internal.codec.decodeList
import remex.internal.codec.encode
import remex.internal.codec.encodeCollection
import remex.internal.codec.readSize
import remex.internal.value.ValueType
import remex.transport.Reader
import remex.transport.Writer
import kotlin.LazyThreadSafetyMode.PUBLICATION

/**
 * How a leaf crosses without its type, which the program gives both sides once: a nullable leaf
 * starts with its presence, then comes the value alone. A collection, a map, a sealed value or a
 * flow holds elements, each laid out by the element layout at its place in the table, so a model
 * may hold itself through them. An absent optional model sends none of its leaves.
 */
public sealed class Layout(

    /**
     * Whether the leaf may be `null`, and so starts with its presence.
     */
    public val nullable: Boolean
) {

    /**
     * A builtin value.
     *
     * @property type the builtin type of the value
     */
    public class Value(public val type: ValueType.Builtin<*>, nullable: Boolean) : Layout(nullable)

    /**
     * A resource, by the id its session gives it.
     */
    public class Resource(nullable: Boolean) : Layout(nullable)

    /**
     * A list, an array or a set.
     *
     * @property kind the kind of collection
     * @property element the place of the layout of its elements in the table
     */
    public class Elements(
        public val kind: ValueType.Elements,
        public val element: Short,
        nullable: Boolean
    ) : Layout(nullable)

    /**
     * Each entry is its key, then its value.
     *
     * @property key the place of the layout of its keys in the table
     * @property value the place of the layout of its values in the table
     */
    public class Map(public val key: Short, public val value: Short, nullable: Boolean) :
        Layout(nullable)

    /**
     * The case, then the fields of that case. The cases follow each other from the first. A single
     * case, like the one group of the value of a type parameter, sends no case.
     *
     * @property first the first case
     * @property cases the place of the layout of each case in the table, from [first]
     */
    public class Sealed(
        public val first: Short,
        public val cases: List<Short>,
        nullable: Boolean
    ) : Layout(nullable)

    /**
     * A flow leaving the server: the closure of its producer, or the collection it reads.
     */
    public class Flow(public val element: Short, nullable: Boolean) : Layout(nullable)

    /**
     * The presence of an optional model, followed by its leaves, which it sends only when present.
     */
    public class Presence(public val leaves: Short) : Layout(nullable = true)

    ///////////////////////////////////////////////////////////////////////////
    // Codec
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<Layout> {

        private const val VALUE: Byte = 0
        private const val RESOURCE: Byte = 1
        private const val ELEMENTS: Byte = 2
        private const val MAP: Byte = 3
        private const val SEALED: Byte = 4
        private const val FLOW: Byte = 5
        private const val PRESENCE: Byte = 6

        override fun Writer.encode(value: Layout) {
            val kind = when (value) {
                is Value -> VALUE
                is Resource -> RESOURCE
                is Elements -> ELEMENTS
                is Map -> MAP
                is Sealed -> SEALED
                is Flow -> FLOW
                is Presence -> PRESENCE
            }

            writeByte(kind)
            writeBoolean(value.nullable)

            when (value) {
                is Value -> ValueType.BuiltinCodec.encode(this, value.type)
                is Resource -> Unit

                is Elements -> {
                    writeBoolean(value.kind == ValueType.OfSet)
                    writeShort(value.element)
                }

                is Map -> {
                    writeShort(value.key)
                    writeShort(value.value)
                }

                is Sealed -> {
                    writeShort(value.first)
                    encodeCollection(value.cases) { writeShort(it) }
                }

                is Flow -> writeShort(value.element)
                is Presence -> writeShort(value.leaves)
            }
        }

        override fun Reader.decode(): Layout {
            val kind = readByte()
            val nullable = readBoolean()

            return when (kind) {
                VALUE -> Value(ValueType.BuiltinCodec.decode(this), nullable)
                RESOURCE -> Resource(nullable)

                ELEMENTS -> Elements(
                    kind = if (readBoolean()) ValueType.OfSet else ValueType.OfList,
                    element = readShort(),
                    nullable = nullable
                )

                MAP -> Map(readShort(), readShort(), nullable)
                SEALED -> Sealed(readShort(), decodeList { readShort() }, nullable)
                FLOW -> Flow(readShort(), nullable)
                PRESENCE -> Presence(readShort())
                else -> error("Unknown layout $kind")
            }
        }
    }
}

/**
 * The leaves of an element in field order, each by its layout, then the elements of its nested
 * flows by their place among them, which a flow of the client serves apart.
 */
public class ElementLayout(public val leaves: List<Layout>, public val streams: List<Short>)

/**
 * The element layouts of a program by their place, which every layout points into.
 */
public class LayoutTable(private val elements: List<ElementLayout>) {

    init {
        elements.forEach { element ->
            element.leaves.forEach(::check)
            element.streams.forEach(::check)
        }
    }

    /**
     * Fails for a place out of the table.
     */
    public fun check(element: Short) {
        require(element.toInt() in elements.indices) { "Layout $element does not exist" }
    }

    /**
     * Fails for a layout pointing out of the table.
     */
    public fun check(layout: Layout) {
        when (layout) {
            is Layout.Value, is Layout.Resource, is Layout.Presence -> Unit
            is Layout.Elements -> check(layout.element)

            is Layout.Map -> {
                check(layout.key)
                check(layout.value)
            }

            is Layout.Sealed -> layout.cases.forEach { check(it) }
            is Layout.Flow -> check(layout.element)
        }
    }

    /**
     * The layouts of the leaves of the element.
     */
    public fun leaves(element: Short): List<Layout> = elements[element.toInt()].leaves

    /**
     * Whether the element holds nested flows.
     */
    public fun nests(element: Short): Boolean = elements[element.toInt()].streams.isNotEmpty()

    // Which elements may hold a resource, which may hold a flow, and which hold builtin values
    // only, found once.
    private val resourceful by lazy(PUBLICATION) { reaching { it is Layout.Resource } }
    private val flowing by lazy(PUBLICATION) { reaching { it is Layout.Flow } }

    private val flat by lazy(PUBLICATION) {
        BooleanArray(elements.size) { index ->
            elements[index].leaves.all { it is Layout.Value || it is Layout.Presence }
        }
    }

    /**
     * Whether a leaf of the layout may hold a resource, in the elements that it holds too.
     */
    public fun holdsResource(layout: Layout): Boolean =
        layout is Layout.Resource || layout.held().any { resourceful[it.toInt()] }

    /**
     * Whether the element may hold a resource, like a leaf of [holdsResource].
     */
    public fun holdsResource(element: Short): Boolean = resourceful[element.toInt()]

    /**
     * Whether the leaves of the element are builtin values only.
     */
    public fun isFlat(element: Short): Boolean = flat[element.toInt()]

    /**
     * Whether the element holds no flow, in the elements that it holds too, so it can be copied
     * as it came, see [copyElement].
     */
    public fun isPlain(element: Short): Boolean = !flowing[element.toInt()]

    /**
     * Whether a leaf of the layout holds no flow, like an element of [isPlain].
     */
    public fun isPlain(layout: Layout): Boolean =
        layout !is Layout.Flow && layout.held().none { flowing[it.toInt()] }

    /**
     * Copies an element as it came, laid out by the element layout at the place [element], for a
     * later read. Only a plain element is copied, see [isPlain].
     */
    public fun copyElement(reader: Reader, writer: Writer, element: Short) {
        val layouts = leaves(element)
        var index = 0

        while (index < layouts.size) {
            val layout = layouts[index++]

            // An absent optional model sends none of the leaves that it holds.
            if (!copy(reader, writer, layout) && layout is Layout.Presence) {
                check(layout.leaves in 0..layouts.size - index) {
                    "An optional model holds ${layout.leaves} leaves, fewer follow it"
                }

                index += layout.leaves
            }
        }
    }

    // Copies a leaf, and tells whether it is present.
    private fun copy(reader: Reader, writer: Writer, layout: Layout): Boolean {
        if (layout.nullable) {
            val present = reader.readBoolean()
            writer.writeBoolean(present)

            if (!present) {
                return false
            }
        }

        when (layout) {
            is Layout.Value -> copy(reader, writer, layout.type)
            is Layout.Resource -> writer.writeLong(reader.readLong())
            is Layout.Elements -> copyElements(reader, writer, layout.element)

            is Layout.Map -> {
                val size = reader.readSize()
                writer.writeInt(size)

                repeat(size) {
                    copyElement(reader, writer, layout.key)
                    copyElement(reader, writer, layout.value)
                }
            }

            is Layout.Sealed -> {
                val case = if (layout.cases.size > 1) {
                    reader.readShort().also(writer::writeShort)
                } else {
                    layout.first
                }

                val element = layout.cases.getOrNull(case - layout.first)
                    ?: error("Case $case is not one of the sealed class")

                copyElement(reader, writer, element)
            }

            is Layout.Flow -> error("A flow is not copied")
            is Layout.Presence -> Unit
        }

        return true
    }

    private fun copyElements(reader: Reader, writer: Writer, element: Short) {
        val size = reader.readSize()
        writer.writeInt(size)

        repeat(size) { copyElement(reader, writer, element) }
    }

    // The most frequent types first.
    private fun copy(reader: Reader, writer: Writer, type: ValueType.Builtin<*>) {
        when (type) {
            ValueType.OfInt -> writer.writeInt(reader.readInt())
            ValueType.OfString -> writer.writeString(reader.readString())
            ValueType.OfLong -> writer.writeLong(reader.readLong())
            ValueType.OfBoolean -> writer.writeBoolean(reader.readBoolean())
            ValueType.OfDouble -> writer.writeDouble(reader.readDouble())
            ValueType.OfFloat -> writer.writeFloat(reader.readFloat())
            ValueType.OfByte -> writer.writeByte(reader.readByte())
            ValueType.OfShort -> writer.writeShort(reader.readShort())
            ValueType.OfChar -> writer.writeChar(reader.readChar())
            ValueType.OfByteArray -> writer.writeByteArray(reader.readByteArray())
        }
    }

    // The elements that hold a matching leaf, or an element that does, down to any depth.
    private fun reaching(match: (Layout) -> Boolean): BooleanArray {
        val reached = BooleanArray(elements.size) { elements[it].leaves.any(match) }

        do {
            var grew = false

            elements.forEachIndexed { index, element ->
                if (!reached[index]) {
                    val held = element.leaves.flatMap { it.held() } + element.streams

                    if (held.any { reached[it.toInt()] }) {
                        reached[index] = true
                        grew = true
                    }
                }
            }
        } while (grew)

        return reached
    }

    // The elements that a leaf of the layout holds.
    private fun Layout.held(): List<Short> = when (this) {
        is Layout.Value, is Layout.Resource, is Layout.Presence -> emptyList()
        is Layout.Elements -> listOf(element)
        is Layout.Map -> listOf(key, value)
        is Layout.Sealed -> cases
        is Layout.Flow -> listOf(element)
    }

    /**
     * The element layout of a nested flow of the element, by its place among them.
     */
    public fun nested(element: Short, position: Int): Short =
        requireNotNull(elements[element.toInt()].streams.getOrNull(position)) {
            "Layout $element has no nested flow at $position"
        }

    ///////////////////////////////////////////////////////////////////////////
    // Codec
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<LayoutTable> {

        override fun Writer.encode(value: LayoutTable): Unit =
            encodeCollection(value.elements) { element ->
                encodeCollection(element.leaves) { Layout.encode(this, it) }
                encodeCollection(element.streams) { writeShort(it) }
            }

        override fun Reader.decode(): LayoutTable = LayoutTable(
            decodeList {
                ElementLayout(
                    leaves = decodeList { Layout.decode(this) },
                    streams = decodeList { readShort() }
                )
            }
        )
    }
}

/**
 * The element layouts of a callback: its values, then its result.
 */
public class CallbackLayouts(public val values: Short, public val result: Short)

/**
 * The local an input goes to, and its layout.
 */
public class InputLayout(public val local: Short, public val layout: Layout)

/**
 * How the values of a program cross: its inputs in the order an invocation sends them, the layout
 * of each local holding an export, then the element layouts of each flow and collector of the
 * input, and of each callback.
 *
 * @property table the element layouts that the other layouts point into
 * @property inputs the inputs, in the order that an invocation sends them
 * @property exports the layout of each local that holds an export
 * @property streams the element layout of each flow of the input
 * @property collectors the element layout of each collector of the input
 * @property callbacks the element layouts of each callback of the input
 */
public class ProgramLayouts(
    public val table: LayoutTable,
    public val inputs: List<InputLayout>,
    public val exports: Map<Short, Layout>,
    public val streams: List<Short>,
    public val collectors: List<Short>,
    public val callbacks: List<CallbackLayouts>
) {

    init {
        inputs.forEach { table.check(it.layout) }
        exports.values.forEach(table::check)
        streams.forEach(table::check)
        collectors.forEach(table::check)

        callbacks.forEach { callback ->
            table.check(callback.values)
            table.check(callback.result)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Codec
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<ProgramLayouts> {

        override fun Writer.encode(value: ProgramLayouts) {
            LayoutTable.encode(this, value.table)

            encodeCollection(value.inputs) { input ->
                writeShort(input.local)
                Layout.encode(this, input.layout)
            }

            encodeCollection(value.exports.entries) { [index, layout] ->
                writeShort(index)
                Layout.encode(this, layout)
            }

            encodeCollection(value.streams) { writeShort(it) }
            encodeCollection(value.collectors) { writeShort(it) }

            encodeCollection(value.callbacks) { callback ->
                writeShort(callback.values)
                writeShort(callback.result)
            }
        }

        override fun Reader.decode(): ProgramLayouts = ProgramLayouts(
            table = LayoutTable.decode(this),
            inputs = decodeList { InputLayout(readShort(), Layout.decode(this)) },
            exports = decodeList { readShort() to Layout.decode(this) }.toMap(),
            streams = decodeList { readShort() },
            collectors = decodeList { readShort() },
            callbacks = decodeList { CallbackLayouts(readShort(), readShort()) }
        )
    }
}
