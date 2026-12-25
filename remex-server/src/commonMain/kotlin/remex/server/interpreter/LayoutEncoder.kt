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

import remex.internal.session.Layout
import remex.internal.session.LayoutTable
import remex.internal.session.encodeClosure
import remex.internal.value.ValueType
import remex.server.SuspendCloseable
import remex.server.resource.SessionResources
import remex.transport.Writer

/**
 * Encodes the values that a program sends to the client, each by its layout, with no leaf in
 * between.
 *
 * A resource leaves as the id that the session keeps it under from then on, a flow as the closure
 * of its producer. It holds no state, so any thread encodes with it.
 */
internal class LayoutEncoder(
    private val table: LayoutTable,
    private val resources: SessionResources
) {

    /**
     * Encodes leaves in order, each by its layout. An absent optional model sends none of the
     * leaves that it holds.
     */
    fun encodeLeaves(writer: Writer, leaves: List<RuntimeValue>, layouts: List<Layout>) {
        check(leaves.size == layouts.size) { "${leaves.size} leaves for ${layouts.size} layouts" }

        var index = 0

        while (index < layouts.size) {
            val layout = layouts[index]
            val leaf = leaves[index++]

            encode(writer, leaf, layout)

            if (layout is Layout.Presence && leaf === RuntimeValue.Null) {
                check(layout.leaves in 0..layouts.size - index) {
                    "An optional model holds ${layout.leaves} leaves, fewer follow it"
                }

                index += layout.leaves
            }
        }
    }

    /**
     * Encodes the leaves of an element, laid out by the element layout at the place [element].
     */
    fun encodeElement(writer: Writer, leaves: List<RuntimeValue>, element: Short) =
        encodeLeaves(writer, leaves, table.leaves(element))

    private fun encode(writer: Writer, value: RuntimeValue, layout: Layout) {
        val absent = value === RuntimeValue.Null

        if (layout.nullable) {
            writer.writeBoolean(!absent)
        }

        if (absent) {
            check(layout.nullable) { "A leaf that is not nullable is null" }
            return
        }

        when (layout) {
            is Layout.Value -> builtin(writer, value, layout.type)
            is Layout.Resource -> writer.writeLong(resources.keep(resource(value)).id)
            is Layout.Elements -> elements(writer, value.asHandle(), layout.element)
            is Layout.Map -> entries(writer, value.asHandle(), layout)

            is Layout.Sealed -> {
                val sealed = value.asHandle() as? SealedValue
                    ?: invalid("Expected a sealed value, found another handle")

                val element = layout.cases.getOrNull(sealed.case - layout.first)
                    ?: error("Case ${sealed.case} is not one of the sealed class")

                if (layout.cases.size > 1) {
                    writer.writeShort(sealed.case)
                }

                encodeElement(writer, sealed.fields.leaves, element)
            }

            is Layout.Flow -> flow(writer, value.asHandle(), layout.element)

            // The presence says it all.
            is Layout.Presence -> Unit
        }
    }

    // The most frequent types first.
    private fun builtin(writer: Writer, value: RuntimeValue, type: ValueType.Builtin<*>) {
        when (type) {
            OfInt -> writer.writeInt(value.asInt())
            OfString -> writer.writeString(value.asString())
            OfLong -> writer.writeLong(value.asLong())
            OfBoolean -> writer.writeBoolean(value.asBoolean())
            OfDouble -> writer.writeDouble(value.asDouble())
            OfFloat -> writer.writeFloat(value.asFloat())
            OfByte -> writer.writeByte(value.asByte())
            OfShort -> writer.writeShort(value.asShort())
            OfChar -> writer.writeChar(value.asChar())
            OfByteArray -> writer.writeByteArray(value.asByteArray())
        }
    }

    private fun resource(value: RuntimeValue): Any = when (val held = value.asHandle()) {
        is HeldObject -> invalid("A handle never leaves the server")
        is AutoCloseable, is SuspendCloseable -> held
        else -> invalid("Expected a resource, found another handle")
    }

    // A flow leaves as the closure of its producer, or as the collection that it reads.
    private fun flow(writer: Writer, held: Any, element: Short) {
        val closure = when (held) {
            is FlowSource.Produced -> held.closure(resources)
            is FlowSource.Widened -> held.closure(resources)
            is FlowSource.Client -> invalid("A flow of the client cannot leave the server")
            else -> null
        }

        writer.writeBoolean(closure != null)

        when {
            closure != null -> writer.encodeClosure(closure)
            held is FlowSource.Listed -> elements(writer, held.elements, element)
            else -> elements(writer, held, element)
        }
    }

    // A list, an array, a set, or a view like the values of a map. What a function returned and
    // no program read leaves straight from its values.
    private fun elements(writer: Writer, held: Any, element: Short) {
        val layouts = table.leaves(element)

        when (held) {
            is ReturnedElements<*> -> {
                writer.writeInt(held.size)

                held.pass(passing(writer, held.invocation), layouts) { read ->
                    encodeLeaves(writer, read.leaves, layouts)
                }
            }

            is ReturnedSet<*> if held.read == null -> {
                writer.writeInt(held.returned)
                held.pass(passing(writer, held.invocation), layouts)
            }

            is Collection<*> -> {
                @Suppress("UNCHECKED_CAST")
                val elements = held as Elements

                writer.writeInt(elements.size)
                elements.forEach { encodeLeaves(writer, it.leaves, layouts) }
            }

            else -> invalid("Expected a collection, found another handle")
        }
    }

    private fun entries(writer: Writer, held: Any, layout: Layout.Map) {
        val keys = table.leaves(layout.key)
        val values = table.leaves(layout.value)

        if (held is ReturnedMap<*, *> && held.read == null) {
            writer.writeInt(held.returned)
            return held.pass(passing(writer, held.invocation), keys, values)
        }

        @Suppress("UNCHECKED_CAST")
        val entries = held as? Map<Element, Element>
            ?: invalid("Expected a map, found another handle")

        writer.writeInt(entries.size)

        entries.forEach { [key, entry] ->
            encodeLeaves(writer, key.leaves, keys)
            encodeLeaves(writer, entry.leaves, values)
        }
    }

    private fun passing(writer: Writer, invocation: Invocation): PassingLeafWriter =
        PassingLeafWriter(writer, table, invocation, resources, this)
}
