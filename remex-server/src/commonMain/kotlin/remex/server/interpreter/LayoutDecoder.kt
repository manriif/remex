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
package remex.server.interpreter

import remex.internal.codec.PREALLOCATED_ITEMS
import remex.internal.codec.ValueBuffer
import remex.internal.codec.readSize
import remex.internal.session.Layout
import remex.internal.session.LayoutTable
import remex.internal.session.Leaf
import remex.internal.value.ResourceId
import remex.internal.value.ValueType
import remex.server.resource.ResourceKey
import remex.server.resource.SessionResources
import remex.transport.Reader

/**
 * Decodes what the client sends into the values that a program holds, each by its layout, with no
 * leaf in between. Only what comes with its types, like the data of a fault, comes as leaves.
 *
 * A resource comes as its id, which the session resolves here. The values are given with the
 * resources that they hold, see [take].
 */
internal class LayoutDecoder(
    private val table: LayoutTable,
    private val resources: SessionResources
) {

    private var received: ReceivedResources? = null

    /**
     * The resources of the values decoded since the last call, or `null` when they hold none.
     */
    fun take(): ReceivedResources? = received.also { received = null }

    /**
     * Decodes a leaf by its [layout].
     */
    fun decode(reader: Reader, layout: Layout): RuntimeValue {
        if (layout.nullable && !reader.readBoolean()) {
            return RuntimeValue.Null
        }

        return when (layout) {
            is Layout.Value -> builtin(reader, layout.type)
            is Layout.Resource -> resource(ResourceId(reader.readLong()))
            is Layout.Elements -> elements(reader, layout.element, layout.kind == OfSet)
            is Layout.Map -> map(reader, layout)

            is Layout.Sealed -> {
                val case = if (layout.cases.size > 1) reader.readShort() else layout.first

                val element = layout.cases.getOrNull(case - layout.first)
                    ?: error("Case $case is not one of the sealed class")

                RuntimeValue.OfHandle(SealedValue(case, Element(decodeElement(reader, element))))
            }

            // Only the server closes over a flow. The client may give a collection for one.
            is Layout.Flow -> {
                check(!reader.readBoolean()) { "A flow comes from the client as a captured local" }
                elements(reader, layout.element, set = false)
            }

            is Layout.Presence -> RuntimeValue.OfBoolean(true)
        }
    }

    /**
     * Decodes an input of an invocation by its [layout]. A collection or a map that a function
     * may take as it came is kept so until something reads it, see [Received].
     */
    fun decodeInput(reader: Reader, layout: Layout): RuntimeValue {
        val kept = when (layout) {
            is Layout.Elements -> table.isPlain(layout.element)
            is Layout.Map -> table.isPlain(layout.key) && table.isPlain(layout.value)
            else -> false
        }

        if (!kept) {
            return decode(reader, layout)
        }

        if (layout.nullable && !reader.readBoolean()) {
            return RuntimeValue.Null
        }

        val size = reader.readSize()
        val buffer = ValueBuffer()
        val received = Received(size, buffer, table, resources)

        val held = when (layout) {
            is Layout.Map -> {
                repeat(size) {
                    table.copyElement(reader, buffer, layout.key)
                    table.copyElement(reader, buffer, layout.value)
                }

                ReceivedMap(received, layout.key, layout.value)
            }

            is Layout.Elements -> {
                repeat(size) { table.copyElement(reader, buffer, layout.element) }

                if (layout.kind == ValueType.OfSet) {
                    ReceivedSet(received, layout.element)
                } else {
                    ReceivedElements(received, layout.element)
                }
            }

            else -> error("Only a collection or a map is kept as it came")
        }

        return RuntimeValue.OfHandle(held)
    }

    /**
     * Decodes the leaves of an element, laid out by the element layout at the place [element].
     */
    fun decodeElement(reader: Reader, element: Short): List<RuntimeValue> =
        decodeLeaves(reader, table.leaves(element))

    /**
     * Decodes leaves in order, each by its layout.
     */
    fun decodeLeaves(reader: Reader, layouts: List<Layout>): List<RuntimeValue> {
        if (layouts.size == 1) {
            return listOf(decode(reader, layouts[0]))
        }

        val leaves = ArrayList<RuntimeValue>(layouts.size)

        while (leaves.size < layouts.size) {
            val layout = layouts[leaves.size]
            val leaf = decode(reader, layout)

            leaves += leaf

            // An absent optional model sends none of the leaves that it holds.
            if (layout is Layout.Presence && leaf === RuntimeValue.Null) {
                check(layout.leaves in 0..layouts.size - leaves.size) {
                    "An optional model holds ${layout.leaves} leaves, fewer follow it"
                }

                repeat(layout.leaves.toInt()) { leaves += RuntimeValue.Null }
            }
        }

        return leaves
    }

    /**
     * The value of a leaf that came with its type.
     */
    fun value(leaf: Leaf?): RuntimeValue = when (leaf) {
        null -> RuntimeValue.Null
        is OfValue -> RuntimeValue.of(leaf.builtin)
        is OfResource -> resource(leaf.id)
        is OfList -> collectionHandle(OfList, leaf.elements.map(::values))
        is OfSet -> collectionHandle(OfSet, leaf.elements.map(::values))

        is OfMap -> mapHandle(
            leaf.entries.map { [key, value] -> values(key) to values(value) }
        )

        is OfFlow -> invalid("A flow comes from the client only as a captured local")
        is OfSealed -> sealedHandle(leaf.case, values(leaf.leaves))
    }

    private fun values(leaves: List<Leaf?>): List<RuntimeValue> = leaves.map(::value)

    // The most frequent types first.
    private fun builtin(reader: Reader, type: ValueType.Builtin<*>): RuntimeValue = when (type) {
        OfInt -> RuntimeValue.OfInt(reader.readInt())
        OfString -> RuntimeValue.OfString(reader.readString())
        OfLong -> RuntimeValue.OfLong(reader.readLong())
        OfBoolean -> RuntimeValue.OfBoolean(reader.readBoolean())
        OfDouble -> RuntimeValue.OfDouble(reader.readDouble())
        OfFloat -> RuntimeValue.OfFloat(reader.readFloat())
        OfByte -> RuntimeValue.OfByte(reader.readByte())
        OfShort -> RuntimeValue.OfShort(reader.readShort())
        OfChar -> RuntimeValue.OfChar(reader.readChar())
        OfByteArray -> RuntimeValue.OfByteArray(reader.readByteArray())
    }

    private fun resource(id: ResourceId): RuntimeValue {
        val received = received ?: ReceivedResources().also { received = it }
        val key = resources.key(id)

        received.keys += key
        return if (key == null) RuntimeValue.Null else RuntimeValue.OfHandle(key.resource)
    }

    // The size is not trusted ahead, so the collection grows as its elements are read.
    private fun elements(reader: Reader, element: Short, set: Boolean): RuntimeValue {
        val size = reader.readSize()

        val elements: MutableCollection<Element> = if (set) {
            LinkedHashSet(minOf(size, PREALLOCATED_ITEMS))
        } else {
            ArrayList(minOf(size, PREALLOCATED_ITEMS))
        }

        repeat(size) { elements += Element(decodeElement(reader, element)) }
        return RuntimeValue.OfHandle(elements)
    }

    private fun map(reader: Reader, layout: Layout.Map): RuntimeValue {
        val size = reader.readSize()
        val entries = LinkedHashMap<Element, Element>(minOf(size, PREALLOCATED_ITEMS))

        repeat(size) {
            val key = Element(decodeElement(reader, layout.key))
            entries[key] = Element(decodeElement(reader, layout.value))
        }

        return RuntimeValue.OfHandle(entries)
    }
}

/**
 * The resources that received values hold, each by the key that the session keeps it under. They
 * are resolved once the values are decoded, and checked when a program reads them, so that a
 * resource closed meanwhile fails the read.
 */
internal class ReceivedResources {

    /**
     * The key of each resource, or `null` for one that the session does not keep.
     */
    val keys = ArrayList<ResourceKey?>(1)

    /**
     * Fails when the session no longer keeps one of the resources.
     */
    fun check() {
        check(keys.none { it == null || it.released }) {
            "The resource is closed or belongs to another connection"
        }
    }
}
