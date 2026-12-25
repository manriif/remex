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
package remex.internal.instruction

import remex.internal.bytecode.BufferReader
import remex.internal.bytecode.BufferWriter
import remex.internal.bytecode.Symbols

/**
 * The instructions of collections. A collection is a handle to its elements, each read like the
 * element of a flow, with PullStreamInstruction. A list or an array is a Kotlin list, a set a
 * Kotlin set, so a set finds an element by its hash. Size applies to every collection and map, Get
 * to lists. An element given as an operand is popped like call arguments, its first field on top.
 * An instruction that reads a list also reads a set, in its order, like Kotlin's Iterable
 * functions.
 */
public sealed class ListInstruction : Instruction()

/**
 * Pops the elements, the last one on top, each made of the fields, and pushes a list of them.
 *
 * @property size the number of elements
 * @property fields the number of fields of each element
 */
public class CreateListInstruction(
    public val size: Short,
    public val fields: Short
) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListCreate

    override fun toString(symbols: Symbols?): String =
        format("Create a list of $size elements", size, fields)

    internal companion object Codec : InstructionCodec<CreateListInstruction> {

        override fun BufferWriter.write(value: CreateListInstruction) {
            writeShort(value.size)
            writeShort(value.fields)
        }

        override fun BufferReader.read(): CreateListInstruction = CreateListInstruction(
            size = readShort(),
            fields = readShort()
        )
    }
}

/**
 * Pops a flow handle, collects it to its end and pushes a list of its elements.
 */
public data object ToListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListOfFlow

    override fun toString(symbols: Symbols?): String =
        format("Collect the flow into a list")
}

/**
 * Pops an Int index and a list, and pushes the element at it, or null out of range.
 */
public data object GetOrNullListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListGetOrNull

    override fun toString(symbols: Symbols?): String =
        format("Get the element at the index, or null")
}

/**
 * Pops a list and pushes its first element. An empty list throws NoSuchElementException.
 */
public data object FirstListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListFirst

    override fun toString(symbols: Symbols?): String = format("Get the first element")
}

/**
 * Pops a list and pushes its last element. An empty list throws NoSuchElementException.
 */
public data object LastListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListLast

    override fun toString(symbols: Symbols?): String = format("Get the last element")
}

/**
 * Pops a list and pushes its first element, or null when it is empty.
 */
public data object FirstOrNullListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListFirstOrNull

    override fun toString(symbols: Symbols?): String = format("Get the first element, or null")
}

/**
 * Pops a list and pushes its last element, or null when it is empty.
 */
public data object LastOrNullListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListLastOrNull

    override fun toString(symbols: Symbols?): String = format("Get the last element, or null")
}

/**
 * Pops an element of the fields, then a list, and pushes the index of its first occurrence,
 * or -1. Elements are equal when every field is.
 */
public class IndexOfListInstruction(public val fields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListIndexOf

    override fun toString(symbols: Symbols?): String =
        format("Find the first index of the element", fields)

    internal companion object Codec : ShortOperandCodec<IndexOfListInstruction>(
        operand = IndexOfListInstruction::fields,
        instantiate = ::IndexOfListInstruction
    )
}

/**
 * Pops an element of the fields, then a list, and pushes the index of its last occurrence,
 * or -1. Elements are equal when every field is.
 */
public class LastIndexOfListInstruction(public val fields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListLastIndexOf

    override fun toString(symbols: Symbols?): String =
        format("Find the last index of the element", fields)

    internal companion object Codec : ShortOperandCodec<LastIndexOfListInstruction>(
        operand = LastIndexOfListInstruction::fields,
        instantiate = ::LastIndexOfListInstruction
    )
}

/**
 * Pops an element of the fields, then a collection, and pushes whether it holds the element. A set
 * finds it by its hash, a list compares each element.
 */
public class ContainsListInstruction(public val fields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListContains

    override fun toString(symbols: Symbols?): String = format("Look for the element", fields)

    internal companion object Codec : ShortOperandCodec<ContainsListInstruction>(
        operand = ContainsListInstruction::fields,
        instantiate = ::ContainsListInstruction
    )
}

/**
 * Pops the end and start indices, then a list, and pushes a view of the elements between them,
 * the end excluded.
 */
public data object SubListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListSubList

    override fun toString(symbols: Symbols?): String = format("Take a part of the list")
}

/**
 * Pops a collection, then another, and pushes the elements of both, in order. A set gives a set,
 * like Kotlin's plus.
 */
public data object PlusListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListPlus

    override fun toString(symbols: Symbols?): String = format("Join two lists")
}

/**
 * Pops an element of the fields, then a collection, and pushes its elements then the element.
 * A set gives a set.
 */
public class PlusElementListInstruction(public val fields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListPlusElement

    override fun toString(symbols: Symbols?): String =
        format("Add the element to a new list", fields)

    internal companion object Codec : ShortOperandCodec<PlusElementListInstruction>(
        operand = PlusElementListInstruction::fields,
        instantiate = ::PlusElementListInstruction
    )
}

/**
 * Pops a list and pushes a list of its elements in reverse order.
 */
public data object ReversedListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListReversed

    override fun toString(symbols: Symbols?): String = format("Reverse the list")
}

/**
 * Pops a collection or a map, then another of the same kind, and pushes whether they are equal
 * like Kotlin's: lists in order, sets and maps in any order.
 */
public data object EqualsListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListEquals

    override fun toString(symbols: Symbols?): String = format("Compare two collections")
}

/**
 * Pops a collection and pushes a new set of its elements, in order of first occurrence. A mutable
 * set may change it.
 */
public data object ToSetInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListToSet

    override fun toString(symbols: Symbols?): String = format("Keep the distinct elements")
}

/**
 * Pops a collection, then another, and pushes the elements of the second not in the first.
 * A set gives a set.
 */
public data object MinusListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListMinus

    override fun toString(symbols: Symbols?): String = format("Remove the elements of a list")
}

/**
 * Pops an element of the fields, then a collection, and pushes its elements without the first
 * occurrence. A set gives a set.
 */
public class MinusElementListInstruction(public val fields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListMinusElement

    override fun toString(symbols: Symbols?): String =
        format("Remove the element from a new list", fields)

    internal companion object Codec : ShortOperandCodec<MinusElementListInstruction>(
        operand = MinusElementListInstruction::fields,
        instantiate = ::MinusElementListInstruction
    )
}

/**
 * Pops a collection or a map and pushes a list of its elements or entries, which a later change of
 * either does not reach.
 */
public data object CopyListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListCopy

    override fun toString(symbols: Symbols?): String = format("Copy the list")
}

/**
 * Pops an element of the fields, an Int index, then a mutable list, replaces the element at the
 * index and pushes the one it replaced. Out of range throws IndexOutOfBoundsException, like
 * Kotlin set.
 */
public class SetListInstruction(public val fields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListSet

    override fun toString(symbols: Symbols?): String =
        format("Replace the element at the index", fields)

    internal companion object Codec : ShortOperandCodec<SetListInstruction>(
        operand = SetListInstruction::fields,
        instantiate = ::SetListInstruction
    )
}

/**
 * Pops an element of the fields, then a mutable list, and adds the element at its end.
 */
public class AddListInstruction(public val fields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListAdd

    override fun toString(symbols: Symbols?): String =
        format("Add the element", fields)

    internal companion object Codec : ShortOperandCodec<AddListInstruction>(
        operand = AddListInstruction::fields,
        instantiate = ::AddListInstruction
    )
}

/**
 * Pops an element of the fields, then a mutable set or collection view, adds the element and
 * pushes whether it changed. A set adds it when absent, a view of a map throws
 * UnsupportedOperationException, like Kotlin.
 */
public class AddSetInstruction(public val fields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListAddSet

    override fun toString(symbols: Symbols?): String =
        format("Add the element if absent", fields)

    internal companion object Codec : ShortOperandCodec<AddSetInstruction>(
        operand = AddSetInstruction::fields,
        instantiate = ::AddSetInstruction
    )
}

/**
 * Pops an element of the fields, an Int index, then a mutable list, and inserts the element at
 * the index. Out of range throws IndexOutOfBoundsException, like Kotlin add.
 */
public class InsertListInstruction(public val fields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListInsert

    override fun toString(symbols: Symbols?): String =
        format("Insert the element at the index", fields)

    internal companion object Codec : ShortOperandCodec<InsertListInstruction>(
        operand = InsertListInstruction::fields,
        instantiate = ::InsertListInstruction
    )
}

/**
 * Pops an element of the fields, then a mutable collection, removes its first occurrence and
 * pushes whether it did.
 */
public class RemoveListInstruction(public val fields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListRemove

    override fun toString(symbols: Symbols?): String =
        format("Remove the element", fields)

    internal companion object Codec : ShortOperandCodec<RemoveListInstruction>(
        operand = RemoveListInstruction::fields,
        instantiate = ::RemoveListInstruction
    )
}

/**
 * Pops an Int index, then a mutable list, removes the element at the index and pushes it.
 */
public data object RemoveAtListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListRemoveAt

    override fun toString(symbols: Symbols?): String = format("Remove the element at the index")
}

/**
 * Pops a collection, then a mutable collection, adds the elements of the first and pushes
 * whether it changed. A set adds those it lacks.
 */
public data object AddAllListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListAddAll

    override fun toString(symbols: Symbols?): String = format("Add the elements")
}

/**
 * Pops a collection, then a mutable collection, removes every element of the first and pushes
 * whether it changed.
 */
public data object RemoveAllListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListRemoveAll

    override fun toString(symbols: Symbols?): String = format("Remove the elements")
}

/**
 * Pops a collection, then a mutable collection, keeps only the elements of the first and pushes
 * whether it changed.
 */
public data object RetainAllListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListRetainAll

    override fun toString(symbols: Symbols?): String = format("Keep only the elements")
}

/**
 * Pops a mutable collection or map and removes all its elements or entries.
 */
public data object ClearListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListClear

    override fun toString(symbols: Symbols?): String = format("Remove all the elements")
}

/**
 * Pops an element of the fields, then a mutable list, and replaces every element with it, like
 * Kotlin's fill.
 */
public class FillListInstruction(public val fields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListFill

    override fun toString(symbols: Symbols?): String = format("Fill with the element", fields)

    internal companion object Codec : ShortOperandCodec<FillListInstruction>(
        operand = FillListInstruction::fields,
        instantiate = ::FillListInstruction
    )
}

/**
 * Pops a collection, then a mutable list of the same size, and replaces the elements of the list
 * with those of the collection, in order. An in-place sort or reverse writes back its result so.
 */
public data object ReplaceAllListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListReplaceAll

    override fun toString(symbols: Symbols?): String = format("Replace the elements in order")
}

/**
 * Pops a list of keys, then a collection, and pushes a new list of the elements of the second, in
 * the ascending order of the first field of their keys, at the same index. The sort is stable.
 */
public data object SortByListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListSortBy

    override fun toString(symbols: Symbols?): String = format("Sort by the keys")
}

/**
 * Like SortByListInstruction, in descending order.
 */
public data object SortByDescendingListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListSortByDescending

    override fun toString(symbols: Symbols?): String = format("Sort by the keys, descending")
}

/**
 * Pops a list of values that the server orders, composites or models, and pushes the list of
 * their ranks at the same index: the order of each among them as an Int, equal ones sharing one,
 * so the ranks sort like the values. An optional value has its presence first, and a null one
 * gets a null rank. The key is the one their service declared the composite or the model under.
 *
 * @property key the key that their service declared the composite or the model under
 * @property optional whether the values are nullable, each behind its presence
 */
public class RankOrderedListInstruction(
    public val key: Long,
    public val optional: Boolean
) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListRankOrdered

    override fun toString(symbols: Symbols?): String =
        format("Rank by the order $key", key, "optional=$optional")

    internal companion object Codec : InstructionCodec<RankOrderedListInstruction> {

        override fun BufferWriter.write(value: RankOrderedListInstruction) {
            writeLong(value.key)
            writeByte(if (value.optional) 1 else 0)
        }

        override fun BufferReader.read(): RankOrderedListInstruction =
            RankOrderedListInstruction(key = readLong(), optional = readByte() != 0.toByte())
    }
}

///////////////////////////////////////////////////////////////////////////
// Functions
///////////////////////////////////////////////////////////////////////////

// What Kotlin's collection functions do in one step, on any collection. A new collection is a
// list unless told otherwise.

/**
 * Pops a String message, then a value, and pushes the value back. A null one throws
 * NoSuchElementException with the message, like Kotlin's first { } with no match.
 */
public data object RequireElementListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListRequireElement

    override fun toString(symbols: Symbols?): String = format("Require an element")
}

/**
 * Pops a list of keys and pushes the index of the first greatest one, by its first field, or -1
 * when it is empty.
 */
public data object MaxIndexListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListMaxIndex

    override fun toString(symbols: Symbols?): String = format("Find the greatest key")
}

/**
 * Like MaxIndexListInstruction, for the first least key.
 */
public data object MinIndexListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListMinIndex

    override fun toString(symbols: Symbols?): String = format("Find the least key")
}

/**
 * Pops a collection, then another, and pushes whether the second holds every element of the
 * first.
 */
public data object ContainsAllListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListContainsAll

    override fun toString(symbols: Symbols?): String = format("Look for every element")
}

/**
 * Pops a list of keys, then a collection, and pushes a new list of the elements whose key, at the
 * same index, is seen first, like Kotlin's distinctBy.
 */
public data object DistinctByListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListDistinctBy

    override fun toString(symbols: Symbols?): String = format("Keep the distinct keys")
}

/**
 * Pops a collection, then another, and pushes a new set of the elements of the second also in
 * the first, like Kotlin's intersect.
 */
public data object IntersectListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListIntersect

    override fun toString(symbols: Symbols?): String = format("Keep the common elements")
}

/**
 * Pops a collection, then another, and pushes a new list of pairs, the fields of an element of
 * the second then those of the first at the same index, as long as the shorter one.
 */
public data object ZipListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListZip

    override fun toString(symbols: Symbols?): String = format("Pair the elements")
}

/**
 * Pops an Int size, then a collection, and pushes a new list of lists of that size, the last one
 * maybe shorter, each a field of its element.
 */
public data object ChunkedListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListChunked

    override fun toString(symbols: Symbols?): String = format("Split into chunks")
}

/**
 * Pops a Boolean for partial windows, an Int step, an Int size, then a collection, and pushes a
 * new list of windows, each a list held by a field of its element, like Kotlin's windowed.
 */
public data object WindowedListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListWindowed

    override fun toString(symbols: Symbols?): String = format("Slide a window")
}

/**
 * Pops an Int count, then a collection, and pushes a new list of its first elements.
 */
public data object TakeListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListTake

    override fun toString(symbols: Symbols?): String = format("Take the first elements")
}

/**
 * Pops an Int count, then a collection, and pushes a new list of its last elements.
 */
public data object TakeLastListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListTakeLast

    override fun toString(symbols: Symbols?): String = format("Take the last elements")
}

/**
 * Pops an Int count, then a collection, and pushes a new list without its first elements.
 */
public data object DropListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListDrop

    override fun toString(symbols: Symbols?): String = format("Drop the first elements")
}

/**
 * Pops an Int count, then a collection, and pushes a new list without its last elements.
 */
public data object DropLastListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListDropLast

    override fun toString(symbols: Symbols?): String = format("Drop the last elements")
}

/**
 * Pops a collection and pushes a new list of its elements in a random order.
 */
public data object ShuffledListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListShuffled

    override fun toString(symbols: Symbols?): String = format("Shuffle into a new list")
}

/**
 * Pops a collection and pushes the handle of a random element. An empty one throws
 * NoSuchElementException, like Kotlin.
 */
public data object RandomListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListRandom

    override fun toString(symbols: Symbols?): String = format("Pick a random element")
}

/**
 * Pops a mutable list and shuffles its elements in place.
 */
public data object ShuffleListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListShuffle

    override fun toString(symbols: Symbols?): String = format("Shuffle in place")
}

/**
 * Pops a collection, an Int index, then a mutable list, inserts the elements at the index and
 * pushes whether it changed.
 */
public data object InsertAllListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListInsertAll

    override fun toString(symbols: Symbols?): String = format("Insert the elements at the index")
}

/**
 * Pops a start value, then a collection of numbers, and pushes the start value plus every number,
 * like Kotlin's sum. The start value gives the type of the sum, as an Int does for bytes.
 */
public data object SumListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListSum

    override fun toString(symbols: Symbols?): String = format("Sum the elements")
}

/**
 * Pops a String truncated, an Int limit, a String postfix, a String prefix, a String separator,
 * then a collection, and pushes its text like Kotlin's joinToString. Each element is a builtin,
 * written like StringConversionInstruction. A map gives each entry as its key, "=", then its
 * value.
 */
public data object JoinToStringListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListJoinToString

    override fun toString(symbols: Symbols?): String = format("Join the elements")
}

///////////////////////////////////////////////////////////////////////////
// Strings and byte arrays
///////////////////////////////////////////////////////////////////////////

// Each element of the new list is a single leaf.

/**
 * Pops an Int limit, a Boolean ignoring case, an array of delimiters, Strings or Chars, then a
 * String, and pushes a new list of its parts, like Kotlin's split. At each position, the first
 * delimiter that matches splits it.
 */
public data object SplitStringListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = StringSplit

    override fun toString(symbols: Symbols?): String = format("Split the string")
}

/**
 * Pops a String and pushes a new list of its lines, like Kotlin's lines.
 */
public data object LinesStringListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = StringLines

    override fun toString(symbols: Symbols?): String = format("Split into lines")
}

/**
 * Pops a String and pushes a new list of its characters.
 */
public data object CharsStringListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = StringChars

    override fun toString(symbols: Symbols?): String = format("List the characters")
}

/**
 * Pops a ByteArray and pushes a new list of its bytes.
 */
public data object BytesListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ByteArrayBytes

    override fun toString(symbols: Symbols?): String = format("List the bytes")
}

/**
 * Pops an Int size and pushes a ByteArray of that size, filled with zeros, like Kotlin's
 * ByteArray(size).
 */
public data object CreateByteArrayInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ByteArrayCreate

    override fun toString(symbols: Symbols?): String = format("Create a byte array of the size")
}

/**
 * Pops a Byte value, an Int index and a ByteArray, and writes the value at the index, like
 * Kotlin's `array[index] = value`.
 */
public data object SetByteArrayInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ByteArraySet

    override fun toString(symbols: Symbols?): String = format("Write the byte at the index")
}
