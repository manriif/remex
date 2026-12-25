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

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import remex.adapter.LeafReader
import remex.internal.codec.PREALLOCATED_ITEMS
import remex.internal.codec.decode
import remex.internal.codec.readSize
import remex.internal.value.ValueType
import remex.transport.Reader
import kotlin.reflect.KClass

/**
 * Reads the leaves of values straight from a [Reader], as the other side wrote them: each leaf by
 * the layout at its place, with nothing kept in between. Without a layout, like the data of a
 * fault, each leaf carries its type.
 *
 * The elements of a collection, a map or a sealed value follow the element layout that their leaf
 * points to.
 *
 * Each side of the wire tells how it numbers a case, and what a resource, a flow or a value of a
 * type parameter is for it.
 *
 * @param layouts the layout of each leaf at the top, or `null` when the leaves carry their types
 */
public abstract class LayoutLeafReader(
    protected val reader: Reader,
    private val table: LayoutTable?,
    private var layouts: List<Layout>?
) : LeafReader {

    // The place of the next leaf among the layouts. The leaves before the second place belong to
    // an absent optional model, which sent none of them.
    private var index = 0
    private var absentBelow = 0

    // The leaves that an element whose leaves carry their types still holds. The leaves at the
    // top tell no count.
    private var typedLeft = Int.MAX_VALUE

    ///////////////////////////////////////////////////////////////////////////
    // Elements
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Begins the next element at the top, laid out by the element layout at the place [element].
     */
    public fun begin(element: Short): LeafReader {
        val leaves = tableLeaves(element)

        layouts = leaves
        begin(leaves)

        return this
    }

    private fun tableLeaves(element: Short): List<Layout> =
        checkNotNull(table) { "A leaf that carries its type points to no layout" }.leaves(element)

    // An element whose leaves carry their types tells their count first.
    private fun begin(leaves: List<Layout>?) {
        index = 0
        absentBelow = 0

        if (leaves == null) {
            typedLeft = reader.readSize()
        }
    }

    // Reads the elements that a leaf holds, then goes on with the leaves around them. Each is
    // read with [one]. A failure leaves the reader as it is, since its message is dropped.
    private inline fun <R> held(leaves: List<Layout>?, read: () -> R): R {
        val outerLayouts = layouts
        val outerIndex = index
        val outerAbsent = absentBelow
        val outerLeft = typedLeft

        layouts = leaves

        val value = read()

        layouts = outerLayouts
        index = outerIndex
        absentBelow = outerAbsent
        typedLeft = outerLeft

        return value
    }

    // Reads an element, by the layouts of its leaves or each leaf by the type that it carries.
    private inline fun <R> one(leaves: List<Layout>?, read: () -> R): R {
        begin(leaves)

        val value = read()

        if (leaves == null) {
            check(typedLeft == 0) { "An element holds $typedLeft more leaves than it reads" }
        }

        return value
    }

    ///////////////////////////////////////////////////////////////////////////
    // Leaves
    ///////////////////////////////////////////////////////////////////////////

    private fun next(layouts: List<Layout>): Layout = layouts.getOrNull(index++)
        ?: error("The message holds the ${layouts.size} leaves laid out, more are read")

    // The type of the next leaf that carries its type, or null for an absent one.
    private fun typed(): ValueType<*>? {
        check(typedLeft-- > 0) { "An element holds fewer leaves than it reads" }
        return if (reader.readBoolean()) ValueType.Codec.decode(reader) else null
    }

    // Whether the next leaf, a builtin of the type, is present. Only a nullable one tells so.
    private fun present(type: ValueType.Builtin<*>): Boolean {
        val layouts = layouts

        if (layouts == null) {
            val sent = typed() ?: return false

            check(sent === type) { unexpected(sent) }
            return true
        }

        val layout = next(layouts)

        check(layout is Layout.Value && layout.type === type) { unexpected(layout) }
        return !layout.nullable || reader.readBoolean()
    }

    // Begins a builtin of the type that is not null.
    private fun required(type: ValueType.Builtin<*>) {
        check(present(type)) { "The message holds no $type, which is not nullable" }
    }

    private fun unexpected(found: Any?): String =
        "The message holds a ${if (found is Layout) found::class.simpleName else found} leaf"

    /**
     * Reads the id of a resource, which its session gives it.
     */
    protected fun resource(): Long {
        val layouts = layouts

        if (layouts == null) {
            val sent = typed()
            check(sent === ValueType.OfResource) { unexpected(sent) }
        } else {
            val layout = next(layouts)

            check(layout is Layout.Resource) { unexpected(layout) }
            check(!layout.nullable || reader.readBoolean()) { "The message holds no resource" }
        }

        return reader.readLong()
    }

    /**
     * Leaves the next [count] leaves to the caller, which reads them itself: each by its layout,
     * or by the type that it carries for `null`.
     */
    protected fun leave(count: Int): List<Layout>? {
        val layouts = layouts

        if (layouts == null) {
            check(typedLeft >= count) { "An element holds fewer leaves than it reads" }
            typedLeft -= count

            return null
        }

        check(index + count <= layouts.size) {
            "The message holds the ${layouts.size} leaves laid out, more are read"
        }

        return layouts.subList(index, index + count).also { index += count }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Builtin
    ///////////////////////////////////////////////////////////////////////////

    override fun readBoolean(): Boolean {
        required(ValueType.OfBoolean)
        return reader.readBoolean()
    }

    override fun readByte(): Byte {
        required(ValueType.OfByte)
        return reader.readByte()
    }

    override fun readShort(): Short {
        required(ValueType.OfShort)
        return reader.readShort()
    }

    override fun readInt(): Int {
        required(ValueType.OfInt)
        return reader.readInt()
    }

    override fun readLong(): Long {
        required(ValueType.OfLong)
        return reader.readLong()
    }

    override fun readFloat(): Float {
        required(ValueType.OfFloat)
        return reader.readFloat()
    }

    override fun readDouble(): Double {
        required(ValueType.OfDouble)
        return reader.readDouble()
    }

    override fun readChar(): Char {
        required(ValueType.OfChar)
        return reader.readChar()
    }

    override fun readString(): String {
        required(ValueType.OfString)
        return reader.readString()
    }

    override fun readByteArray(): ByteArray {
        required(ValueType.OfByteArray)
        return reader.readByteArray()
    }

    // The presence of an optional model says it all, so it has no value. An absent one sent none
    // of the leaves that it holds.
    override fun readNullableBoolean(): Boolean? {
        val layout = layouts?.getOrNull(index)

        if (layout !is Layout.Presence) {
            return if (present(ValueType.OfBoolean)) reader.readBoolean() else null
        }

        index++

        if (reader.readBoolean()) {
            return true
        }

        absentBelow = index + layout.leaves
        return null
    }

    override fun readNullableByte(): Byte? =
        if (present(ValueType.OfByte)) reader.readByte() else null

    override fun readNullableShort(): Short? =
        if (present(ValueType.OfShort)) reader.readShort() else null

    override fun readNullableInt(): Int? =
        if (present(ValueType.OfInt)) reader.readInt() else null

    override fun readNullableLong(): Long? =
        if (present(ValueType.OfLong)) reader.readLong() else null

    override fun readNullableFloat(): Float? =
        if (present(ValueType.OfFloat)) reader.readFloat() else null

    override fun readNullableDouble(): Double? =
        if (present(ValueType.OfDouble)) reader.readDouble() else null

    override fun readNullableChar(): Char? =
        if (present(ValueType.OfChar)) reader.readChar() else null

    override fun readNullableString(): String? =
        if (present(ValueType.OfString)) reader.readString() else null

    override fun readNullableByteArray(): ByteArray? =
        if (present(ValueType.OfByteArray)) reader.readByteArray() else null

    // A leaf below an absent optional model was not sent. Any other absent leaf tells so.
    override fun absent(leaves: Int): Unit = repeat(leaves) {
        val layouts = layouts

        when {
            layouts == null -> check(typed() == null) { "The message holds a leaf that is absent" }
            index++ < absentBelow -> Unit

            else -> check(layouts[index - 1].nullable && !reader.readBoolean()) {
                "The message holds a leaf that is absent"
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Case
    ///////////////////////////////////////////////////////////////////////////

    /**
     * The position of a case of [type] as this side numbers it, given as it came.
     */
    protected abstract fun case(type: KClass<*>, case: Int): Int

    override fun readCase(type: KClass<*>): Int = case(type, readInt())

    ///////////////////////////////////////////////////////////////////////////
    // Collection
    ///////////////////////////////////////////////////////////////////////////

    // Begins a collection, and gives the layouts of the leaves of its elements, or null when they
    // carry their types. A set may stand for a list.
    private fun collection(): List<Layout>? {
        val layouts = layouts

        if (layouts == null) {
            val type = typed()

            check(type is ValueType.Elements) { unexpected(type) }
            return null
        }

        val layout = next(layouts)

        check(layout is Layout.Elements) { unexpected(layout) }
        check(!layout.nullable || reader.readBoolean()) { "The message holds no collection" }

        return tableLeaves(layout.element)
    }

    // The collection grows as its elements are read, since the size is not trusted ahead.
    private inline fun <T, C : MutableCollection<T>> elements(
        leaves: List<Layout>?,
        collection: (capacity: Int) -> C,
        element: (elements: LeafReader) -> T
    ): C {
        val size = reader.readSize()
        val elements = collection(minOf(size, PREALLOCATED_ITEMS))

        held(leaves) {
            repeat(size) { elements += one(leaves) { element(this) } }
        }

        return elements
    }

    override fun <T> readList(element: (elements: LeafReader) -> T): List<T> =
        elements(collection(), { ArrayList(it) }, element)

    override fun <T> readSet(element: (elements: LeafReader) -> T): Set<T> =
        elements(collection(), { LinkedHashSet(it) }, element)

    // Each entry is the leaves of its key, then those of its value.
    override fun <K, V> readMap(
        key: (entries: LeafReader) -> K,
        value: (entries: LeafReader) -> V
    ): Map<K, V> {
        val layouts = layouts
        val keys: List<Layout>?
        val values: List<Layout>?

        if (layouts == null) {
            val type = typed()

            check(type === ValueType.OfMap) { unexpected(type) }
            keys = null
            values = null
        } else {
            val layout = next(layouts)

            check(layout is Layout.Map) { unexpected(layout) }
            check(!layout.nullable || reader.readBoolean()) { "The message holds no map" }

            keys = tableLeaves(layout.key)
            values = tableLeaves(layout.value)
        }

        val size = reader.readSize()
        val entries = LinkedHashMap<K, V>(minOf(size, PREALLOCATED_ITEMS))

        held(keys) {
            repeat(size) {
                this.layouts = keys
                val entryKey = one(keys) { key(this) }

                this.layouts = values
                entries[entryKey] = one(values) { value(this) }
            }
        }

        return entries
    }

    ///////////////////////////////////////////////////////////////////////////
    // Sealed
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> readSealed(
        type: KClass<*>,
        first: Short,
        cases: Int,
        read: (index: Int, fields: LeafReader) -> T
    ): T = checkNotNull(readNullableSealed(type, first, cases, read)) {
        "The message holds no value of ${type.simpleName}, which is not nullable"
    }

    // The case, then the leaves of its fields. A single case is not told. The cases follow each
    // other from the first, and so do their layouts.
    override fun <T> readNullableSealed(
        type: KClass<*>,
        first: Short,
        cases: Int,
        read: (index: Int, fields: LeafReader) -> T
    ): T? {
        val layouts = layouts
        val sent: Short
        val leaves: List<Layout>?

        if (layouts == null) {
            val leaf = typed() ?: return null

            check(leaf === ValueType.OfSealed) {
                "The message holds a $leaf leaf for a value of ${type.simpleName}"
            }

            sent = reader.readShort()
            leaves = null
        } else {
            val layout = next(layouts)

            check(layout is Layout.Sealed) { unexpected(layout) }

            if (layout.nullable && !reader.readBoolean()) {
                return null
            }

            sent = if (layout.cases.size > 1) reader.readShort() else layout.first

            leaves = tableLeaves(
                layout.cases.getOrNull(sent - layout.first)
                    ?: error("The message holds case $sent, which is not laid out")
            )
        }

        val position = case(type, sent.toInt()) - first

        check(position in 0 until cases) {
            "The message holds case $sent, which is not one of ${type.simpleName}"
        }

        return held(leaves) { one(leaves) { read(position, this) } }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Stream
    ///////////////////////////////////////////////////////////////////////////

    /**
     * The flow of a [closure] that the server sent, whose elements, laid out at the place
     * [element], are read with [read].
     */
    protected abstract fun <T> flow(
        closure: FlowClosure,
        element: Short,
        read: (elements: LeafReader) -> T
    ): Flow<T>

    // A flow comes as the closure of its producer, or as the collection that it reads, which came
    // whole, so its elements are known already.
    override fun <T> readFlow(element: (elements: LeafReader) -> T): Flow<T> {
        val layouts = layouts ?: return readList(element).asFlow()
        val layout = next(layouts)

        check(layout is Layout.Flow) { unexpected(layout) }
        check(!layout.nullable || reader.readBoolean()) { "The message holds no flow" }

        if (reader.readBoolean()) {
            return flow(reader.decodeClosure(), layout.element, element)
        }

        val leaves = tableLeaves(layout.element)
        return elements(leaves, { ArrayList(it) }, element).asFlow()
    }
}
