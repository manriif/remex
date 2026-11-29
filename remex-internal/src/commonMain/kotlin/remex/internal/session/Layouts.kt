package remex.internal.session

import remex.internal.codec.Codec
import remex.internal.codec.decode
import remex.internal.codec.decodeList
import remex.internal.codec.encode
import remex.internal.codec.encodeCollection
import remex.internal.value.Value
import remex.internal.value.ValueType
import remex.transport.Reader
import remex.transport.Writer

/**
 * How a leaf crosses without its type, which the program gives both sides once: a nullable leaf
 * starts with its presence, then comes the value alone. A collection, a map, a sealed value or a
 * flow holds elements, each laid out by the element layout at its place in the table, so a model
 * may hold itself through them. An absent optional model sends none of its leaves.
 */
public sealed class Layout {

    /**
     * Whether the leaf may be `null`, and so starts with its presence.
     */
    public abstract val nullable: Boolean

    /**
     * A builtin value.
     *
     * @property type the builtin type of the value
     */
    public class Value(
        public val type: ValueType.Builtin<*>,
        override val nullable: Boolean
    ) : Layout()

    /**
     * A resource, by the id its session gives it.
     */
    public class Resource(override val nullable: Boolean) : Layout()

    /**
     * A list, an array or a set.
     *
     * @property kind the kind of collection
     * @property element the place of the layout of its elements in the table
     */
    public class Elements(
        public val kind: ValueType.Elements,
        public val element: Short,
        override val nullable: Boolean
    ) : Layout()

    /**
     * Each entry is its key, then its value.
     *
     * @property key the place of the layout of its keys in the table
     * @property value the place of the layout of its values in the table
     */
    public class Map(
        public val key: Short,
        public val value: Short,
        override val nullable: Boolean
    ) : Layout()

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
        override val nullable: Boolean
    ) : Layout()

    /**
     * A flow leaving the server: the closure of its producer, or the collection it reads.
     */
    public class Flow(public val element: Short, override val nullable: Boolean) : Layout()

    /**
     * The presence of an optional model, followed by its leaves, which it sends only when present.
     */
    public class Presence(public val leaves: Short) : Layout() {

        override val nullable: Boolean
            get() = true
    }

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
 * The leaves of an element in field order, then the elements of its nested flows by their place
 * among them, which a flow of the client serves apart. A typed element carries the type of each
 * leaf, where the layouts of a model holding itself are not known, and so do its nested flows.
 */
public sealed class ElementLayout {

    /**
     * An element whose leaves cross alone, each by its layout.
     */
    public class Untyped(
        public val leaves: List<Layout>,
        public val streams: List<Short>
    ) : ElementLayout()

    /**
     * An element whose leaves cross each with its type.
     */
    public data object Typed : ElementLayout()
}

/**
 * The element layouts of a program by their place, which every layout points into.
 */
public class LayoutTable(private val elements: List<ElementLayout>) {

    init {
        elements.forEach { element ->
            if (element is ElementLayout.Untyped) {
                element.leaves.forEach(::check)
                element.streams.forEach(::check)
            }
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
     * The element layout of a nested flow of the element, by its place among them.
     */
    public fun nested(element: Short, position: Int): Short =
        when (val layout = elements[element.toInt()]) {
            is ElementLayout.Untyped -> requireNotNull(layout.streams.getOrNull(position)) {
                "Layout $element has no nested flow at $position"
            }

            ElementLayout.Typed -> element
        }

    ///////////////////////////////////////////////////////////////////////////
    // Leaves
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Fails for a leaf that does not fit its layout.
     */
    public fun encode(writer: Writer, leaf: Leaf?, layout: Layout) {
        if (layout.nullable) {
            writer.writeBoolean(leaf != null)
        }

        if (leaf == null) {
            check(layout.nullable) { "A leaf that is not nullable is null" }
            return
        }

        when (layout) {
            is Layout.Value -> {
                val builtin = (leaf as? Leaf.OfValue)?.builtin?.takeIf { it.type == layout.type }
                    ?: mismatch("${layout.type}", leaf)

                @Suppress("UNCHECKED_CAST")
                (builtin.type as ValueType<Any>).encode(writer, builtin.value)
            }

            is Layout.Resource -> {
                val resource = leaf as? Leaf.OfResource ?: mismatch("resource", leaf)
                ValueType.OfResource.encode(writer, resource.id)
            }

            is Layout.Elements -> encodeElements(writer, leaf, layout.element)

            is Layout.Map -> {
                val entries = (leaf as? Leaf.OfMap)?.entries ?: mismatch("map", leaf)

                writer.encodeCollection(entries) { (key, value) ->
                    encodeElement(this, key, layout.key)
                    encodeElement(this, value, layout.value)
                }
            }

            is Layout.Sealed -> {
                val sealed = leaf as? Leaf.OfSealed ?: mismatch("sealed", leaf)
                val case = layout.case(sealed.case)

                if (layout.cases.size > 1) {
                    writer.writeShort(sealed.case)
                }

                encodeElement(writer, sealed.leaves, case)
            }

            // A flow leaves the server as its closure, or as the collection it reads.
            is Layout.Flow -> {
                writer.writeBoolean(leaf is Leaf.OfFlow)

                if (leaf is Leaf.OfFlow) {
                    writer.encodeClosure(leaf.closure)
                } else {
                    encodeElements(writer, leaf, layout.element)
                }
            }

            // The presence says it all.
            is Layout.Presence -> Unit
        }
    }

    /**
     * Decodes a leaf by its [layout].
     */
    public fun decode(reader: Reader, layout: Layout): Leaf? {
        if (layout.nullable && !reader.readBoolean()) {
            return null
        }

        return when (layout) {
            is Layout.Value -> Leaf.OfValue(layout.type.decodeValue(reader))
            is Layout.Resource -> Leaf.OfResource(ValueType.OfResource.decode(reader))

            is Layout.Elements -> {
                val elements = decodeElements(reader, layout.element)
                if (layout.kind == ValueType.OfSet) Leaf.OfSet(elements) else Leaf.OfList(elements)
            }

            is Layout.Map -> Leaf.OfMap(
                reader.decodeList {
                    decodeElement(this, layout.key) to decodeElement(this, layout.value)
                }
            )

            is Layout.Sealed -> {
                val case = if (layout.cases.size > 1) reader.readShort() else layout.first
                Leaf.OfSealed(case, decodeElement(reader, layout.case(case)))
            }

            is Layout.Flow -> if (reader.readBoolean()) {
                Leaf.OfFlow(reader.decodeClosure())
            } else {
                Leaf.OfList(decodeElements(reader, layout.element))
            }

            is Layout.Presence -> Leaf.OfValue(Value.OfBoolean(true))
        }
    }

    /**
     * Encodes leaves in order, each by its layout. An absent optional model sends none of its
     * leaves.
     */
    public fun encodeLeaves(writer: Writer, leaves: List<Leaf?>, layouts: List<Layout>) {
        check(leaves.size == layouts.size) { "${leaves.size} leaves for ${layouts.size} layouts" }

        var index = 0

        while (index < layouts.size) {
            val layout = layouts[index]
            val leaf = leaves[index]

            encode(writer, leaf, layout)
            index += 1 + absent(layout, leaf, layouts.size - index - 1)
        }
    }

    /**
     * Decodes leaves by their layouts. The leaves that an absent optional model holds read as
     * `null`.
     */
    public fun decodeLeaves(reader: Reader, layouts: List<Layout>): List<Leaf?> {
        val leaves = ArrayList<Leaf?>(layouts.size)

        while (leaves.size < layouts.size) {
            val layout = layouts[leaves.size]
            val leaf = decode(reader, layout)
            val absent = absent(layout, leaf, layouts.size - leaves.size - 1)

            leaves += leaf
            repeat(absent) { leaves += null }
        }

        return leaves
    }

    // The leaves after an absent optional model, which it holds.
    private fun absent(layout: Layout, leaf: Leaf?, following: Int): Int {
        if (layout !is Layout.Presence || leaf != null) {
            return 0
        }

        check(layout.leaves in 0..following) {
            "An optional model holds ${layout.leaves} leaves, $following follow it"
        }

        return layout.leaves.toInt()
    }

    // A set may stand for a list, which its receiver builds from the same elements.
    private fun encodeElements(writer: Writer, leaf: Leaf, element: Short) {
        val elements = when (leaf) {
            is Leaf.OfList -> leaf.elements
            is Leaf.OfSet -> leaf.elements
            else -> mismatch("collection", leaf)
        }

        writer.encodeCollection(elements) { encodeElement(this, it, element) }
    }

    private fun decodeElements(reader: Reader, element: Short): List<List<Leaf?>> =
        reader.decodeList { decodeElement(this, element) }

    private fun Layout.Sealed.case(case: Short): Short =
        cases.getOrNull(case - first) ?: error("Case $case is not one of the sealed class")

    private fun mismatch(expected: String, leaf: Leaf): Nothing =
        error("Expected a $expected leaf, found ${leaf::class.simpleName}")

    ///////////////////////////////////////////////////////////////////////////
    // Elements
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Encodes the leaves of an element alone, their count known from the layout, or each with its
     * type.
     */
    public fun encodeElement(writer: Writer, leaves: List<Leaf?>, element: Short) {
        when (val layout = elements[element.toInt()]) {
            is ElementLayout.Untyped -> encodeLeaves(writer, leaves, layout.leaves)

            ElementLayout.Typed -> writer.encodeCollection(leaves) { encodeLeaf(it) }
        }
    }

    /**
     * Decodes the leaves of an element, laid out by the element layout at the place [element].
     */
    public fun decodeElement(reader: Reader, element: Short): List<Leaf?> =
        when (val layout = elements[element.toInt()]) {
            is ElementLayout.Untyped -> decodeLeaves(reader, layout.leaves)
            ElementLayout.Typed -> reader.decodeList { decodeLeaf() }
        }

    ///////////////////////////////////////////////////////////////////////////
    // Codec
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<LayoutTable> {

        override fun Writer.encode(value: LayoutTable): Unit =
            encodeCollection(value.elements) { element ->
                writeBoolean(element is ElementLayout.Untyped)

                if (element is ElementLayout.Untyped) {
                    encodeCollection(element.leaves) { Layout.encode(this, it) }
                    encodeCollection(element.streams) { writeShort(it) }
                }
            }

        override fun Reader.decode(): LayoutTable = LayoutTable(
            decodeList {
                if (readBoolean()) {
                    ElementLayout.Untyped(
                        leaves = decodeList { Layout.decode(this) },
                        streams = decodeList { readShort() }
                    )
                } else {
                    ElementLayout.Typed
                }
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

            encodeCollection(value.exports.entries) { (index, layout) ->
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
