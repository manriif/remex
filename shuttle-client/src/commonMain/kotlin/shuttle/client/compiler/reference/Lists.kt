package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.operand.StreamPullOperand
import shuttle.client.compiler.variable.LocalVariable
import shuttle.instruction.AddArithmeticOperationInstruction
import shuttle.instruction.CreateListInstruction
import shuttle.instruction.EqualsListInstruction
import shuttle.instruction.FirstListInstruction
import shuttle.instruction.FirstOrNullListInstruction
import shuttle.instruction.GetOperationInstruction
import shuttle.instruction.GetOrNullListInstruction
import shuttle.instruction.GtComparisonOperationInstruction
import shuttle.instruction.IfFalseJumpInstruction
import shuttle.instruction.IncArithmeticOperationInstruction
import shuttle.instruction.IndexOfListInstruction
import shuttle.instruction.Instruction
import shuttle.instruction.LastIndexOfListInstruction
import shuttle.instruction.LastListInstruction
import shuttle.instruction.LastOrNullListInstruction
import shuttle.instruction.LtComparisonOperationInstruction
import shuttle.instruction.PlusElementListInstruction
import shuttle.instruction.PlusListInstruction
import shuttle.instruction.ReversedListInstruction
import shuttle.instruction.SizeOperationInstruction
import shuttle.instruction.SetListInstruction
import shuttle.instruction.CopyListInstruction
import shuttle.instruction.EqualsSetInstruction
import shuttle.instruction.MinusElementListInstruction
import shuttle.instruction.MinusListInstruction
import shuttle.instruction.ToSetInstruction
import shuttle.instruction.SubListInstruction
import shuttle.instruction.ToListInstruction
import shuttle.instruction.CreateMapInstruction
import shuttle.instruction.GetMapInstruction
import shuttle.instruction.KeysMapInstruction
import shuttle.instruction.ValuesMapInstruction
import shuttle.instruction.PutAllMapInstruction
import shuttle.instruction.PutMapInstruction
import shuttle.instruction.RemoveMapInstruction
import shuttle.client.compiler.reference.operand.ImportSource
import shuttle.reference.MapReference
import shuttle.instruction.AddAllListInstruction
import shuttle.instruction.AddAllSetInstruction
import shuttle.instruction.AddListInstruction
import shuttle.instruction.AddSetInstruction
import shuttle.instruction.ClearListInstruction
import shuttle.instruction.DropStackInstruction
import shuttle.instruction.DupStackInstruction
import shuttle.instruction.SortByDescendingListInstruction
import shuttle.instruction.SortByListInstruction
import shuttle.instruction.InsertListInstruction
import shuttle.instruction.RemoveAllListInstruction
import shuttle.instruction.RemoveAtListInstruction
import shuttle.instruction.RemoveListInstruction
import shuttle.instruction.RetainAllListInstruction
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.adapter.ReferenceImporterImpl
import shuttle.client.compiler.reference.operand.ElementHandle
import shuttle.client.compiler.reference.operand.ElementImportSource
import shuttle.client.field.FieldGetter
import shuttle.reference.BooleanReference
import shuttle.reference.CollectionReference
import shuttle.reference.FlowReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.OptionalReference
import shuttle.reference.SetReference
import shuttle.reference.StringReference
import shuttle.toShortChecking
import shuttle.value.ValueType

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
    presentOf(handle, element(handle))

///////////////////////////////////////////////////////////////////////////
// Search
///////////////////////////////////////////////////////////////////////////

internal fun <E> CollectionReferenceImpl<E>.indexOf(element: E): IntReference =
    BuiltinType.Int(elementOperand(element, ::IndexOfListInstruction))

internal fun <E> CollectionReferenceImpl<E>.lastIndexOf(element: E): IntReference =
    BuiltinType.Int(elementOperand(element, ::LastIndexOfListInstruction))

internal fun <E> CollectionReferenceImpl<E>.contains(element: E): BooleanReference =
    indexOf(element).impl.GreaterThanOrEqual(LiteralScopeImpl.Literal(0))

///////////////////////////////////////////////////////////////////////////
// Lists
///////////////////////////////////////////////////////////////////////////

internal fun <E> CollectionReferenceImpl<E>.subList(
    fromIndex: IntReference,
    toIndex: IntReference
): ListReference<E> =
    list(listOperand(SubListInstruction, fromIndex.impl.operand, toIndex.impl.operand))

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

// The elements in natural order, each its own key.
internal fun <E> CollectionReferenceImpl<E>.sorted(descending: Boolean): ListReference<E> =
    list(listOperand(sortBy(descending), Operand { it.addInstruction(DupStackInstruction) }))

// The elements ordered by the keys at the same index.
internal fun <E> CollectionReferenceImpl<E>.sortedBy(
    keys: CollectionReferenceImpl<*>,
    descending: Boolean
): ListReference<E> = list(listOperand(sortBy(descending), keys.operand))

private fun sortBy(descending: Boolean): Instruction =
    if (descending) SortByDescendingListInstruction else SortByListInstruction

///////////////////////////////////////////////////////////////////////////
// Sets
///////////////////////////////////////////////////////////////////////////

// The distinct elements, in order of first occurrence.
internal fun <E> CollectionReferenceImpl<E>.toSet(): SetReference<E> =
    set(listOperand(ToSetInstruction))

internal fun <E> CollectionReferenceImpl<E>.union(
    other: CollectionReferenceImpl<E>
): SetReference<E> = list(listOperand(PlusListInstruction, other.operand)).impl.toSet()

internal fun <E> CollectionReferenceImpl<E>.including(element: E): SetReference<E> =
    append(element).impl.toSet()

internal fun <E> CollectionReferenceImpl<E>.excluding(
    other: CollectionReferenceImpl<E>
): SetReference<E> = set(listOperand(MinusListInstruction, other.operand))

internal fun <E> CollectionReferenceImpl<E>.excluding(element: E): SetReference<E> =
    set(elementOperand(element, ::MinusElementListInstruction))

// Equal when they hold equal elements, in any order.
internal fun <E> CollectionReferenceImpl<E>.sameElements(
    other: CollectionReferenceImpl<E>
): BooleanReference = BuiltinType.Boolean(listOperand(EqualsSetInstruction, other.operand))

///////////////////////////////////////////////////////////////////////////
// Arrays
///////////////////////////////////////////////////////////////////////////

// A copy, which later changes of the array do not reach.
internal fun <E> CollectionReferenceImpl<E>.copy(): ListReference<E> =
    list(listOperand(CopyListInstruction))

// Replaces the element at the index, now. Unlike a list, an array gives nothing back.
internal fun <E> ArrayReferenceImpl<E>.write(block: Block<*>, index: IntReference, element: E) {
    indexedOperand(index, element, ::SetListInstruction).emit(block)
    block.addInstruction(DropStackInstruction)
}

// The elements in order, each read from its own handle, so the list builds them like the
// first one.
internal fun <E> listOfElements(first: E, rest: List<E>): ListReference<E> {
    val elements = listOf(first) + rest
    val fields = leavesOf(first).size.toShortChecking { "Reached the maximum number of fields" }
    val size = elements.size.toShortChecking { "Reached the maximum number of elements" }

    val operand = Operand { block ->
        elements.forEach { element -> pushElement(block, element) }
        block.addInstruction(CreateListInstruction(size, fields))
    }

    return ListReferenceImpl(operand) { element -> first.readFrom(element) }
}

// No elements yet. Each is built like the shape, which is known once the first one is added.
internal fun <E> emptyShaped(shape: () -> E): ListReferenceImpl<E> =
    ListReferenceImpl(EmptyListOperand) { element -> shape().readFrom(element) }

// No elements, built like these ones.
internal fun <E> CollectionReferenceImpl<E>.emptied(): ListReferenceImpl<E> = list(EmptyListOperand)

// The element of the handle, read field by field like the shape.
private fun <E> E.readFrom(element: ElementHandle, firstField: Int = 0): E {
    var field = firstField
    return mapLeaves { StreamPullOperand(element, field++.toShortChecking { FIELD_LIMIT }) }
}

private const val FIELD_LIMIT = "Reached the maximum number of fields"

private val EmptyListOperand = Operand { block ->
    block.addInstruction(CreateListInstruction(0, 0))
}

// The elements the flow gives, collected to its end.
internal fun <E> FlowReference<E>.toList(): ListReference<E> {
    val flow = impl
    val operand = Operand { block ->
        flow.operand.emit(block)
        block.addInstruction(ToListInstruction)
    }

    return ListReferenceImpl(operand, flow::element)
}

// No elements. The adapter builds the ones a mutable copy may get later.
internal fun <T, E> emptyList(adapter: ReferenceImportAdapter<T, E>): ListReferenceImpl<E> =
    ListReferenceImpl(EmptyListOperand) { element ->
        adapter.importFrom(ElementImportSource(element))
    }

// No entries. The adapters build the keys and values a mutable copy may get later.
internal fun <KT, K, VT, V> emptyMap(
    key: ReferenceImportAdapter<KT, K>,
    value: ReferenceImportAdapter<VT, V>
): MapReferenceImpl<K, V> = MapReferenceImpl(
    operand = EmptyListOperand,
    key = { element -> key.importFrom(ElementImportSource(element)) },
    value = { element, firstField -> value.importFrom(ElementImportSource(element, firstField)) }
)

private fun <T, E> ReferenceImportAdapter<T, E>.importFrom(source: ImportSource<T>): E =
    ReferenceImporterImpl(source, FieldGetter.self<T>()).use { importer ->
        run { importer.create() }
    }

///////////////////////////////////////////////////////////////////////////
// Mutable collections
///////////////////////////////////////////////////////////////////////////

// A mutable collection is made now and kept in a temporary local, so every use changes the same
// one. Its changes run now too, and keep their result in a temporary local.

// The list the operand makes anew, kept as it is.
internal fun <E> CollectionReferenceImpl<E>.created(block: Block<*>): MutableListReferenceImpl<E> =
    mutableList(operand.stored(block, "list", ValueType.OfList))

// A copy of the collection, not of its elements.
internal fun <E> CollectionReferenceImpl<E>.toMutableList(
    block: Block<*>
): MutableListReferenceImpl<E> =
    mutableList(listOperand(CopyListInstruction).stored(block, "list", ValueType.OfList))

// The distinct elements, in a new list.
internal fun <E> CollectionReferenceImpl<E>.toMutableSet(
    block: Block<*>
): MutableSetReferenceImpl<E> =
    mutableSet(listOperand(ToSetInstruction).stored(block, "set", ValueType.OfList))

// Always added, like a list.
internal fun <E> CollectionReferenceImpl<E>.addLast(block: Block<*>, element: E): BooleanReference {
    elementOperand(element, ::AddListInstruction).emit(block)
    return LiteralScopeImpl.Literal(true)
}

internal fun <E> MutableListReferenceImpl<E>.add(
    block: Block<*>,
    index: IntReference,
    element: E
) {
    indexedOperand(index, element, ::InsertListInstruction).emit(block)
}

// Added when absent, like a set.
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

// Replaces the element at the index and gives the one it replaced.
internal fun <E> MutableListReferenceImpl<E>.replace(
    block: Block<*>,
    index: IntReference,
    element: E
): E = element(
    indexedOperand(index, element, ::SetListInstruction)
        .stored(block, "element", ValueType.OfFlowElement)
)

internal fun CollectionReferenceImpl<*>.addAllLast(
    block: Block<*>,
    other: CollectionReferenceImpl<*>
): BooleanReference = listOperand(AddAllListInstruction, other.operand).changed(block)

// The elements it lacks, like a set.
internal fun CollectionReferenceImpl<*>.addAllAbsent(
    block: Block<*>,
    other: CollectionReferenceImpl<*>
): BooleanReference = listOperand(AddAllSetInstruction, other.operand).changed(block)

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

// The entries in order, each read from its own handle, so the map builds them like the first.
internal fun <K, V> mapOfEntries(entries: List<Pair<K, V>>): MapReference<K, V> {
    val (firstKey, firstValue) = entries.first()
    val keyFields = leavesOf(firstKey).size.toShortChecking { FIELD_LIMIT }
    val valueFields = leavesOf(firstValue).size.toShortChecking { FIELD_LIMIT }
    val size = entries.size.toShortChecking { "Reached the maximum number of entries" }

    val operand = Operand { block ->
        entries.forEach { (key, value) ->
            (leavesOf(key) + leavesOf(value)).asReversed().forEach { it.operand.emit(block) }
        }

        block.addInstruction(CreateMapInstruction(size, keyFields, valueFields))
    }

    return MapReferenceImpl(
        operand = operand,
        key = { element -> firstKey.readFrom(element) },
        value = { element, firstField -> firstValue.readFrom(element, firstField) }
    )
}

// The value of the key, or null when the map has none.
internal fun <K, V> MapReferenceImpl<K, V>.lookup(key: K): OptionalReference<V> {
    val keyFields = leavesOf(key).size

    val handle = Operand { block ->
        operand.emit(block)
        pushElement(block, key)
        block.addInstruction(GetMapInstruction(keyFields.toShortChecking { FIELD_LIMIT }))
    }

    return valueOf(handle, keyFields)
}

internal fun <K, V> MapReferenceImpl<K, V>.keys(): SetReference<K> {
    val keyFields = keyFields()
    return SetReferenceImpl(listOperand(KeysMapInstruction(keyFields)), key)
}

internal fun <K, V> MapReferenceImpl<K, V>.values(): ListReference<V> {
    val keyFields = keyFields()
    return ListReferenceImpl(listOperand(ValuesMapInstruction(keyFields))) { value(it, 0) }
}

///////////////////////////////////////////////////////////////////////////
// Mutable maps
///////////////////////////////////////////////////////////////////////////

// The map the operand makes anew, kept as it is.
internal fun <K, V> MapReferenceImpl<K, V>.createdMap(
    block: Block<*>
): MutableMapReferenceImpl<K, V> = mutableMap(operand.stored(block, "map", ValueType.OfList))

// A copy of the entries, not of the keys and values.
internal fun <K, V> MapReferenceImpl<K, V>.toMutableMap(
    block: Block<*>
): MutableMapReferenceImpl<K, V> =
    mutableMap(listOperand(CopyListInstruction).stored(block, "map", ValueType.OfList))

// Gives the value it replaced, or null.
internal fun <K, V> MutableMapReferenceImpl<K, V>.put(
    block: Block<*>,
    newKey: K,
    newValue: V
): OptionalReference<V> {
    val keyFields = leavesOf(newKey).size
    val valueFields = leavesOf(newValue).size.toShortChecking { FIELD_LIMIT }

    val previous = Operand { inner ->
        operand.emit(inner)
        (leavesOf(newKey) + leavesOf(newValue)).asReversed().forEach { it.operand.emit(inner) }

        inner.addInstruction(
            PutMapInstruction(keyFields.toShortChecking { FIELD_LIMIT }, valueFields)
        )
    }

    return valueOf(previous.stored(block, "previous", ValueType.OfFlowElement), keyFields)
}

// Gives the value it removed, or null.
internal fun <K, V> MutableMapReferenceImpl<K, V>.remove(
    block: Block<*>,
    oldKey: K
): OptionalReference<V> {
    val keyFields = leavesOf(oldKey).size

    val removed = Operand { inner ->
        operand.emit(inner)
        pushElement(inner, oldKey)
        inner.addInstruction(RemoveMapInstruction(keyFields.toShortChecking { FIELD_LIMIT }))
    }

    return valueOf(removed.stored(block, "removed", ValueType.OfFlowElement), keyFields)
}

internal fun MutableMapReferenceImpl<*, *>.putAll(block: Block<*>, other: MapReferenceImpl<*, *>) {
    listOperand(PutAllMapInstruction(keyFields()), other.operand).emit(block)
}

// The value of the entry the handle holds, or null when it is null.
private fun <V> MapReferenceImpl<*, V>.valueOf(
    entry: Operand,
    keyFields: Int
): OptionalReference<V> = presentOf(entry, value({ block -> entry.emit(block) }, keyFields))

// The fields of a key, counted on a key that is never read.
private fun MapReferenceImpl<*, *>.keyFields(): Short =
    leavesOf(key { error("A sample key is never read") }).size.toShortChecking { FIELD_LIMIT }

///////////////////////////////////////////////////////////////////////////
// Text
///////////////////////////////////////////////////////////////////////////

// Like Kotlin's toString: [a, b], each element like its own text.
// A map is written in braces, {a=1}.
internal fun <E> CollectionReferenceImpl<E>.text(): StringReference {
    val list = this
    val braced = this is MapReferenceImpl<*, *>

    return BuiltinType.String(Operand { block ->
        val index = block.variables.createLocal("index", ValueType.OfInt, temporary = true)
        val text = block.variables.createLocal("text", ValueType.OfString, temporary = true)
        val condition = block.label("list_text_condition")
        val separated = block.label("list_text_separated")
        val end = block.label("list_text_end")

        LiteralScopeImpl.Literal(if (braced) "{" else "[").impl.operand.emit(block)
        text.store(block)
        LiteralScopeImpl.Literal(0).impl.operand.emit(block)
        index.store(block)

        // While the index is below the size.
        condition.place()
        index.emit(block)
        list.size.impl.operand.emit(block)
        block.addInstruction(LtComparisonOperationInstruction)
        block.addInstruction { IfFalseJumpInstruction(end.index) }

        // A separator before every element but the first.
        index.emit(block)
        LiteralScopeImpl.Literal(0).impl.operand.emit(block)
        block.addInstruction(GtComparisonOperationInstruction)
        block.addInstruction { IfFalseJumpInstruction(separated.index) }
        text.append(block, LiteralScopeImpl.Literal(", ").impl.operand)
        separated.place()

        val element = list.element(Operand { inner ->
            list.operand.emit(inner)
            index.emit(inner)
            inner.addInstruction(GetOperationInstruction)
        })

        text.append(block, textOf(element).impl.operand)

        index.emit(block)
        block.addInstruction(IncArithmeticOperationInstruction)
        index.store(block)
        block.jump(condition)

        end.place()
        text.emit(block)
        LiteralScopeImpl.Literal(if (braced) "}" else "]").impl.operand.emit(block)
        block.addInstruction(AddArithmeticOperationInstruction)
    })
}

private fun LocalVariable<String>.append(
    block: Block<*>,
    other: Operand
) {
    emit(block)
    other.emit(block)
    block.addInstruction(AddArithmeticOperationInstruction)
    store(block)
}

///////////////////////////////////////////////////////////////////////////
// Operands
///////////////////////////////////////////////////////////////////////////

// The list, the operands, then the instruction.
private fun CollectionReferenceImpl<*>.listOperand(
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
    val fields = leavesOf(element).size.toShortChecking { "Reached the maximum number of fields" }

    return Operand { block ->
        operand.emit(block)
        pushElement(block, element)
        block.addInstruction(instruction(fields))
    }
}

// The collection, the index, the element, then the instruction made for its number of fields.
private fun <E> CollectionReferenceImpl<E>.indexedOperand(
    index: IntReference,
    element: E,
    instruction: (fields: Short) -> Instruction
): Operand {
    val fields = leavesOf(element).size.toShortChecking { "Reached the maximum number of fields" }

    return Operand { block ->
        operand.emit(block)
        index.impl.operand.emit(block)
        pushElement(block, element)
        block.addInstruction(instruction(fields))
    }
}

// The leaves of an element, its first field on top, like call arguments.
private fun pushElement(block: Block<*>, element: Any?) {
    leavesOf(element).asReversed().forEach { it.operand.emit(block) }
}
