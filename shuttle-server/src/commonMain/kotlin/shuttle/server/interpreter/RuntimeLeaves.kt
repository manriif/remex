package shuttle.server.interpreter

import shuttle.internal.session.Layout
import shuttle.internal.session.Leaf
import shuttle.internal.value.ValueType
import shuttle.server.resource.ResourceKey
import shuttle.server.resource.SessionResources

// A pushed export, encoded by the layout of its local.
internal class Export(val layout: Layout, private val value: RuntimeValue) {

    val isFlow: Boolean
        get() = layout is Layout.Flow

    // A resource leaves the invocation by the id the session keeps it under, a collection as the
    // leaves of its elements, a flow as its closure or the collection it reads.
    fun leaf(resources: SessionResources): Leaf? = value.leaf(resources)
}

// The leaf of a value a fault holds, which is never a resource, a handle nor a flow, since a fault
// outlives the call raising it.
@Suppress("UNCHECKED_CAST")
internal fun RuntimeValue.faultLeaf(): Leaf? = when (this) {
    is RuntimeValue.OfHandle -> when (val handle = value) {
        is SealedValue -> Leaf.OfSealed(handle.case, handle.fields.faultLeaves())
        is Set<*> -> Leaf.OfSet((handle as Elements).map { it.faultLeaves() })

        is Map<*, *> -> Leaf.OfMap(
            (handle as Map<Element, Element>).entries.map { (key, value) ->
                key.faultLeaves() to value.faultLeaves()
            }
        )

        is Collection<*> -> Leaf.OfList((handle as Elements).map {
            it.faultLeaves()
        })

        else -> invalid("A fault cannot hold a resource, a handle or a flow")
    }

    else -> asLeafValue().leaf?.let(Leaf::OfValue)
}

private fun Element.faultLeaves(): List<Leaf?> = leaves.map { it.faultLeaf() }

// A leaf leaving the invocation. A resource leaves by the id the session keeps it under, a
// collection as the leaves of its elements, a flow as its closure, a sealed value as its case and
// the leaves of its fields.
internal fun RuntimeValue.leaf(resources: SessionResources): Leaf? {
    if (this !is RuntimeValue.OfHandle) {
        return valueLeaf()
    }

    val held = mutableListOf<Any>()
    collectHeld(held)

    return if (held.isEmpty()) leafOf(emptyMap()) else keptLeaf(held, resources)
}

// The resources a handle holds are kept first, then its flows closed over, so a flow finds the
// resources it reads kept. The leaves are built after, without suspending for each of them.
private fun RuntimeValue.OfHandle.keptLeaf(
    held: List<Any>,
    resources: SessionResources
): Leaf? {
    val kept = HashMap<Any, Leaf>()

    held.forEach { value ->
        if (value is AutoCloseable) {
            kept[ResourceKey(value)] = Leaf.OfResource(resources.keep(value))
        }
    }

    held.forEach { value ->
        if (value is FlowSource.Produced) {
            kept[value] = Leaf.OfFlow(value.closure(resources))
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
        is FlowSource.Produced -> held += handle
        is SealedValue -> handle.fields.collectHeld(held)
        is FlowSource.Client -> invalid("A flow of the client cannot leave the server")
        is AutoCloseable -> held += handle

        is Map<*, *> -> (handle as Map<Element, Element>).forEach { (key, value) ->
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
        is FlowSource.Produced -> kept.getValue(handle)
        is SealedValue -> Leaf.OfSealed(handle.case, handle.fields.leafOf(kept))
        is AutoCloseable -> kept.getValue(ResourceKey(handle))
        is Set<*> -> Leaf.OfSet((handle as Elements).map { it.leafOf(kept) })

        is Map<*, *> -> Leaf.OfMap(
            (handle as Map<Element, Element>).entries.map { (key, value) ->
                key.leafOf(kept) to value.leafOf(kept)
            }
        )

        // A list, an array, or a view like the values of a map.
        is Collection<*> -> {
            Leaf.OfList((handle as Elements).map { it.leafOf(kept) })
        }

        else -> invalid("A handle cannot leave the server")
    }

    else -> valueLeaf()
}

private fun Element.leafOf(kept: Map<Any, Leaf>): List<Leaf?> = leaves.map { it.leafOf(kept) }

// A collection of the kind, each element given by its leaves. A program may change it.
internal fun collectionHandle(
    type: ValueType<*>,
    elements: List<List<RuntimeValue>>
): RuntimeValue = RuntimeValue.OfHandle(
    when (type.nonNullable) {
        ValueType.OfSet -> elements.mapTo(LinkedHashSet(elements.size)) { Element(it) }
        else -> elements.mapTo(ArrayList(elements.size)) { Element(it) }
    }
)

// A map of the entries, each given by the leaves of its key and of its value.
internal fun mapHandle(
    entries: List<Pair<List<RuntimeValue>, List<RuntimeValue>>>
): RuntimeValue = RuntimeValue.OfHandle(
    entries.associateTo(LinkedHashMap(entries.size)) { (key, value) ->
        Element(key) to Element(value)
    }
)

// A value of a sealed hierarchy, its case given by the leaves of its fields.
internal fun sealedHandle(case: Short, fields: List<RuntimeValue>): RuntimeValue =
    RuntimeValue.OfHandle(SealedValue(case, Element(fields)))
