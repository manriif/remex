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
package remex.client.compiler.reference

import remex.adapter.Adapter
import remex.adapter.SealedTwin
import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.client.compiler.literal.Literals
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.compiler.reference.operand.StreamPullOperand
import remex.client.dsl.reference.MutableEntryReference
import remex.client.dsl.reference.MutableListReference
import remex.client.toShortChecking
import remex.internal.instruction.AddAllListInstruction
import remex.internal.instruction.AddListInstruction
import remex.internal.instruction.AddSetInstruction
import remex.internal.instruction.ClearListInstruction
import remex.internal.instruction.ContainsKeyMapInstruction
import remex.internal.instruction.ContainsListInstruction
import remex.internal.instruction.ContainsValueMapInstruction
import remex.internal.instruction.CopyListInstruction
import remex.internal.instruction.CopyMapInstruction
import remex.internal.instruction.CreateListInstruction
import remex.internal.instruction.CreateMapInstruction
import remex.internal.instruction.DropStackInstruction
import remex.internal.instruction.DupStackInstruction
import remex.internal.instruction.EntriesMapInstruction
import remex.internal.instruction.EqualsListInstruction
import remex.internal.instruction.FillListInstruction
import remex.internal.instruction.FirstListInstruction
import remex.internal.instruction.FirstOrNullListInstruction
import remex.internal.instruction.GetMapInstruction
import remex.internal.instruction.GetOperationInstruction
import remex.internal.instruction.GetOrNullListInstruction
import remex.internal.instruction.IfFalseJumpInstruction
import remex.internal.instruction.IncArithmeticOperationInstruction
import remex.internal.instruction.IndexOfListInstruction
import remex.internal.instruction.InsertListInstruction
import remex.internal.instruction.Instruction
import remex.internal.instruction.KeysMapInstruction
import remex.internal.instruction.LastIndexOfListInstruction
import remex.internal.instruction.LastListInstruction
import remex.internal.instruction.LastOrNullListInstruction
import remex.internal.instruction.LtComparisonOperationInstruction
import remex.internal.instruction.MinusElementListInstruction
import remex.internal.instruction.MinusKeyMapInstruction
import remex.internal.instruction.MinusKeysMapInstruction
import remex.internal.instruction.MinusListInstruction
import remex.internal.instruction.PlusElementListInstruction
import remex.internal.instruction.PlusEntryMapInstruction
import remex.internal.instruction.PlusListInstruction
import remex.internal.instruction.PlusMapInstruction
import remex.internal.instruction.PutAllMapInstruction
import remex.internal.instruction.PutMapInstruction
import remex.internal.instruction.RemoveAllListInstruction
import remex.internal.instruction.RemoveAtListInstruction
import remex.internal.instruction.RemoveListInstruction
import remex.internal.instruction.RemoveMapInstruction
import remex.internal.instruction.ReplaceAllListInstruction
import remex.internal.instruction.RetainAllListInstruction
import remex.internal.instruction.ReversedListInstruction
import remex.internal.instruction.SetListInstruction
import remex.internal.instruction.SizeOperationInstruction
import remex.internal.instruction.SortByDescendingListInstruction
import remex.internal.instruction.SortByListInstruction
import remex.internal.instruction.SubListInstruction
import remex.internal.instruction.ToListInstruction
import remex.internal.instruction.ToMapInstruction
import remex.internal.instruction.ToSetInstruction
import remex.internal.instruction.ValuesMapInstruction
import remex.internal.value.ValueType
import remex.reference.BooleanReference
import remex.reference.CollectionReference
import remex.reference.FlowReference
import remex.reference.IntReference
import remex.reference.ListReference
import remex.reference.MapReference
import remex.reference.OptionalReference
import remex.reference.PairReference
import remex.reference.SetReference
import remex.reference.StringReference

// The operations of a list. An element is read from the handle an instruction pushes, so it is
// read anew wherever it is used. An element given as an operand is pushed like call arguments.

///////////////////////////////////////////////////////////////////////////
// Access
///////////////////////////////////////////////////////////////////////////

internal val CollectionReferenceImpl<*>.size: IntReference
    get() = BuiltinType.Int(listOperand(SizeOperationInstruction))

internal fun <E> CollectionReferenceImpl<E>.elementAt(index: IntReference): E =
    element(listOperand(GetOperationInstruction, index.impl.operand))

internal fun <E> CollectionReferenceImpl<E>.getOrNull(index: IntReference): OptionalReference<E> =
    elementOrNull(listOperand(GetOrNullListInstruction, index.impl.operand))

internal fun <E> CollectionReferenceImpl<E>.first(): E = element(listOperand(FirstListInstruction))

internal fun <E> CollectionReferenceImpl<E>.last(): E = element(listOperand(LastListInstruction))

internal fun <E> CollectionReferenceImpl<E>.firstOrNull(): OptionalReference<E> =
    elementOrNull(listOperand(FirstOrNullListInstruction))

internal fun <E> CollectionReferenceImpl<E>.lastOrNull(): OptionalReference<E> =
    elementOrNull(listOperand(LastOrNullListInstruction))

// Present when the handle is, which is null out of range or for an empty list.
private fun <E> CollectionReferenceImpl<E>.elementOrNull(handle: Operand): OptionalReference<E> =
    readOrNull(handle, element(handle))

///////////////////////////////////////////////////////////////////////////
// Search
///////////////////////////////////////////////////////////////////////////

internal fun <E> CollectionReferenceImpl<E>.indexOf(element: E): IntReference =
    BuiltinType.Int(elementOperand(element, ::IndexOfListInstruction))

internal fun <E> CollectionReferenceImpl<E>.lastIndexOf(element: E): IntReference =
    BuiltinType.Int(elementOperand(element, ::LastIndexOfListInstruction))

/**
 * A set finds the element by its hash, a list compares each element.
 */
internal fun <E> CollectionReferenceImpl<E>.contains(element: E): BooleanReference =
    BuiltinType.Boolean(elementOperand(element, ::ContainsListInstruction))

///////////////////////////////////////////////////////////////////////////
// Lists
///////////////////////////////////////////////////////////////////////////

internal fun <E> CollectionReferenceImpl<E>.subList(
    fromIndex: IntReference,
    toIndex: IntReference
): ListReference<E> =
    list(listOperand(SubListInstruction, fromIndex.impl.operand, toIndex.impl.operand))

internal fun <E> CollectionReferenceImpl<E>.mutableSubList(
    fromIndex: IntReference,
    toIndex: IntReference
): MutableListReference<E> =
    mutableList(listOperand(SubListInstruction, fromIndex.impl.operand, toIndex.impl.operand))

internal fun <E> CollectionReferenceImpl<E>.concat(
    other: CollectionReference<E>
): ListReference<E> = list(listOperand(PlusListInstruction, other.impl.operand))

internal fun <E> CollectionReferenceImpl<E>.append(element: E): ListReference<E> =
    list(elementOperand(element, ::PlusElementListInstruction))

internal fun <E> CollectionReferenceImpl<E>.reversed(): ListReference<E> =
    list(listOperand(ReversedListInstruction))

internal fun <E> CollectionReferenceImpl<E>.equalTo(
    other: CollectionReferenceImpl<E>
): BooleanReference = BuiltinType.Boolean(listOperand(EqualsListInstruction, other.operand))

/**
 * The elements in natural order, each its own key.
 */
internal fun <E> CollectionReferenceImpl<E>.sorted(descending: Boolean): ListReference<E> {
    val keys = Operand { block ->
        block.addInstruction(DupStackInstruction)
        orderKeys(block)
    }

    return list(listOperand(sortBy(descending), keys))
}

/**
 * The elements ordered by the keys at the same index.
 */
internal fun <E> CollectionReferenceImpl<E>.sortedBy(
    keys: CollectionReferenceImpl<*>,
    descending: Boolean
): ListReference<E> {
    val ordered = Operand { block ->
        keys.operand.emit(block)
        keys.orderKeys(block)
    }

    return list(listOperand(sortBy(descending), ordered))
}

private fun sortBy(descending: Boolean): Instruction =
    if (descending) SortByDescendingListInstruction else SortByListInstruction

///////////////////////////////////////////////////////////////////////////
// Sets
///////////////////////////////////////////////////////////////////////////

/**
 * The distinct elements, in order of first occurrence.
 */
internal fun <E> CollectionReferenceImpl<E>.toSet(): SetReference<E> =
    set(listOperand(ToSetInstruction))

// The receiver is a list, so the server gives a list, like Kotlin's minus.

internal fun <E> CollectionReferenceImpl<E>.without(
    other: CollectionReferenceImpl<E>
): ListReference<E> = list(listOperand(MinusListInstruction, other.operand))

internal fun <E> CollectionReferenceImpl<E>.without(element: E): ListReference<E> =
    list(elementOperand(element, ::MinusElementListInstruction))

// The receiver is a set, so the server gives a set, like Kotlin's plus and minus.

internal fun <E> CollectionReferenceImpl<E>.union(
    other: CollectionReferenceImpl<E>
): SetReference<E> = set(listOperand(PlusListInstruction, other.operand))

internal fun <E> CollectionReferenceImpl<E>.including(element: E): SetReference<E> =
    set(elementOperand(element, ::PlusElementListInstruction))

internal fun <E> CollectionReferenceImpl<E>.excluding(
    other: CollectionReferenceImpl<E>
): SetReference<E> = set(listOperand(MinusListInstruction, other.operand))

internal fun <E> CollectionReferenceImpl<E>.excluding(element: E): SetReference<E> =
    set(elementOperand(element, ::MinusElementListInstruction))

/**
 * Equal like Kotlin's equals: lists in order, sets and maps in any order.
 */
internal fun <E> CollectionReferenceImpl<E>.sameElements(
    other: CollectionReferenceImpl<E>
): BooleanReference = equalTo(other)

///////////////////////////////////////////////////////////////////////////
// Arrays
///////////////////////////////////////////////////////////////////////////

/**
 * A copy, which later changes of the array do not reach.
 */
internal fun <E> CollectionReferenceImpl<E>.copy(): ListReference<E> =
    list(listOperand(CopyListInstruction))

/**
 * The elements of the array read as a list, which later writes of the array reach.
 */
internal fun <E> ArrayReferenceImpl<E>.view(): ListReferenceImpl<E> = list(operand)

/**
 * The array the operand makes anew, kept as it is.
 */
internal fun <E> CollectionReferenceImpl<E>.createdArray(block: Block<*>): ArrayReferenceImpl<E> =
    array(operand.stored(block, "array", ValueType.OfList))

/**
 * Replaces every element with this one, now.
 */
internal fun <E> CollectionReferenceImpl<E>.fill(block: Block<*>, element: E) {
    elementOperand(element, ::FillListInstruction).emit(block)
}

/**
 * Replaces the elements with those of the other collection, in order, now. An in-place sort or
 * reverse writes back its result so.
 */
internal fun CollectionReferenceImpl<*>.replaceAll(
    block: Block<*>,
    other: CollectionReferenceImpl<*>
) {
    listOperand(ReplaceAllListInstruction, other.operand).emit(block)
}

/**
 * Replaces the element at the index, now. Unlike a list, an array gives nothing back.
 */
internal fun <E> ArrayReferenceImpl<E>.write(block: Block<*>, index: IntReference, element: E) {
    indexedOperand(index, element, ::SetListInstruction).emit(block)
    block.addInstruction(DropStackInstruction)
}

/**
 * The elements in order, each read from its own handle, so the list builds them like the
 * first one. They share one shape, like the elements of Kotlin's listOf(null, 1).
 * A value of a sealed hierarchy is one leaf, a case given by its twin a value of its case. Read
 * back, elements of one case are twins of it again.
 */
internal fun <E> listOfElements(first: E, rest: List<E>): ListReference<E> {
    val given = listOf(first) + rest
    val shared = shapeOf(given)
    val elements = given.map { it.inShapeOf(shared) }
    val shape = elements.first()
    val fields = leavesOf(shape).size.toShortChecking { "Reached the maximum number of fields" }
    val size = elements.size.toShortChecking { "Reached the maximum number of elements" }

    val operand = Operand { block ->
        elements.forEach { pushElement(block, it) }
        block.addInstruction(CreateListInstruction(size, fields))
    }

    val case = (first as? SealedTwin<*, *>)?.takeIf { given.all { it!!::class == first::class } }

    @Suppress("UNCHECKED_CAST")
    return ListReferenceImpl(operand) { element ->
        val value = shape.readFrom(element)
        val twin = case?.let { twinOf(it.caseType().cases.single().adapter, value.elementOf()) }

        (twin ?: value) as E
    }
}

// The handle of a sealed value read from an element, for its twin to read the fields of its case.
private fun Any?.elementOf(): ElementHandle {
    val operand = (this as SealedReferenceImpl<*>).operand
    return ElementHandle(operand::emit)
}

/**
 * No elements yet. Each is built like the shape, which is known once the first one is added.
 */
internal fun <E> emptyShaped(shape: () -> E): ListReferenceImpl<E> =
    ListReferenceImpl(EmptyListOperand) { shape().readFrom(it) }

/**
 * No elements, built like these ones.
 */
internal fun <E> CollectionReferenceImpl<E>.emptied(): ListReferenceImpl<E> = list(EmptyListOperand)

/**
 * The element of the handle, read field by field like the shape.
 */
internal fun <E> E.readFrom(element: ElementHandle, firstField: Int = 0): E {
    var field = firstField
    return mapLeaves { StreamPullOperand(element, field++.toShortChecking { FIELD_LIMIT }) }
}

private const val FIELD_LIMIT = "Reached the maximum number of fields"

private val EmptyListOperand = Operand { block ->
    block.addInstruction(CreateListInstruction(0, 0))
}

/**
 * The elements the flow gives, collected to its end.
 */
internal fun <E> FlowReference<E>.toList(): ListReference<E> {
    val flow = impl
    val operand = Operand { block ->
        flow.operand.emit(block)
        block.addInstruction(ToListInstruction)
    }

    return ListReferenceImpl(operand, flow::element)
}

/**
 * No elements. The adapter builds the ones a mutable copy may get later.
 */
internal fun <T, E> emptyList(adapter: Adapter<T, E>): ListReferenceImpl<E> =
    ListReferenceImpl(EmptyListOperand) { pulled(adapter, it) }

internal fun <T, E> emptySet(adapter: Adapter<T, E>): SetReferenceImpl<E> =
    emptyList(adapter).let { it.set(it.listOperand(ToSetInstruction)) }

private val EmptyMapOperand = Operand { block ->
    block.addInstruction(CreateMapInstruction(0, 0, 0))
}

/**
 * No entries. The adapters build the keys and values a mutable copy may get later.
 */
internal fun <KT, K, VT, V> emptyMap(
    key: Adapter<KT, K>,
    value: Adapter<VT, V>
): MapReferenceImpl<K, V> = MapReferenceImpl(
    operand = EmptyMapOperand,
    key = { pulled(key, it) },
    value = { element, firstField ->
        pulled(value, element, firstField)
    }
)

///////////////////////////////////////////////////////////////////////////
// Mutable collections
///////////////////////////////////////////////////////////////////////////

// A mutable collection is made now and kept in a temporary local, so every use changes the same
// one. Its changes run now too, and keep their result in a temporary local.

/**
 * The list the operand makes anew, kept as it is.
 */
internal fun <E> CollectionReferenceImpl<E>.created(block: Block<*>): MutableListReferenceImpl<E> =
    mutableList(operand.stored(block, "list", ValueType.OfList))

/**
 * A copy of the collection, not of its elements. An empty one is made anew instead.
 */
internal fun <E> CollectionReferenceImpl<E>.toMutableList(
    block: Block<*>
): MutableListReferenceImpl<E> = if (operand === EmptyListOperand) {
    created(block)
} else {
    mutableList(listOperand(CopyListInstruction).stored(block, "list", ValueType.OfList))
}

/**
 * The distinct elements, in a new set.
 */
internal fun <E> CollectionReferenceImpl<E>.toMutableSet(
    block: Block<*>
): MutableSetReferenceImpl<E> =
    mutableSet(listOperand(ToSetInstruction).stored(block, "set", ValueType.OfSet))

/**
 * Always added, like a list.
 */
internal fun <E> CollectionReferenceImpl<E>.addLast(block: Block<*>, element: E): BooleanReference {
    elementOperand(element, ::AddListInstruction).emit(block)
    return Literals.Literal(true)
}

internal fun <E> MutableListReferenceImpl<E>.add(
    block: Block<*>,
    index: IntReference,
    element: E
) {
    indexedOperand(index, element, ::InsertListInstruction).emit(block)
}

/**
 * Added when absent, like a set.
 */
internal fun <E> CollectionReferenceImpl<E>.addAbsent(
    block: Block<*>,
    element: E
): BooleanReference = elementOperand(element, ::AddSetInstruction).changed(block)

internal fun <E> CollectionReferenceImpl<E>.remove(block: Block<*>, element: E): BooleanReference =
    elementOperand(element, ::RemoveListInstruction).changed(block)

internal fun <E> MutableListReferenceImpl<E>.removeAt(block: Block<*>, index: IntReference): E =
    element(
        listOperand(RemoveAtListInstruction, index.impl.operand)
            .stored(block, "element", ValueType.OfFlowElement)
    )

/**
 * Replaces the element at the index and gives the one it replaced.
 */
internal fun <E> MutableListReferenceImpl<E>.replace(
    block: Block<*>,
    index: IntReference,
    element: E
): E = element(
    indexedOperand(index, element, ::SetListInstruction)
        .stored(block, "element", ValueType.OfFlowElement)
)

/**
 * A set adds the elements it lacks.
 */
internal fun CollectionReferenceImpl<*>.addAll(
    block: Block<*>,
    other: CollectionReferenceImpl<*>
): BooleanReference = listOperand(AddAllListInstruction, other.operand).changed(block)

internal fun CollectionReferenceImpl<*>.removeAll(
    block: Block<*>,
    other: CollectionReferenceImpl<*>
): BooleanReference = listOperand(RemoveAllListInstruction, other.operand).changed(block)

internal fun CollectionReferenceImpl<*>.retainAll(
    block: Block<*>,
    other: CollectionReferenceImpl<*>
): BooleanReference = listOperand(RetainAllListInstruction, other.operand).changed(block)

internal fun CollectionReferenceImpl<*>.clear(block: Block<*>) {
    listOperand(ClearListInstruction).emit(block)
}

// Whether the change the operand makes changed the collection.
private fun Operand.changed(block: Block<*>): BooleanReference =
    BuiltinType.Boolean(stored(block, "changed", ValueType.OfBoolean))

private fun <T> Operand.stored(block: Block<*>, name: String, type: ValueType<T>): Operand {
    val variable = block.variables.createLocal(name, type, temporary = true)

    emit(block)
    variable.store(block)

    return variable
}

///////////////////////////////////////////////////////////////////////////
// Maps
///////////////////////////////////////////////////////////////////////////

/**
 * The entries in order, each read from its own handle, so the map builds them like the first.
 */
internal fun <K, V> mapOfEntries(pairs: List<PairReference<K, V>>): MapReference<K, V> {
    val keys = shapeOf(pairs.map { it.impl.first })
    val values = shapeOf(pairs.map { it.impl.second })
    val entries = pairs.map { it.impl.first.inShapeOf(keys) to it.impl.second.inShapeOf(values) }
    val [firstKey, firstValue] = entries.first()
    val keyFields = leavesOf(firstKey).size.toShortChecking { FIELD_LIMIT }
    val valueFields = leavesOf(firstValue).size.toShortChecking { FIELD_LIMIT }
    val size = entries.size.toShortChecking { "Reached the maximum number of entries" }

    val operand = Operand { block ->
        entries.forEach { [key, value] ->
            (leavesOf(key) + leavesOf(value)).asReversed().forEach { it.operand.emit(block) }
        }

        block.addInstruction(CreateMapInstruction(size, keyFields, valueFields))
    }

    return MapReferenceImpl(
        operand = operand,
        key = { firstKey.readFrom(it) },
        value = { element, firstField ->
            firstValue.readFrom(element, firstField)
        }
    )
}

/**
 * The value of the key, or null when the map has none.
 */
internal fun <K, V> MapReferenceImpl<K, V>.lookup(key: K): OptionalReference<V> =
    valueOf(keyOperand(key, ::GetMapInstruction))

internal fun <K, V> MapReferenceImpl<K, V>.containsKey(key: K): BooleanReference =
    BuiltinType.Boolean(keyOperand(key, ::ContainsKeyMapInstruction))

internal fun <K, V> MapReferenceImpl<K, V>.containsValue(value: V): BooleanReference {
    val shaped = shapedValue(value)
    val valueFields = leavesOf(shaped).size.toShortChecking { FIELD_LIMIT }

    return BuiltinType.Boolean { block ->
        operand.emit(block)
        pushElement(block, shaped)
        block.addInstruction(ContainsValueMapInstruction(valueFields))
    }
}

// Views of the map, which later changes of the map reach. Each use views the same map, so a
// mutable view needs no temporary local.

internal fun <K, V> MapReferenceImpl<K, V>.entries(): SetReferenceImpl<Map.Entry<K, V>> {
    val keyFields = leavesOf(key { error("A sample key is never read") }).size
    return set(listOperand(EntriesMapInstruction(keyFields.toShortChecking { FIELD_LIMIT })))
}

/**
 * The entries read in place, for a loop that never stores them.
 */
internal val <K, V> MapReferenceImpl<K, V>.entryView: SetReference<Map.Entry<K, V>>
    get() = set(operand)

/**
 * The entries read in place, each changing the map, for a loop that never stores them.
 */
internal val <K, V> MutableMapReferenceImpl<K, V>.mutableEntryView:
    SetReferenceImpl<MutableEntryReference<K, V>>
    get() = SetReferenceImpl(operand) { mutableEntryOf(it) }

/**
 * A new list of the entries as pairs, like Kotlin's toList.
 */
internal fun <K, V> MapReferenceImpl<K, V>.pairs(): ListReference<PairReference<K, V>> =
    ListReferenceImpl(listOperand(CopyListInstruction)) { element ->
        val entry = entryOf(element, key, value)
        PairReferenceImpl(entry.key, entry.value)
    }

/**
 * The pairs as a new map, like Kotlin's toMap.
 */
internal fun <K, V> CollectionReferenceImpl<PairReference<K, V>>.toMap(): MapReference<K, V> {
    val sample = element { error("A sample pair is never read") }.impl
    val keyFields = leavesOf(sample.first).size.toShortChecking { FIELD_LIMIT }

    return MapReferenceImpl(
        operand = listOperand(ToMapInstruction(keyFields)),
        key = { sample.first.readFrom(it) },
        value = { element, firstField ->
            sample.second.readFrom(element, firstField)
        }
    )
}

// New maps, like Kotlin's plus and minus. Not named so, since the member operators of
// MapOperations would win.

internal fun <K, V> MapReferenceImpl<K, V>.withEntry(
    pair: PairReference<K, V>
): MapReference<K, V> =
    reading(entryOperand(pair.impl.first, pair.impl.second, ::PlusEntryMapInstruction))

internal fun <K, V> MapReferenceImpl<K, V>.merged(
    other: MapReferenceImpl<K, V>
): MapReference<K, V> = reading(listOperand(PlusMapInstruction, other.operand))

internal fun <K, V> MapReferenceImpl<K, V>.withoutKey(key: K): MapReference<K, V> =
    reading(keyOperand(key, ::MinusKeyMapInstruction))

internal fun <K, V> MapReferenceImpl<K, V>.withoutKeys(
    keys: CollectionReferenceImpl<K>
): MapReference<K, V> = reading(listOperand(MinusKeysMapInstruction, keys.operand))

/**
 * No entries, read like those of the map.
 */
internal fun <K, V> MapReferenceImpl<K, V>.emptied(): MapReferenceImpl<K, V> =
    reading(EmptyMapOperand)

/**
 * No entries yet. The keys and values are read like those the factories give, which may only be
 * known once the first entry is put.
 */
internal fun <K, V> emptyShapedMap(
    key: (element: ElementHandle) -> K,
    value: (element: ElementHandle, firstField: Int) -> V
): MapReferenceImpl<K, V> = MapReferenceImpl(EmptyMapOperand, key, value)

// Another map, read like this one.
private fun <K, V> MapReferenceImpl<K, V>.reading(operand: Operand): MapReferenceImpl<K, V> =
    MapReferenceImpl(operand, key, value)

/**
 * The entries of a mutable map, each reading its value from the map.
 */
internal fun <K, V> MutableMapReferenceImpl<K, V>.mutableEntries(
): MutableSetReferenceImpl<MutableEntryReference<K, V>> {
    val entries = entries()
    return MutableSetReferenceImpl(entries.operand) { mutableEntryOf(it) }
}

// The key read from the entry, the value from the map.
private fun <K, V> MutableMapReferenceImpl<K, V>.mutableEntryOf(
    element: ElementHandle
): MutableEntryReference<K, V> {
    val entryKey = key(element)
    return MutableEntryImpl(entryKey, lookup(entryKey).optional.OrThrow(), this)
}

internal fun <K, V> MapReferenceImpl<K, V>.keys(): SetReferenceImpl<K> =
    SetReferenceImpl(listOperand(KeysMapInstruction), key)

internal fun <K, V> MapReferenceImpl<K, V>.values(): CollectionViewImpl<V> =
    CollectionViewImpl(listOperand(ValuesMapInstruction)) { value(it, 0) }

// The map, the key, then the instruction made for the number of fields of the key.
private fun <K> MapReferenceImpl<K, *>.keyOperand(
    key: K,
    instruction: (keyFields: Short) -> Instruction
): Operand {
    val shaped = shapedKey(key)
    val keyFields = leavesOf(shaped).size.toShortChecking { FIELD_LIMIT }

    return Operand { block ->
        operand.emit(block)
        pushElement(block, shaped)
        block.addInstruction(instruction(keyFields))
    }
}

///////////////////////////////////////////////////////////////////////////
// Mutable maps
///////////////////////////////////////////////////////////////////////////

/**
 * The map the operand makes anew, kept as it is.
 */
internal fun <K, V> MapReferenceImpl<K, V>.createdMap(
    block: Block<*>
): MutableMapReferenceImpl<K, V> = mutableMap(operand.stored(block, "map", ValueType.OfMap))

/**
 * A copy of the entries, not of the keys and values. An empty one is made anew instead.
 */
internal fun <K, V> MapReferenceImpl<K, V>.toMutableMap(
    block: Block<*>
): MutableMapReferenceImpl<K, V> = if (operand === EmptyMapOperand) {
    createdMap(block)
} else {
    mutableMap(listOperand(CopyMapInstruction).stored(block, "map", ValueType.OfMap))
}

/**
 * Gives the value it replaced, or null.
 */
internal fun <K, V> MutableMapReferenceImpl<K, V>.put(
    block: Block<*>,
    newKey: K,
    newValue: V
): OptionalReference<V> {
    val previous = entryOperand(newKey, newValue, ::PutMapInstruction)
    return valueOf(previous.stored(block, "previous", ValueType.OfFlowElement))
}

/**
 * Gives the value it removed, or null.
 */
internal fun <K, V> MutableMapReferenceImpl<K, V>.remove(
    block: Block<*>,
    oldKey: K
): OptionalReference<V> {
    val removed = keyOperand(oldKey, ::RemoveMapInstruction)
    return valueOf(removed.stored(block, "removed", ValueType.OfFlowElement))
}

internal fun MutableMapReferenceImpl<*, *>.putAll(block: Block<*>, other: MapReferenceImpl<*, *>) {
    listOperand(PutAllMapInstruction, other.operand).emit(block)
}

// The map, the entry, its key on top, then the instruction made for its numbers of fields.
private fun <K, V> MapReferenceImpl<K, V>.entryOperand(
    key: K,
    value: V,
    instruction: (keyFields: Short, valueFields: Short) -> Instruction
): Operand {
    val shapedKey = shapedKey(key)
    val shapedValue = shapedValue(value)
    val keyFields = leavesOf(shapedKey).size.toShortChecking { FIELD_LIMIT }
    val valueFields = leavesOf(shapedValue).size.toShortChecking { FIELD_LIMIT }

    return Operand { block ->
        operand.emit(block)
        pushElement(block, shapedValue)
        pushElement(block, shapedKey)
        block.addInstruction(instruction(keyFields, valueFields))
    }
}

// The value the handle holds, or null when it is null.
private fun <V> MapReferenceImpl<*, V>.valueOf(handle: Operand): OptionalReference<V> =
    readOrNull(handle, value({ handle.emit(it) }, 0))

///////////////////////////////////////////////////////////////////////////
// Text
///////////////////////////////////////////////////////////////////////////

/**
 * Like Kotlin's toString: [a, b], each element like its own text. A map is written in braces,
 * {a=1}. The server writes builtins itself, and joins the texts the client writes for any other
 * element.
 */
internal fun <E> CollectionReferenceImpl<E>.text(): StringReference {
    val braced = this is MapReferenceImpl<*, *>
    val texts = if (holdsBuiltins) this else texts().impl

    return texts.joinToString(
        separator = Literals.Literal(", "),
        prefix = Literals.Literal(if (braced) "{" else "["),
        postfix = Literals.Literal(if (braced) "}" else "]"),
        limit = Literals.Literal(-1),
        truncated = Literals.Literal("...")
    )
}

// The text of each element, in a new list. A set or a map is read by index from a copy as a list.
private fun <E> CollectionReferenceImpl<E>.texts(): ListReference<StringReference> {
    val listed = when (this) {
        is ListReferenceImpl<*>, is ArrayReferenceImpl<*> -> this
        else -> list(listOperand(CopyListInstruction))
    }

    return leafList(BuiltinType.String) { block ->
        val list = block.variables.createLocal("list", ValueType.OfList, temporary = true)
        val index = block.variables.createLocal("index", ValueType.OfInt, temporary = true)
        val texts = block.variables.createLocal("texts", ValueType.OfList, temporary = true)
        val condition = block.label("list_text_condition")
        val end = block.label("list_text_end")

        listed.operand.emit(block)
        list.store(block)
        EmptyListOperand.emit(block)
        texts.store(block)
        Literals.Literal(0).impl.operand.emit(block)
        index.store(block)

        // While the index is below the size.
        condition.place()
        index.emit(block)
        list.emit(block)
        block.addInstruction(SizeOperationInstruction)
        block.addInstruction(LtComparisonOperationInstruction)
        block.addInstruction { IfFalseJumpInstruction(end.index) }

        val element = listed.element { inner ->
            list.emit(inner)
            index.emit(inner)
            inner.addInstruction(GetOperationInstruction)
        }

        texts.emit(block)
        textOf(element).impl.operand.emit(block)
        block.addInstruction(AddListInstruction(1))

        index.emit(block)
        block.addInstruction(IncArithmeticOperationInstruction)
        index.store(block)
        block.jump(condition)

        end.place()
        texts.emit(block)
    }
}

///////////////////////////////////////////////////////////////////////////
// Operands
///////////////////////////////////////////////////////////////////////////

/**
 * The list, the operands, then the instruction.
 */
internal fun CollectionReferenceImpl<*>.listOperand(
    instruction: Instruction,
    vararg operands: Operand
): Operand = Operand { block ->
    operand.emit(block)
    operands.forEach { it.emit(block) }
    block.addInstruction(instruction)
}

// The list, the element, then the instruction made for its number of fields.
private fun <E> CollectionReferenceImpl<E>.elementOperand(
    element: E,
    instruction: (fields: Short) -> Instruction
): Operand {
    val shaped = shaped(element)
    val fields = leavesOf(shaped).size.toShortChecking { "Reached the maximum number of fields" }

    return Operand { block ->
        operand.emit(block)
        pushElement(block, shaped)
        block.addInstruction(instruction(fields))
    }
}

// The collection, the index, the element, then the instruction made for its number of fields.
private fun <E> CollectionReferenceImpl<E>.indexedOperand(
    index: IntReference,
    element: E,
    instruction: (fields: Short) -> Instruction
): Operand {
    val shaped = shaped(element)
    val fields = leavesOf(shaped).size.toShortChecking { "Reached the maximum number of fields" }

    return Operand { block ->
        operand.emit(block)
        index.impl.operand.emit(block)
        pushElement(block, shaped)
        block.addInstruction(instruction(fields))
    }
}

// The leaves of an element, its first field on top, like call arguments.
private fun pushElement(block: Block<*>, element: Any?) {
    leavesOf(element).asReversed().forEach { it.operand.emit(block) }
}

// A value written in the shape of those the collection holds, like Kotlin adding null to a list
// of a nullable type.
private fun <E> CollectionReferenceImpl<E>.shaped(element: E): E =
    element.inShapeOf(element { error("A sample element is never read") })

private fun <K> MapReferenceImpl<K, *>.shapedKey(key: K): K =
    key.inShapeOf(key { error("A sample key is never read") })

private fun <V> MapReferenceImpl<*, V>.shapedValue(value: V): V =
    value.inShapeOf(value(ElementHandle { error("A sample value is never read") }, 0))
