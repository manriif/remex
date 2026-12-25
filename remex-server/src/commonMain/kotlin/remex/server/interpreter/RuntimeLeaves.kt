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
import remex.internal.session.Leaf
import remex.internal.value.ValueType
import remex.server.SuspendCloseable
import remex.server.resource.ResourceKey
import remex.server.resource.SessionResources
import remex.server.resource.isResource

/**
 * A pushed export, encoded by the layout of its local.
 */
internal class Export(val layout: Layout, val value: RuntimeValue)

/**
 * The leaf of a value a fault holds, which is never a resource, a handle nor a flow, since a fault
 * outlives the call raising it.
 */
internal fun RuntimeValue.faultLeaf(): Leaf? {
    val held = mutableListOf<Any>()
    collectHeld(held)

    if (held.isNotEmpty()) {
        invalid("A fault cannot hold a resource or a flow")
    }

    return leafOf(emptyMap())
}

/**
 * A leaf leaving the invocation. A resource leaves by the id the session keeps it under, a
 * collection as the leaves of its elements, a flow as its closure, a sealed value as its case and
 * the leaves of its fields.
 */
internal fun RuntimeValue.leaf(resources: SessionResources): Leaf? {
    if (this !is RuntimeValue.OfHandle) {
        return valueLeaf()
    }

    val held = mutableListOf<Any>()
    collectHeld(held)

    return if (held.isEmpty()) leafOf(emptyMap()) else keptLeaf(held, resources)
}

/**
 * Keeps the resources that the value holds, in its elements too, so the session keeps them before
 * the value is encoded. A flow of the value then finds the resources that it reads kept. The
 * output of an invocation names it as [reply], see [SessionResources.grant].
 */
internal fun RuntimeValue.keepResources(resources: SessionResources, reply: Long? = null) {
    if (this !is RuntimeValue.OfHandle) {
        return
    }

    val held = mutableListOf<Any>()
    collectHeld(held)

    held.forEach { value ->
        if (value.isResource()) {
            val _ = resources.grant(value, reply)
        }
    }
}

// The resources a handle holds are kept first, then its flows closed over, so a flow finds the
// resources it reads kept. The leaves are built after, without suspending for each of them.
private fun RuntimeValue.OfHandle.keptLeaf(
    held: List<Any>,
    resources: SessionResources
): Leaf? {
    val kept = HashMap<Any, Leaf>()

    held.forEach { value ->
        if (value.isResource()) {
            kept[ResourceKey(value)] = Leaf.OfResource(resources.grant(value))
        }
    }

    held.forEach { value ->
        when (value) {
            is FlowSource.Produced -> kept[value] = Leaf.OfFlow(value.closure(resources))
            is FlowSource.Widened -> kept[value] = Leaf.OfFlow(value.closure(resources))
        }
    }

    return leafOf(kept)
}

private fun RuntimeValue.valueLeaf(): Leaf? = asLeafValue().leaf?.let(Leaf::OfValue)

// The resources and flows a value holds, in its elements too.
@Suppress("UNCHECKED_CAST")
private fun RuntimeValue.collectHeld(held: MutableList<Any>) {
    if (this !is RuntimeValue.OfHandle) {
        return
    }

    when (val handle = value) {
        is HeldObject -> invalid("A handle never leaves the server")
        is FlowSource.Produced, is FlowSource.Widened -> held += handle
        is SealedValue -> handle.fields.collectHeld(held)
        is FlowSource.Client -> invalid("A flow of the client cannot leave the server")
        is FlowSource.Listed -> handle.elements.forEach { it.collectHeld(held) }
        is AutoCloseable, is SuspendCloseable -> held += handle

        is Map<*, *> -> (handle as Map<Element, Element>).forEach { [key, value] ->
            key.collectHeld(held)
            value.collectHeld(held)
        }

        is Collection<*> -> (handle as Elements).forEach { it.collectHeld(held) }
        else -> invalid("A handle cannot leave the server")
    }
}

private fun Element.collectHeld(held: MutableList<Any>) = leaves.forEach { it.collectHeld(held) }

// The leaf of a value whose resources and flows have theirs already.
@Suppress("UNCHECKED_CAST")
private fun RuntimeValue.leafOf(kept: Map<Any, Leaf>): Leaf? = when (this) {
    is RuntimeValue.OfHandle -> when (val handle = value) {
        is FlowSource.Produced, is FlowSource.Widened -> kept.getValue(handle)
        is SealedValue -> Leaf.OfSealed(handle.case, handle.fields.leafOf(kept))
        is FlowSource.Listed -> Leaf.OfList(handle.elements.map { it.leafOf(kept) })
        is AutoCloseable, is SuspendCloseable -> kept.getValue(ResourceKey(handle))
        is Set<*> -> Leaf.OfSet((handle as Elements).map { it.leafOf(kept) })

        is Map<*, *> -> Leaf.OfMap(
            (handle as Map<Element, Element>).entries.map { [key, value] ->
                key.leafOf(kept) to value.leafOf(kept)
            }
        )

        // A list, an array, or a view like the values of a map.
        is Collection<*> -> Leaf.OfList((handle as Elements).map { it.leafOf(kept) })
        else -> invalid("A handle cannot leave the server")
    }

    else -> valueLeaf()
}

private fun Element.leafOf(kept: Map<Any, Leaf>): List<Leaf?> = leaves.map { it.leafOf(kept) }

/**
 * A collection of the kind, each element given by its leaves. A program may change it.
 */
internal fun collectionHandle(
    type: ValueType<*>,
    elements: List<List<RuntimeValue>>
): RuntimeValue = RuntimeValue.OfHandle(
    when (type.nonNullable) {
        ValueType.OfSet -> elements.mapTo(LinkedHashSet(elements.size)) { Element(it) }
        else -> elements.mapTo(ArrayList(elements.size)) { Element(it) }
    }
)

/**
 * A map of the entries, each given by the leaves of its key and of its value.
 */
internal fun mapHandle(
    entries: List<Pair<List<RuntimeValue>, List<RuntimeValue>>>
): RuntimeValue = RuntimeValue.OfHandle(
    entries.associateTo(LinkedHashMap(entries.size)) { [key, value] ->
        Element(key) to Element(value)
    }
)

/**
 * A value of a sealed hierarchy, its case given by the leaves of its fields.
 */
internal fun sealedHandle(case: Short, fields: List<RuntimeValue>): RuntimeValue =
    RuntimeValue.OfHandle(SealedValue(case, Element(fields)))
