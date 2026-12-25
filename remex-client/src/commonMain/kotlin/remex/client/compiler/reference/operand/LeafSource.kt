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
package remex.client.compiler.reference.operand

import remex.adapter.ArrayAdapter
import remex.adapter.BuiltinAdapter
import remex.adapter.BuiltinAdapters
import remex.adapter.BuiltinKind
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
import remex.client.compiler.block.InstructionOperand.Companion.toOperand
import remex.client.compiler.block.Operand
import remex.client.compiler.literal.LiteralOperand
import remex.client.compiler.reference.BuiltinType
import remex.client.field.orNullable
import remex.client.toShortChecking
import remex.internal.instruction.NullLiteralInstruction
import remex.internal.session.Leaf
import remex.internal.value.ValueType

/**
 * Gives the operand of each leaf of a reference being built, in the order of its adapter.
 */
internal interface LeafSource {

    /**
     * The operand of the next leaf, which the [adapter] reads whole: a builtin, a handle, a
     * collection, a map, a stream, a callback or a sealed value. It is [nullable] below an absent
     * model, whatever its type.
     */
    fun leaf(path: String, adapter: LeafAdapter<*, *>, nullable: Boolean): Operand

    /**
     * The operand of the presence of a nullable value, then the value that [build] makes below
     * it.
     */
    fun <R> presence(path: String, build: () -> R): Pair<Operand, R> =
        leaf("$path?", BuiltinAdapters.NullableBoolean, nullable = false) to build()

    /**
     * The source of the leaves of an element that a leaf of this source holds, like the element
     * of a list. A value of an entry starts after its key, at [firstField].
     */
    fun element(element: ElementHandle, firstField: Int = 0): LeafSource =
        ElementSource(element, firstField, input = false)
}

/**
 * Reads the leaves of an element from its handle, by their position.
 *
 * The element of an [input] comes from the client, which gives a flow that the element holds by
 * the position of that flow among those of the element.
 */
internal class ElementSource(
    private val element: ElementHandle,
    firstField: Int = 0,
    private val input: Boolean
) : LeafSource {

    private var field = firstField
    private var stream = 0

    override fun leaf(
        path: String,
        adapter: LeafAdapter<*, *>,
        nullable: Boolean
    ): Operand = when {
        !input -> StreamPullOperand(element, next(field++))
        adapter is FlowAdapter<*, *> -> ImportNestedStreamOperand(element, next(stream++))
        adapter is CollectorAdapter<*, *> -> error("A flow element cannot hold a flow collector")
        adapter is ClientCallbackAdapter<*> -> error("A flow element cannot hold a callback")
        else -> StreamPullOperand(element, next(field++))
    }

    override fun element(element: ElementHandle, firstField: Int): LeafSource =
        ElementSource(element, firstField, input)

    private fun next(position: Int): Short = position.toShortChecking {
        "Reached the maximum number of element fields"
    }
}

/**
 * Every leaf is null, which makes the shape of an absent value.
 */
internal object NullSource : LeafSource {

    override fun leaf(path: String, adapter: LeafAdapter<*, *>, nullable: Boolean): Operand =
        NullLiteralInstruction.toOperand()
}

/**
 * The leaves of a value known when the program is built, as constants. It serves the literals of
 * composites, whose transfers hold builtins only.
 */
internal class LiteralSource(private val leaves: Iterator<Leaf?>) : LeafSource {

    override fun leaf(path: String, adapter: LeafAdapter<*, *>, nullable: Boolean): Operand =
        when (val leaf = leaves.next()) {
            null -> NullLiteralInstruction.toOperand()
            is Leaf.OfValue -> LiteralOperand(leaf.builtin)
            else -> error("A literal holds builtin values only")
        }
}

///////////////////////////////////////////////////////////////////////////
// Leaf types
///////////////////////////////////////////////////////////////////////////

/**
 * The type of the client for the builtin that the adapter adapts.
 */
internal val BuiltinAdapter<*, *>.builtinType: BuiltinType<*, *>
    get() = when (kind) {
        BuiltinKind.Boolean -> BuiltinType.Boolean
        BuiltinKind.Byte -> BuiltinType.Byte
        BuiltinKind.Short -> BuiltinType.Short
        BuiltinKind.Int -> BuiltinType.Int
        BuiltinKind.Long -> BuiltinType.Long
        BuiltinKind.Float -> BuiltinType.Float
        BuiltinKind.Double -> BuiltinType.Double
        BuiltinKind.Char -> BuiltinType.Char
        BuiltinKind.String -> BuiltinType.String
        BuiltinKind.ByteArray -> BuiltinType.ByteArray
    }

/**
 * The type of the one leaf that the [adapter] reads, [nullable] below an absent model.
 */
internal fun leafType(adapter: LeafAdapter<*, *>, nullable: Boolean): ValueType<*> {
    val type = when (adapter) {
        is BuiltinAdapter<*, *> -> adapter.builtinType.valueType
        is NullableBuiltinAdapter<*, *> -> ValueType.nullable(adapter.builtin.builtinType.valueType)
        is ResourceAdapter<*> -> ValueType.OfResource
        is HandleAdapter<*> -> ValueType.OfServerHandle
        is ListAdapter<*, *>, is ArrayAdapter<*, *, *> -> ValueType.OfList
        is SetAdapter<*, *> -> ValueType.OfSet
        is MapAdapter<*, *, *, *> -> ValueType.OfMap
        is FlowAdapter<*, *> -> ValueType.OfFlow
        is CollectorAdapter<*, *> -> ValueType.OfFlowCollector
        is ClientCallbackAdapter<*> -> ValueType.OfLambda
        is NullableSealedAdapter<*> -> ValueType.nullable(ValueType.OfSealed)
        is SealedAdapter<*> -> ValueType.OfSealed
    }

    return if (nullable) type.orNullable() else type
}
