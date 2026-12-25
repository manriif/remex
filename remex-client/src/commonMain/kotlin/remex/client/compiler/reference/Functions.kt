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

import remex.adapter.Twin
import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.client.compiler.literal.Literals
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.compiler.reference.operand.StreamPullOperand
import remex.internal.instruction.BytesListInstruction
import remex.internal.instruction.CharsStringListInstruction
import remex.internal.instruction.ChunkedListInstruction
import remex.internal.instruction.ContainsAllListInstruction
import remex.internal.instruction.CreateByteArrayInstruction
import remex.internal.instruction.DistinctByListInstruction
import remex.internal.instruction.DropLastListInstruction
import remex.internal.instruction.DropListInstruction
import remex.internal.instruction.DropStackInstruction
import remex.internal.instruction.InsertAllListInstruction
import remex.internal.instruction.Instruction
import remex.internal.instruction.IntersectListInstruction
import remex.internal.instruction.JoinToStringListInstruction
import remex.internal.instruction.LinesStringListInstruction
import remex.internal.instruction.MaxIndexListInstruction
import remex.internal.instruction.MinIndexListInstruction
import remex.internal.instruction.RandomListInstruction
import remex.internal.instruction.RequireElementListInstruction
import remex.internal.instruction.ShuffleListInstruction
import remex.internal.instruction.ShuffledListInstruction
import remex.internal.instruction.SplitStringListInstruction
import remex.internal.instruction.SumListInstruction
import remex.internal.instruction.TakeLastListInstruction
import remex.internal.instruction.TakeListInstruction
import remex.internal.instruction.WindowedListInstruction
import remex.internal.instruction.ZipListInstruction
import remex.internal.value.ValueType
import remex.reference.ArrayReference
import remex.reference.BooleanReference
import remex.reference.BuiltinReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.CharReference
import remex.reference.IntReference
import remex.reference.ListReference
import remex.reference.NumberReference
import remex.reference.OptionalReference
import remex.reference.PairReference
import remex.reference.SetReference
import remex.reference.StringReference

// Kotlin's collection functions the server runs in one step. Those taking a lambda are loops,
// written in CollectionLoops.

///////////////////////////////////////////////////////////////////////////
// Reading
///////////////////////////////////////////////////////////////////////////

/**
 * The index of the first greatest or least element, the collection holding builtins or keys.
 */
internal fun CollectionReferenceImpl<*>.bestIndex(max: Boolean): IntReference {
    val instruction = if (max) MaxIndexListInstruction else MinIndexListInstruction

    return BuiltinType.Int { block ->
        operand.emit(block)
        orderKeys(block)
        block.addInstruction(instruction)
    }
}

/**
 * Makes the keys of the list on the stack ones the server orders by their first leaf. A builtin
 * or an enum is one already. A composite a service declares, or a comparable model, is ranked
 * among the keys, after its presence when it is nullable.
 */
internal fun CollectionReferenceImpl<*>.orderKeys(block: Block<*>) {
    when (val key = element { error("A sample element is never read") }) {
        is CompositeReferenceImpl<*, *> -> key.rank(block, optional = false)
        is Twin<*> -> key.rank(block, optional = false)

        is OptionalReferenceInternal<*> -> when (val value = key.value) {
            is CompositeReferenceImpl<*, *> -> value.rank(block, optional = !key.checksItself)
            is Twin<*> -> value.rank(block, optional = !key.checksItself)
        }
    }
}

internal fun CollectionReferenceImpl<*>.containsAll(
    other: CollectionReferenceImpl<*>
): BooleanReference = BuiltinType.Boolean(listOperand(ContainsAllListInstruction, other.operand))

internal fun <E> CollectionReferenceImpl<E>.random(): E =
    element(listOperand(RandomListInstruction))

/**
 * The value, which NoSuchElementException replaces when it is null, like Kotlin's first { }
 * without a match. Each leaf checks the presence. A builtin or a sealed value is its own presence,
 * which the check gives back, so it is read once.
 */
internal fun <T> OptionalReference<T>.required(message: String): T {
    val optional = optionalOf(this)
    val text = Literals.Literal(message)
    val value = optional.value
    val single = optional.checksItself &&
            (value is BuiltinReferenceInternal<*> || value is SealedReferenceImpl<*>)

    return value.mapLeaves { leaf ->
        Operand { block ->
            optional.operand.emit(block)
            text.impl.operand.emit(block)
            block.addInstruction(RequireElementListInstruction)

            if (!single) {
                block.addInstruction(DropStackInstruction)
                leaf.operand.emit(block)
            }
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Sums and texts
///////////////////////////////////////////////////////////////////////////

/**
 * The numbers added up from the zero, which gives the type of the sum, like Kotlin's sum.
 */
internal fun <N : NumberReference<N>> CollectionReferenceImpl<*>.sum(zero: N): N =
    zero.mapLeaves { leaf ->
        Operand { block ->
            operand.emit(block)
            leaf.operand.emit(block)
            block.addInstruction(SumListInstruction)
        }
    }

/**
 * The sum of the numbers, of their own type. Bytes and shorts sum to an Int, which their type
 * cannot hold, so their Sum gives its own zero.
 */
internal fun <N : NumberReference<N>> CollectionReferenceImpl<N>.sum(): N {
    val sample = element { error("A sample element is never read") }

    val zero = when (leavesOf(sample).single().valueType) {
        ValueType.OfInt -> Literals.Literal(0)
        ValueType.OfLong -> Literals.Literal(0L)
        ValueType.OfFloat -> Literals.Literal(0f)
        ValueType.OfDouble -> Literals.Literal(0.0)
        else -> error("Bytes and shorts sum to an Int, through their own Sum")
    }

    return sum(sample.mapLeaves { leavesOf(zero).single().operand })
}

/**
 * Whether the server writes the text of the elements itself: builtins, maybe null, or the entries
 * of a map whose keys and values are. The client writes any other element.
 */
internal val CollectionReferenceImpl<*>.holdsBuiltins: Boolean
    get() = when (this) {
        is MapReferenceImpl<*, *> -> {
            val entry = element { error("A sample entry is never read") }
            isBuiltin(entry.key) && isBuiltin(entry.value)
        }

        else -> isBuiltin(element { error("A sample element is never read") })
    }

// A nullable builtin is its own check, and so is an optional of one.
private fun isBuiltin(value: Any?): Boolean = when (value) {
    is BuiltinReferenceInternal<*> -> true
    is OptionalReferenceInternal<*> -> value.checksItself && isBuiltin(value.value)
    else -> false
}

/**
 * Like Kotlin's joinToString, on elements whose text the server writes, as [holdsBuiltins] tells.
 */
internal fun CollectionReferenceImpl<*>.joinToString(
    separator: StringReference,
    prefix: StringReference,
    postfix: StringReference,
    limit: IntReference,
    truncated: StringReference
): StringReference = BuiltinType.String(
    listOperand(
        JoinToStringListInstruction,
        separator.impl.operand,
        prefix.impl.operand,
        postfix.impl.operand,
        limit.impl.operand,
        truncated.impl.operand
    )
)

///////////////////////////////////////////////////////////////////////////
// New collections
///////////////////////////////////////////////////////////////////////////

internal fun <E> CollectionReferenceImpl<E>.distinct(): ListReference<E> = toSet().impl.copy()

/**
 * The elements whose key, at the same index, is seen first.
 */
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

/**
 * Each pair holds the fields of an element, then those of the other at the same index.
 */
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
    return ListReferenceImpl(operand) { shape.readFrom(it) }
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

/**
 * The delimiters are strings or chars, a char splitting like its string.
 */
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

/**
 * Like Kotlin's ByteArray(size), filled with zeros.
 */
internal fun byteArrayOf(size: IntReference): ByteArrayReference = BuiltinType.ByteArray { block ->
    size.impl.operand.emit(block)
    block.addInstruction(CreateByteArrayInstruction)
}

internal fun ByteArrayReference.bytes(): ListReference<ByteReference> =
    leafList(BuiltinType.Byte) { block ->
        impl.operand.emit(block)
        block.addInstruction(BytesListInstruction)
    }

/**
 * A list of builtins, each the only field of its element.
 */
internal fun <P : BuiltinReference<P>> leafList(
    type: BuiltinType<*, P>,
    operand: Operand
): ListReference<P> = ListReferenceImpl(operand) { element: ElementHandle ->
    type(StreamPullOperand(element, 0))
}
