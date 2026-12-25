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

import remex.adapter.LeafWriter
import remex.internal.codec.ValueBuffer
import remex.internal.codec.encode
import remex.internal.value.ValueType
import remex.transport.Writer
import kotlin.reflect.KClass

/**
 * Writes the leaves of values straight to a [Writer], as the other side reads them: each leaf by
 * the layout at its place, with nothing kept in between. Without a layout, like the data of a
 * fault, each leaf carries its type.
 *
 * The leaves at the top are written between [begin] and [end], or as an [element]. Those of an
 * element that a collection, a map or a sealed value holds follow the element layout that its
 * leaf points to.
 *
 * Each side of the wire tells how it numbers a case, and what a resource, a flow or a value of a
 * type parameter is for it.
 */
public abstract class LayoutLeafWriter(
    writer: Writer,
    private val table: LayoutTable?
) : LeafWriter {

    /**
     * Where the leaves go: the message, or the buffer of an element whose leaves carry their
     * types, which tells their count first.
     */
    protected var writer: Writer = writer
        private set

    // The layouts of the leaves being written, or null when they carry their types.
    private var layouts: List<Layout>? = null

    // The place of the next leaf among the layouts. The leaves before the second place belong to
    // an absent optional model, which sends none of them.
    private var index = 0
    private var absentBelow = 0

    // The leaves written so far that carry their types.
    private var count = 0

    /**
     * How deep the leaves being written are inside the collections, the maps and the sealed
     * values of the element at the top.
     */
    protected var depth: Int = 0
        private set

    ///////////////////////////////////////////////////////////////////////////
    // Elements
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Begins the leaves laid out by [layouts], in order. [end] ends them.
     */
    public fun begin(layouts: List<Layout>) {
        this.layouts = layouts
        index = 0
        absentBelow = 0
    }

    /**
     * Ends the leaves that [begin] began.
     *
     * @throws IllegalStateException if the leaves written do not fill their layouts
     */
    public fun end() {
        val layouts = checkNotNull(layouts) { "No laid out leaves began" }
        check(index == layouts.size) { "$index leaves for ${layouts.size} layouts" }
    }

    /**
     * Writes an element at the top, laid out by the element layout at the place [element]. Its
     * leaves carry their types for `null`.
     */
    public fun element(element: Short?, write: (LeafWriter) -> Unit) {
        val leaves = element?.let { tableLeaves(it) }

        layouts = leaves
        one(leaves) { write(this) }
    }

    private fun tableLeaves(element: Short): List<Layout> =
        checkNotNull(table) { "A leaf that carries its type points to no layout" }.leaves(element)

    // Writes the elements that a leaf holds, then goes on with the leaves around them. Each is
    // written with [one]. They give the server no flow, collector or callback. A failure leaves
    // the writer as it is, since its message is dropped.
    private inline fun held(leaves: List<Layout>?, write: () -> Unit) {
        val outerLayouts = layouts
        val outerIndex = index
        val outerAbsent = absentBelow
        val outerCount = count

        layouts = leaves
        depth++
        write()
        depth--

        layouts = outerLayouts
        index = outerIndex
        absentBelow = outerAbsent
        count = outerCount
    }

    // Writes an element, by the layouts of its leaves or each leaf with its type. A typed element
    // tells the count of its leaves first, so they are written apart, then sent.
    private inline fun one(leaves: List<Layout>?, write: () -> Unit) {
        if (leaves == null) {
            val message = writer
            val buffer = ValueBuffer()

            writer = buffer
            count = 0
            write()

            writer = message
            message.writeInt(count)
            buffer.writeTo(message)
        } else {
            index = 0
            absentBelow = 0
            write()

            check(index == leaves.size) { "$index leaves for ${leaves.size} layouts" }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Leaves
    ///////////////////////////////////////////////////////////////////////////

    // The layout of the next leaf, or null for a leaf that carries its type.
    private fun next(): Layout? = layouts?.let(::next)

    private fun next(layouts: List<Layout>): Layout = layouts.getOrNull(index++)
        ?: error("More leaves than the ${layouts.size} that are laid out")

    // Begins a leaf that carries its type.
    private fun typed(type: ValueType<*>) {
        writer.writeBoolean(true)
        ValueType.Codec.encode(writer, type)
        count++
    }

    // Begins a leaf that is present. Only a nullable one tells so.
    private fun present(layout: Layout) {
        if (layout.nullable) {
            writer.writeBoolean(true)
        }
    }

    private fun builtin(type: ValueType.Builtin<*>) {
        val layout = next() ?: return typed(type)

        check(layout is Layout.Value && layout.type === type) { mismatch(layout, "a $type") }
        present(layout)
    }

    // An absent leaf. One below an absent optional model is not sent.
    private fun absent() {
        val layouts = layouts

        if (layouts == null) {
            writer.writeBoolean(false)
            count++
            return
        }

        val layout = next(layouts)

        when {
            index <= absentBelow -> Unit

            layout is Layout.Presence -> {
                check(layout.leaves in 0..layouts.size - index) {
                    "An optional model holds ${layout.leaves} leaves, fewer follow it"
                }

                writer.writeBoolean(false)
                absentBelow = index + layout.leaves
            }

            else -> {
                check(layout.nullable) { "A leaf that is not nullable is null" }
                writer.writeBoolean(false)
            }
        }
    }

    /**
     * Leaves the next [count] leaves to the caller, which writes them itself: each by its layout,
     * or with its type for `null`.
     */
    protected fun leave(count: Int): List<Layout>? {
        val layouts = layouts

        if (layouts == null) {
            this.count += count
            return null
        }

        check(index + count <= layouts.size) {
            "More leaves than the ${layouts.size} that are laid out"
        }

        return layouts.subList(index, index + count).also { index += count }
    }

    private fun mismatch(layout: Layout, written: String): String =
        "Leaf ${index - 1} is laid out as ${layout::class.simpleName}, $written is written"

    /**
     * Writes a resource by the [id] that its session gives it.
     */
    protected fun resource(id: Long) {
        val layout = next()

        if (layout == null) {
            typed(ValueType.OfResource)
        } else {
            check(layout is Layout.Resource) { mismatch(layout, "a resource") }
            present(layout)
        }

        writer.writeLong(id)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Builtin
    ///////////////////////////////////////////////////////////////////////////

    override fun writeBoolean(value: Boolean) {
        builtin(ValueType.OfBoolean)
        writer.writeBoolean(value)
    }

    override fun writeByte(value: Byte) {
        builtin(ValueType.OfByte)
        writer.writeByte(value)
    }

    override fun writeShort(value: Short) {
        builtin(ValueType.OfShort)
        writer.writeShort(value)
    }

    override fun writeInt(value: Int) {
        builtin(ValueType.OfInt)
        writer.writeInt(value)
    }

    override fun writeLong(value: Long) {
        builtin(ValueType.OfLong)
        writer.writeLong(value)
    }

    override fun writeFloat(value: Float) {
        builtin(ValueType.OfFloat)
        writer.writeFloat(value)
    }

    override fun writeDouble(value: Double) {
        builtin(ValueType.OfDouble)
        writer.writeDouble(value)
    }

    override fun writeChar(value: Char) {
        builtin(ValueType.OfChar)
        writer.writeChar(value)
    }

    override fun writeString(value: String) {
        builtin(ValueType.OfString)
        writer.writeString(value)
    }

    override fun writeByteArray(value: ByteArray) {
        builtin(ValueType.OfByteArray)
        writer.writeByteArray(value)
    }

    // The presence of an optional model says it all, so it has no value.
    override fun writeNullableBoolean(value: Boolean?) {
        when {
            value == null -> absent()

            layouts?.getOrNull(index) is Layout.Presence -> {
                index++
                writer.writeBoolean(true)
            }

            else -> writeBoolean(value)
        }
    }

    override fun writeNullableByte(value: Byte?): Unit =
        if (value == null) absent() else writeByte(value)

    override fun writeNullableShort(value: Short?): Unit =
        if (value == null) absent() else writeShort(value)

    override fun writeNullableInt(value: Int?): Unit =
        if (value == null) absent() else writeInt(value)

    override fun writeNullableLong(value: Long?): Unit =
        if (value == null) absent() else writeLong(value)

    override fun writeNullableFloat(value: Float?): Unit =
        if (value == null) absent() else writeFloat(value)

    override fun writeNullableDouble(value: Double?): Unit =
        if (value == null) absent() else writeDouble(value)

    override fun writeNullableChar(value: Char?): Unit =
        if (value == null) absent() else writeChar(value)

    override fun writeNullableString(value: String?): Unit =
        if (value == null) absent() else writeString(value)

    override fun writeNullableByteArray(value: ByteArray?): Unit =
        if (value == null) absent() else writeByteArray(value)

    override fun absent(leaves: Int): Unit = repeat(leaves) { absent() }

    ///////////////////////////////////////////////////////////////////////////
    // Case
    ///////////////////////////////////////////////////////////////////////////

    /**
     * The position of a case of [type] as the other side numbers it, given as this side does.
     */
    protected abstract fun case(type: KClass<*>, case: Int): Int

    override fun writeCase(type: KClass<*>, case: Int): Unit = writeInt(case(type, case))

    ///////////////////////////////////////////////////////////////////////////
    // Collection
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> writeList(value: List<T>, element: (value: T, results: LeafWriter) -> Unit) {
        elements(ValueType.OfList, value, element)
    }

    override fun <T> writeSet(value: Set<T>, element: (value: T, results: LeafWriter) -> Unit) {
        elements(ValueType.OfSet, value, element)
    }

    // An array crosses as the list of its elements.
    override fun <T> writeArray(
        value: Array<T>,
        element: (value: T, results: LeafWriter) -> Unit
    ) {
        elements(ValueType.OfList, value.asList(), element)
    }

    // The elements follow their count. A set may stand for a list, which its receiver builds from
    // the same elements.
    private fun <T> elements(
        kind: ValueType.Elements,
        value: Collection<T>,
        element: (value: T, results: LeafWriter) -> Unit
    ) {
        val layout = next()

        val leaves = if (layout == null) {
            typed(kind)
            null
        } else {
            check(layout is Layout.Elements) { mismatch(layout, "a collection") }
            present(layout)
            tableLeaves(layout.element)
        }

        var left = value.size
        writer.writeInt(left)

        held(leaves) {
            for (item in value) {
                left--
                one(leaves) { element(item, this) }
            }
        }

        check(left == 0) { "The collection changed while it was written" }
    }

    // Each entry is the leaves of its key, then those of its value.
    override fun <K, V> writeMap(
        map: Map<K, V>,
        key: (key: K, results: LeafWriter) -> Unit,
        value: (value: V, results: LeafWriter) -> Unit
    ) {
        val layout = next()
        val keys: List<Layout>?
        val values: List<Layout>?

        if (layout == null) {
            typed(ValueType.OfMap)
            keys = null
            values = null
        } else {
            check(layout is Layout.Map) { mismatch(layout, "a map") }
            present(layout)
            keys = tableLeaves(layout.key)
            values = tableLeaves(layout.value)
        }

        var left = map.size
        writer.writeInt(left)

        held(keys) {
            for ([entryKey, entryValue] in map) {
                left--
                layouts = keys
                one(keys) { key(entryKey, this) }
                layouts = values
                one(values) { value(entryValue, this) }
            }
        }

        check(left == 0) { "The map changed while it was written" }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Sealed
    ///////////////////////////////////////////////////////////////////////////

    // The case, then the leaves of its fields. A single case is not told.
    override fun <T> writeSealed(
        type: KClass<*>,
        case: Short,
        value: T,
        fields: (value: T, results: LeafWriter) -> Unit
    ) {
        val told = case(type, case.toInt()).toShort()
        val layout = next()

        if (layout == null) {
            typed(ValueType.OfSealed)
            writer.writeShort(told)
            return held(null) { one(null) { fields(value, this) } }
        }

        check(layout is Layout.Sealed) { mismatch(layout, "a sealed value") }
        present(layout)

        val element = layout.cases.getOrNull(told - layout.first)
            ?: error("Case $told is not one of the sealed class")

        if (layout.cases.size > 1) {
            writer.writeShort(told)
        }

        val leaves = tableLeaves(element)
        held(leaves) { one(leaves) { fields(value, this) } }
    }

    override fun writeNullSealed(): Unit = absent()
}
