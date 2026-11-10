package shuttle.client.compiler.reference

import shuttle.client.dsl.reference.MutableEntryReference
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.ElementHandle
import shuttle.client.dsl.reference.MutableCollectionReference
import shuttle.client.dsl.reference.MutableListReference
import shuttle.client.dsl.reference.MutableMapReference
import shuttle.client.dsl.reference.MutableSetReference
import shuttle.client.dsl.reference.ReferenceInternal
import shuttle.client.dsl.reference.referenceToString
import shuttle.client.dsl.reference.resolved
import shuttle.reference.ArrayReference
import shuttle.reference.BooleanReference
import shuttle.reference.CollectionReference
import shuttle.reference.ListReference
import shuttle.reference.MapReference
import shuttle.reference.SetReference
import shuttle.value.ValueType

// A list, a set, a map or an array, mutable or not, a handle to its elements on the server. An
// element is read field by field from its handle, like the element of a flow, so the collection
// builds it the way its source does. Its value type tells the server which Kotlin collection
// holds it.
internal sealed class CollectionReferenceImpl<E>(
    final override val operand: Operand,
    private val createElement: (element: ElementHandle) -> E
) : ReferenceInternal<CollectionReferenceImpl<E>> {

    // The element whose handle the operand pushes, read anew wherever it is used.
    fun element(handle: Operand): E = createElement { block -> handle.emit(block) }

    // The same elements, read as a flow.
    fun asFlow(): FlowReferenceImpl<E> = FlowReferenceImpl(operand, createElement)

    // Another collection of the same elements.
    fun list(operand: Operand): ListReferenceImpl<E> = ListReferenceImpl(operand, createElement)

    fun set(operand: Operand): SetReferenceImpl<E> = SetReferenceImpl(operand, createElement)

    fun array(operand: Operand): ArrayReferenceImpl<E> = ArrayReferenceImpl(operand, createElement)

    fun mutableList(operand: Operand): MutableListReferenceImpl<E> =
        MutableListReferenceImpl(operand, createElement)

    fun mutableSet(operand: Operand): MutableSetReferenceImpl<E> =
        MutableSetReferenceImpl(operand, createElement)

    fun view(operand: Operand): CollectionViewImpl<E> = CollectionViewImpl(operand, createElement)

    fun mutableView(operand: Operand): MutableCollectionViewImpl<E> =
        MutableCollectionViewImpl(operand, createElement)

    final override fun toString(): String = referenceToString()
}

internal open class ListReferenceImpl<E>(
    operand: Operand,
    createElement: (element: ElementHandle) -> E
) : CollectionReferenceImpl<E>(operand, createElement),
    ListReference<E> {

    override val valueType: ValueType<*>
        get() = ValueType.OfList

    override fun withOperand(operand: Operand): ListReferenceImpl<E> = list(operand)
}

internal open class SetReferenceImpl<E>(
    operand: Operand,
    createElement: (element: ElementHandle) -> E
) : CollectionReferenceImpl<E>(operand, createElement),
    SetReference<E> {

    override val valueType: ValueType<*>
        get() = ValueType.OfSet

    override fun withOperand(operand: Operand): SetReferenceImpl<E> = set(operand)
}

// A collection that is neither a list nor a set, like the values of a map.
internal open class CollectionViewImpl<E>(
    operand: Operand,
    createElement: (element: ElementHandle) -> E
) : CollectionReferenceImpl<E>(operand, createElement),
    CollectionReference<E> {

    override val valueType: ValueType<*>
        get() = ValueType.OfList

    override fun withOperand(operand: Operand): CollectionViewImpl<E> = view(operand)
}

// A list or a set a program changes. Each adds an element its own way.
internal sealed interface MutableCollectionReferenceImpl<E> : MutableCollectionReference<E> {

    fun add(block: Block<*>, element: E): BooleanReference
}

internal class MutableListReferenceImpl<E>(
    operand: Operand,
    createElement: (element: ElementHandle) -> E
) : ListReferenceImpl<E>(operand, createElement),
    MutableListReference<E>,
    MutableCollectionReferenceImpl<E> {

    override fun withOperand(operand: Operand): MutableListReferenceImpl<E> = mutableList(operand)

    override fun add(block: Block<*>, element: E): BooleanReference = addLast(block, element)
}

// The values of a mutable map, which removing a value changes. Like Kotlin, adding throws
// UnsupportedOperationException.
internal class MutableCollectionViewImpl<E>(
    operand: Operand,
    createElement: (element: ElementHandle) -> E
) : CollectionViewImpl<E>(operand, createElement),
    MutableCollectionReference<E>,
    MutableCollectionReferenceImpl<E> {

    override fun withOperand(operand: Operand): MutableCollectionViewImpl<E> = mutableView(operand)

    override fun add(block: Block<*>, element: E): BooleanReference = addAbsent(block, element)
}

internal class MutableSetReferenceImpl<E>(
    operand: Operand,
    createElement: (element: ElementHandle) -> E
) : SetReferenceImpl<E>(operand, createElement),
    MutableSetReference<E>,
    MutableCollectionReferenceImpl<E> {

    override fun withOperand(operand: Operand): MutableSetReferenceImpl<E> = mutableSet(operand)

    override fun add(block: Block<*>, element: E): BooleanReference = addAbsent(block, element)
}

// A map, a handle to its keys and values. Read as a collection, it gives its entries. A key is
// read from the first fields of its entry, the value from the fields after it. A value read alone
// starts at the first field.
internal open class MapReferenceImpl<K, V>(
    operand: Operand,
    val key: (element: ElementHandle) -> K,
    val value: (element: ElementHandle, firstField: Int) -> V
) : CollectionReferenceImpl<Map.Entry<K, V>>(operand, { element -> entryOf(element, key, value) }),
    MapReference<K, V> {

    override val valueType: ValueType<*>
        get() = ValueType.OfMap

    override fun withOperand(operand: Operand): MapReferenceImpl<K, V> =
        MapReferenceImpl(operand, key, value)

    fun mutableMap(operand: Operand): MutableMapReferenceImpl<K, V> =
        MutableMapReferenceImpl(operand, key, value)
}

internal class MutableMapReferenceImpl<K, V>(
    operand: Operand,
    key: (element: ElementHandle) -> K,
    value: (element: ElementHandle, firstField: Int) -> V
) : MapReferenceImpl<K, V>(operand, key, value),
    MutableMapReference<K, V> {

    override fun withOperand(operand: Operand): MutableMapReferenceImpl<K, V> = mutableMap(operand)
}

internal class EntryImpl<K, V>(override val key: K, override val value: V) : Map.Entry<K, V>

internal class MutableEntryImpl<K, V>(
    override val key: K,
    override val value: V,
    val map: MutableMapReferenceImpl<K, V>
) : MutableEntryReference<K, V>

internal fun <K, V> entryOf(
    element: ElementHandle,
    key: (element: ElementHandle) -> K,
    value: (element: ElementHandle, firstField: Int) -> V
): Map.Entry<K, V> {
    val entryKey = key(element)
    return EntryImpl(entryKey, value(element, leavesOf(entryKey).size))
}

internal class ArrayReferenceImpl<E>(
    operand: Operand,
    createElement: (element: ElementHandle) -> E
) : CollectionReferenceImpl<E>(operand, createElement),
    ArrayReference<E> {

    override val valueType: ValueType<*>
        get() = ValueType.OfList

    override fun withOperand(operand: Operand): ArrayReferenceImpl<E> = array(operand)
}

@Suppress("UNCHECKED_CAST")
internal val <E> CollectionReference<E>.impl: CollectionReferenceImpl<E>
    get() = resolved<CollectionReferenceImpl<*>>() as CollectionReferenceImpl<E>

@Suppress("UNCHECKED_CAST")
internal val <E> MutableListReference<E>.impl: MutableListReferenceImpl<E>
    get() = resolved<MutableListReferenceImpl<*>>() as MutableListReferenceImpl<E>

@Suppress("UNCHECKED_CAST")
internal val <E> MutableCollectionReference<E>.mutable: MutableCollectionReferenceImpl<E>
    get() = resolved<MutableCollectionReferenceImpl<*>>() as MutableCollectionReferenceImpl<E>

@Suppress("UNCHECKED_CAST")
internal val <K, V> MapReference<K, V>.impl: MapReferenceImpl<K, V>
    get() = resolved<MapReferenceImpl<*, *>>() as MapReferenceImpl<K, V>

@Suppress("UNCHECKED_CAST")
internal val <K, V> MutableMapReference<K, V>.impl: MutableMapReferenceImpl<K, V>
    get() = resolved<MutableMapReferenceImpl<*, *>>() as MutableMapReferenceImpl<K, V>

@Suppress("UNCHECKED_CAST")
internal val <K, V> MutableEntryReference<K, V>.impl: MutableEntryImpl<K, V>
    get() = this as? MutableEntryImpl<K, V>
        ?: error("${this::class.simpleName} is not an entry of the Shuttle client")

@Suppress("UNCHECKED_CAST")
internal val <E> ArrayReference<E>.impl: ArrayReferenceImpl<E>
    get() = resolved<ArrayReferenceImpl<*>>() as ArrayReferenceImpl<E>
