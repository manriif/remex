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
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.compiler.reference.operand.LeafSource
import remex.client.compiler.reference.operand.builtinType
import remex.client.toShortChecking
import remex.internal.session.Layout
import remex.internal.value.ValueType

/**
 * Lays out the leaves of an output in the order of its adapter, one layout per leaf, like the
 * client reads a received value. A collection, a map, a sealed value or a flow points to the
 * elements that it holds.
 *
 * A nullable value that has a presence crosses with it only when it is present, so its leaves
 * keep their own nullability.
 */
internal class OutputLayoutSource(
    private val layouts: LayoutBuilder,
    private val leaves: MutableList<Layout>
) : LeafSource {

    override fun leaf(path: String, adapter: LeafAdapter<*, *>, nullable: Boolean): Operand {
        leaves += layout(adapter)
        return LaidOut
    }

    override fun <R> presence(path: String, build: () -> R): Pair<Operand, R> {
        val presence = leaves.size
        leaves += Layout.Presence(0)

        val value = build()
        leaves[presence] = Layout.Presence((leaves.size - presence - 1).toShortChecking())

        return LaidOut to value
    }

    override fun element(element: ElementHandle, firstField: Int): LeafSource = this

    private fun layout(adapter: LeafAdapter<*, *>): Layout = when (adapter) {
        is BuiltinAdapter<*, *> -> Layout.Value(adapter.builtinType.valueType, nullable = false)

        is NullableBuiltinAdapter<*, *> -> {
            Layout.Value(adapter.builtin.builtinType.valueType, nullable = true)
        }

        is ResourceAdapter<*> -> Layout.Resource(false)
        is HandleAdapter<*> -> error("A handle never leaves the server")
        is ListAdapter<*, *> -> elements(ValueType.OfList, adapter.element)
        is ArrayAdapter<*, *, *> -> elements(ValueType.OfList, adapter.element)
        is SetAdapter<*, *> -> elements(ValueType.OfSet, adapter.element)

        is MapAdapter<*, *, *, *> -> Layout.Map(
            key = layouts.exported(adapter.key),
            value = layouts.exported(adapter.value),
            nullable = false
        )

        is FlowAdapter<*, *> -> Layout.Flow(layouts.exported(adapter.element), nullable = false)
        is CollectorAdapter<*, *> -> error("Only an input gives a flow collector")
        is ClientCallbackAdapter<*> -> error("Only an input gives a callback")
        is NullableSealedAdapter<*> -> layouts.exported(adapter.type, nullable = true)
        is SealedAdapter<*> -> layouts.exported(adapter, nullable = false)
    }

    private fun elements(kind: ValueType.Elements, element: Adapter<*, *>): Layout =
        Layout.Elements(kind, layouts.exported(element), nullable = false)
}

// The operand of every leaf of a laid out output, which never enters a program.
private object LaidOut : Operand {

    override fun emit(block: Block<*>) = error("A laid out output never enters a program")
}
