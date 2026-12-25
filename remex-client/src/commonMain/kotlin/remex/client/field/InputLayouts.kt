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
package remex.client.field

import remex.adapter.Adapter
import remex.adapter.ArrayAdapter
import remex.adapter.BuiltinAdapter
import remex.adapter.ClientCallbackAdapter
import remex.adapter.CollectorAdapter
import remex.adapter.FlowAdapter
import remex.adapter.HandleAdapter
import remex.adapter.LeafAdapter
import remex.adapter.ListAdapter
import remex.adapter.MapAdapter
import remex.adapter.NullableBuiltinAdapter
import remex.adapter.NullableSealedAdapter
import remex.adapter.ResourceAdapter
import remex.adapter.SealedAdapter
import remex.adapter.SetAdapter
import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.client.compiler.reference.ReferenceBuilder
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.compiler.reference.operand.LeafSource
import remex.client.compiler.reference.operand.builtinType
import remex.client.stream.Stream
import remex.client.stream.StreamLayout
import remex.internal.session.Layout
import remex.internal.value.ValueType

/**
 * The layout of the one leaf of an input that the [adapter] reads, [nullable] below an absent
 * model. The elements of a collection and the cases of a sealed value are found once the table
 * is built, so a model holding itself ends where it does.
 */
internal fun inputLayout(
    adapter: LeafAdapter<*, *>,
    nullable: Boolean
): FieldLayout = when (adapter) {
    is BuiltinAdapter<*, *> -> value(adapter, nullable)
    is NullableBuiltinAdapter<*, *> -> value(adapter.builtin, nullable = true)
    is ResourceAdapter<*> -> FieldLayout { Layout.Resource(nullable) }
    is HandleAdapter<*> -> error(HANDLE_FROM_CLIENT)
    is ListAdapter<*, *> -> elements(ValueType.OfList, adapter.element, nullable)
    is ArrayAdapter<*, *, *> -> elements(ValueType.OfList, adapter.element, nullable)
    is SetAdapter<*, *> -> elements(ValueType.OfSet, adapter.element, nullable)

    is MapAdapter<*, *, *, *> -> FieldLayout { layouts ->
        Layout.Map(
            key = layouts.imported(adapter.key) { inputLeaves(adapter.key) },
            value = layouts.imported(adapter.value) { inputLeaves(adapter.value) },
            nullable = nullable
        )
    }

    is NullableSealedAdapter<*> -> sealed(adapter.type, nullable = true)
    is SealedAdapter<*> -> sealed(adapter, nullable)

    is FlowAdapter<*, *>, is CollectorAdapter<*, *>, is ClientCallbackAdapter<*> -> {
        error("$adapter is no leaf of an input, which gives it apart")
    }
}

// A builtin value, which starts with its presence when it is nullable.
private fun value(adapter: BuiltinAdapter<*, *>, nullable: Boolean): FieldLayout {
    val layout = Layout.Value(adapter.builtinType.valueType, nullable)
    return FieldLayout { layout }
}

// A list, a set or an array crosses whole: the leaves of each element, in the order of its
// layout. Its kind tells the server which collection to make.
private fun elements(
    kind: ValueType.Elements,
    element: Adapter<*, *>,
    nullable: Boolean
): FieldLayout = FieldLayout { layouts ->
    Layout.Elements(kind, layouts.imported(element) { inputLeaves(element) }, nullable)
}

// A sealed value crosses as its case, then the leaves of that case only.
private fun sealed(type: SealedAdapter<*>, nullable: Boolean): FieldLayout =
    FieldLayout { layouts ->
        layouts.imported(type, nullable) { inputLeaves(type.cases[it].adapter) }
    }

///////////////////////////////////////////////////////////////////////////
// Elements
///////////////////////////////////////////////////////////////////////////

/**
 * How the elements of a flow of an input are laid out, from the adapter of its elements.
 */
internal fun inputStream(element: Adapter<*, *>): Stream = Stream(element) { layoutOf(element) }

/**
 * The layouts of the leaves of a value that holds no flow, as an input gives them: a collection
 * element, a map key or value, a case, or the result of a callback.
 */
internal fun inputLeaves(adapter: Adapter<*, *>): List<FieldLayout> {
    val layout = layoutOf(adapter)

    check(layout.streams.isEmpty()) { "A value of leaves only cannot hold a flow" }

    return layout.leaves
}

// The leaves and the flows of a value, in the order of its adapter.
private fun layoutOf(adapter: Adapter<*, *>): StreamLayout {
    val source = ElementLayoutSource()
    val _ = ReferenceBuilder(source).build<Any?>(adapter)

    return StreamLayout(source.leaves, source.streams)
}

// Collects how an element is laid out, in the order an element source reads it.
private class ElementLayoutSource : LeafSource {

    val leaves = mutableListOf<FieldLayout>()
    val streams = mutableListOf<Stream>()

    override fun leaf(path: String, adapter: LeafAdapter<*, *>, nullable: Boolean): Operand {
        when (adapter) {
            is FlowAdapter<*, *> -> streams.add(inputStream(adapter.element))
            is CollectorAdapter<*, *> -> error("A flow element cannot hold a flow collector")
            is ClientCallbackAdapter<*> -> error("A flow element cannot hold a callback")
            else -> leaves.add(inputLayout(adapter, nullable))
        }

        return Unbound
    }

    override fun element(element: ElementHandle, firstField: Int): LeafSource = this
}

private object Unbound : Operand {

    override fun emit(block: Block<*>) {
        error("The operand of a layout cannot be emitted")
    }
}

internal const val HANDLE_FROM_CLIENT = "A handle never comes from the client"
