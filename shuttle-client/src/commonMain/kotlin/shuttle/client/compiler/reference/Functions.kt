package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.ElementHandle
import shuttle.client.compiler.reference.operand.StreamPullOperand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.internal.instruction.BytesListInstruction
import shuttle.internal.instruction.CharsStringListInstruction
import shuttle.internal.instruction.ChunkedListInstruction
import shuttle.internal.instruction.ContainsAllListInstruction
import shuttle.internal.instruction.CreateByteArrayInstruction
import shuttle.internal.instruction.DistinctByListInstruction
import shuttle.internal.instruction.DropLastListInstruction
import shuttle.internal.instruction.DropListInstruction
import shuttle.internal.instruction.DropStackInstruction
import shuttle.internal.instruction.InsertAllListInstruction
import shuttle.internal.instruction.Instruction
import shuttle.internal.instruction.IntersectListInstruction
import shuttle.internal.instruction.LinesStringListInstruction
import shuttle.internal.instruction.MaxIndexListInstruction
import shuttle.internal.instruction.MinIndexListInstruction
import shuttle.internal.instruction.RandomListInstruction
import shuttle.internal.instruction.RequireElementListInstruction
import shuttle.internal.instruction.ShuffleListInstruction
import shuttle.internal.instruction.ShuffledListInstruction
import shuttle.internal.instruction.SplitStringListInstruction
import shuttle.internal.instruction.TakeLastListInstruction
import shuttle.internal.instruction.TakeListInstruction
import shuttle.internal.instruction.WindowedListInstruction
import shuttle.internal.instruction.ZipListInstruction
import shuttle.internal.value.ValueType
import shuttle.reference.ArrayReference
import shuttle.reference.BooleanReference
import shuttle.reference.BuiltinReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.ByteReference
import shuttle.reference.CharReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.OptionalReference
import shuttle.reference.PairReference
import shuttle.reference.SetReference
import shuttle.reference.StringReference

// Kotlin's collection functions the server runs in one step. Those taking a lambda are loops,
// written in CollectionLoops.

///////////////////////////////////////////////////////////////////////////
// Reading
///////////////////////////////////////////////////////////////////////////

// The index of the first greatest or least element, the collection holding builtins or keys.
internal fun CollectionReferenceImpl<*>.bestIndex(max: Boolean): IntReference {
    val instruction = if (max) MaxIndexListInstruction else MinIndexListInstruction

    return BuiltinType.Int(Operand { block ->
        operand.emit(block)
        orderKeys(block)
        block.addInstruction(instruction)
    })
}

// Makes the keys of the list on the stack ones the server orders by their first leaf. A builtin
// or an enum is one already. A composite a service declares is ranked among the keys, after its
// presence when it is nullable.
internal fun CollectionReferenceImpl<*>.orderKeys(block: Block<*>) {
    when (val key = element(Operand { error("A sample element is never read") })) {
        is CompositeReferenceImpl<*, *> -> key.rank(block, optional = false)

        is OptionalReferenceInternal<*> -> {
            val composite = key.value as? CompositeReferenceImpl<*, *>
            composite?.rank(block, optional = !key.checksItself)
        }
    }
}

// The first greatest or least element, null when there is none.
internal fun <E> CollectionReferenceImpl<E>.bestOrNull(max: Boolean): OptionalReference<E> =
    getOrNull(bestIndex(max))

internal fun CollectionReferenceImpl<*>.containsAll(
    other: CollectionReferenceImpl<*>
): BooleanReference = BuiltinType.Boolean(listOperand(ContainsAllListInstruction, other.operand))

internal fun <E> CollectionReferenceImpl<E>.random(): E =
    element(listOperand(RandomListInstruction))

// The value, which NoSuchElementException replaces when it is null, like Kotlin's first { }
// without a match. Each leaf checks the presence.
internal fun <T> OptionalReference<T>.required(message: String): T {
    val optional = optionalOf(this)
    val text = LiteralScopeImpl.Literal(message)

    return optional.value.mapLeaves { leaf ->
        Operand { block ->
            optional.operand.emit(block)
            text.impl.operand.emit(block)
            block.addInstruction(RequireElementListInstruction)
            block.addInstruction(DropStackInstruction)
            leaf.operand.emit(block)
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// New collections
///////////////////////////////////////////////////////////////////////////

internal fun <E> CollectionReferenceImpl<E>.distinct(): ListReference<E> = toSet().impl.copy()

// The elements whose key, at the same index, is seen first.
internal fun <E> CollectionReferenceImpl<E>.distinctBy(
    keys: CollectionReferenceImpl<*>
): ListReference<E> = list(listOperand(DistinctByListInstruction, keys.operand))

internal fun <E> CollectionReferenceImpl<E>.intersect(
    other: CollectionReferenceImpl<E>
): SetReference<E> = set(listOperand(IntersectListInstruction, other.operand))

internal fun <E> CollectionReferenceImpl<E>.unionOf(
    other: CollectionReferenceImpl<E>
): SetReference<E> = toSet().impl.union(other)

internal fun <E> CollectionReferenceImpl<E>.subtract(
    other: CollectionReferenceImpl<E>
): SetReference<E> = toSet().impl.excluding(other)

// Each pair holds the fields of an element, then those of the other at the same index.
internal fun <E, R> CollectionReferenceImpl<E>.zip(
    other: CollectionReferenceImpl<R>
): ListReference<PairReference<E, R>> {
    val first = element { error("A sample element is never read") }
    val second = other.element { error("A sample element is never read") }

    return ListReferenceImpl(listOperand(ZipListInstruction, other.operand)) { element ->
        val read = first.readFrom(element)
        PairReferenceImpl(read, second.readFrom(element, leavesOf(read).size))
    }
}

internal fun <E> CollectionReferenceImpl<E>.chunked(
    size: IntReference
): ListReference<ListReference<E>> =
    nestedLists(listOperand(ChunkedListInstruction, size.impl.operand))

internal fun <E> CollectionReferenceImpl<E>.windowed(
    size: IntReference,
    step: IntReference,
    partialWindows: BooleanReference
): ListReference<ListReference<E>> = nestedLists(
    listOperand(
        WindowedListInstruction,
        size.impl.operand,
        step.impl.operand,
        partialWindows.impl.operand
    )
)

// A list of lists, each held by the only field of its element.
private fun <E> CollectionReferenceImpl<E>.nestedLists(
    operand: Operand
): ListReference<ListReference<E>> {
    val shape = emptied()
    return ListReferenceImpl(operand) { element -> shape.readFrom(element) }
}

internal fun <E> CollectionReferenceImpl<E>.take(count: IntReference): ListReference<E> =
    counted(TakeListInstruction, count)

internal fun <E> CollectionReferenceImpl<E>.takeLast(count: IntReference): ListReference<E> =
    counted(TakeLastListInstruction, count)

internal fun <E> CollectionReferenceImpl<E>.drop(count: IntReference): ListReference<E> =
    counted(DropListInstruction, count)

internal fun <E> CollectionReferenceImpl<E>.dropLast(count: IntReference): ListReference<E> =
    counted(DropLastListInstruction, count)

private fun <E> CollectionReferenceImpl<E>.counted(
    instruction: Instruction,
    count: IntReference
): ListReference<E> = list(listOperand(instruction, count.impl.operand))

internal fun <E> CollectionReferenceImpl<E>.shuffled(): ListReference<E> =
    list(listOperand(ShuffledListInstruction))

///////////////////////////////////////////////////////////////////////////
// In place
///////////////////////////////////////////////////////////////////////////

internal fun CollectionReferenceImpl<*>.shuffle(block: Block<*>) {
    listOperand(ShuffleListInstruction).emit(block)
}

internal fun CollectionReferenceImpl<*>.insertAll(
    block: Block<*>,
    index: IntReference,
    other: CollectionReferenceImpl<*>
): BooleanReference {
    val inserted = listOperand(InsertAllListInstruction, index.impl.operand, other.operand)
    val changed = block.variables.createLocal("changed", ValueType.OfBoolean, temporary = true)

    inserted.emit(block)
    changed.store(block)

    return BuiltinType.Boolean(changed)
}

///////////////////////////////////////////////////////////////////////////
// Strings and byte arrays
///////////////////////////////////////////////////////////////////////////

// The delimiters are strings or chars, a char splitting like its string.
internal fun StringReference.split(
    delimiters: ArrayReference<*>,
    ignoreCase: BooleanReference,
    limit: IntReference
): ListReference<StringReference> = leafList(BuiltinType.String) { block ->
    impl.operand.emit(block)
    delimiters.impl.operand.emit(block)
    ignoreCase.impl.operand.emit(block)
    limit.impl.operand.emit(block)
    block.addInstruction(SplitStringListInstruction)
}

internal fun StringReference.lines(): ListReference<StringReference> =
    leafList(BuiltinType.String) { block ->
        impl.operand.emit(block)
        block.addInstruction(LinesStringListInstruction)
    }

internal fun StringReference.chars(): ListReference<CharReference> =
    leafList(BuiltinType.Char) { block ->
        impl.operand.emit(block)
        block.addInstruction(CharsStringListInstruction)
    }

// Like Kotlin's ByteArray(size), filled with zeros.
internal fun byteArrayOf(size: IntReference): ByteArrayReference =
    BuiltinType.ByteArray(Operand { block ->
        size.impl.operand.emit(block)
        block.addInstruction(CreateByteArrayInstruction)
    })

internal fun ByteArrayReference.bytes(): ListReference<ByteReference> =
    leafList(BuiltinType.Byte) { block ->
        impl.operand.emit(block)
        block.addInstruction(BytesListInstruction)
    }

// A list of builtins, each the only field of its element.
private fun <P : BuiltinReference<P>> leafList(
    type: BuiltinType<*, P>,
    operand: Operand
): ListReference<P> = ListReferenceImpl(operand) { element: ElementHandle ->
    type(StreamPullOperand(element, 0))
}
