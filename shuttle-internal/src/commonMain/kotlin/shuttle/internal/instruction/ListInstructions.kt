package shuttle.internal.instruction

import shuttle.internal.bytecode.BufferReader
import shuttle.internal.bytecode.BufferWriter
import shuttle.internal.bytecode.Symbols

// A collection is a handle to its elements, each read like the element of a flow, with
// PullStreamInstruction. A list or an array is a Kotlin list, a set a Kotlin set, so a set finds
// an element by its hash. Size applies to every collection and map, Get to lists. An element given
// as an operand is popped like call arguments, its first field on top. An instruction that reads
// a list also reads a set, in its order, like Kotlin's Iterable functions.
public sealed class ListInstruction : Instruction()

/**
 * Pops the elements, the last one on top, each made of the fields, and pushes a list of them.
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

    internal companion object Codec : InstructionCodec<IndexOfListInstruction> {

        override fun BufferWriter.write(value: IndexOfListInstruction) {
            writeShort(value.fields)
        }

        override fun BufferReader.read(): IndexOfListInstruction =
            IndexOfListInstruction(fields = readShort())
    }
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

    internal companion object Codec : InstructionCodec<LastIndexOfListInstruction> {

        override fun BufferWriter.write(value: LastIndexOfListInstruction) {
            writeShort(value.fields)
        }

        override fun BufferReader.read(): LastIndexOfListInstruction =
            LastIndexOfListInstruction(fields = readShort())
    }
}

/**
 * Pops an element of the fields, then a collection, and pushes whether it holds the element. A set
 * finds it by its hash, a list compares each element.
 */
public class ContainsListInstruction(public val fields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListContains

    override fun toString(symbols: Symbols?): String = format("Look for the element", fields)

    internal companion object Codec : InstructionCodec<ContainsListInstruction> {

        override fun BufferWriter.write(value: ContainsListInstruction) {
            writeShort(value.fields)
        }

        override fun BufferReader.read(): ContainsListInstruction =
            ContainsListInstruction(fields = readShort())
    }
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

    internal companion object Codec : InstructionCodec<PlusElementListInstruction> {

        override fun BufferWriter.write(value: PlusElementListInstruction) {
            writeShort(value.fields)
        }

        override fun BufferReader.read(): PlusElementListInstruction =
            PlusElementListInstruction(fields = readShort())
    }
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

    internal companion object Codec : InstructionCodec<MinusElementListInstruction> {

        override fun BufferWriter.write(value: MinusElementListInstruction) {
            writeShort(value.fields)
        }

        override fun BufferReader.read(): MinusElementListInstruction =
            MinusElementListInstruction(fields = readShort())
    }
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

    internal companion object Codec : InstructionCodec<SetListInstruction> {

        override fun BufferWriter.write(value: SetListInstruction) {
            writeShort(value.fields)
        }

        override fun BufferReader.read(): SetListInstruction =
            SetListInstruction(fields = readShort())
    }
}

/**
 * Pops an element of the fields, then a mutable list, and adds the element at its end.
 */
public class AddListInstruction(public val fields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListAdd

    override fun toString(symbols: Symbols?): String =
        format("Add the element", fields)

    internal companion object Codec : InstructionCodec<AddListInstruction> {

        override fun BufferWriter.write(value: AddListInstruction) {
            writeShort(value.fields)
        }

        override fun BufferReader.read(): AddListInstruction =
            AddListInstruction(fields = readShort())
    }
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

    internal companion object Codec : InstructionCodec<AddSetInstruction> {

        override fun BufferWriter.write(value: AddSetInstruction) {
            writeShort(value.fields)
        }

        override fun BufferReader.read(): AddSetInstruction =
            AddSetInstruction(fields = readShort())
    }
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

    internal companion object Codec : InstructionCodec<InsertListInstruction> {

        override fun BufferWriter.write(value: InsertListInstruction) {
            writeShort(value.fields)
        }

        override fun BufferReader.read(): InsertListInstruction =
            InsertListInstruction(fields = readShort())
    }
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

    internal companion object Codec : InstructionCodec<RemoveListInstruction> {

        override fun BufferWriter.write(value: RemoveListInstruction) {
            writeShort(value.fields)
        }

        override fun BufferReader.read(): RemoveListInstruction =
            RemoveListInstruction(fields = readShort())
    }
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

    internal companion object Codec : InstructionCodec<FillListInstruction> {

        override fun BufferWriter.write(value: FillListInstruction) {
            writeShort(value.fields)
        }

        override fun BufferReader.read(): FillListInstruction =
            FillListInstruction(fields = readShort())
    }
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
 * Pops a list of composites and pushes the list of their ranks at the same index: the order of
 * each among them as an Int, equal ones sharing one, so the ranks sort like the composites. An
 * optional composite has its presence first, and a null one gets a null rank. The key is the one
 * their service declared the composite under.
 */
public class RankCompositeListInstruction(
    public val key: Long,
    public val optional: Boolean
) : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListRankComposite

    override fun toString(symbols: Symbols?): String =
        format("Rank the composites $key", key, "optional=$optional")

    internal companion object Codec : InstructionCodec<RankCompositeListInstruction> {

        override fun BufferWriter.write(value: RankCompositeListInstruction) {
            writeLong(value.key)
            writeByte(if (value.optional) 1 else 0)
        }

        override fun BufferReader.read(): RankCompositeListInstruction =
            RankCompositeListInstruction(key = readLong(), optional = readByte() != 0.toByte())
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

///////////////////////////////////////////////////////////////////////////
// Maps
///////////////////////////////////////////////////////////////////////////

// A map is a Kotlin map of keys to values, each an element, found by the hash of its key. It
// keeps the order its keys were first put in. Read as a collection, its elements are its
// entries, each the fields of its key, then those of its value.

/**
 * Pops the entries, the last one on top, each a key then a value, and pushes a map of them.
 * A repeated key keeps its first place and its last value, like Kotlin's mapOf.
 */
public class CreateMapInstruction(
    public val size: Short,
    public val keyFields: Short,
    public val valueFields: Short
) : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapCreate

    override fun toString(symbols: Symbols?): String =
        format("Create a map of $size entries", size, keyFields, valueFields)

    internal companion object Codec : InstructionCodec<CreateMapInstruction> {

        override fun BufferWriter.write(value: CreateMapInstruction) {
            writeShort(value.size)
            writeShort(value.keyFields)
            writeShort(value.valueFields)
        }

        override fun BufferReader.read(): CreateMapInstruction = CreateMapInstruction(
            size = readShort(),
            keyFields = readShort(),
            valueFields = readShort()
        )
    }
}

/**
 * Pops a collection whose elements are each a key of the key fields then a value, like pairs or
 * entries, and pushes a map of them. A repeated key keeps its first place and its last value.
 */
public class ToMapInstruction(public val keyFields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapOfCollection

    override fun toString(symbols: Symbols?): String = format("Associate the pairs", keyFields)

    internal companion object Codec : InstructionCodec<ToMapInstruction> {

        override fun BufferWriter.write(value: ToMapInstruction) {
            writeShort(value.keyFields)
        }

        override fun BufferReader.read(): ToMapInstruction =
            ToMapInstruction(keyFields = readShort())
    }
}

/**
 * Pops a key of the key fields, then a map, and pushes the handle of its value, or null.
 */
public class GetMapInstruction(public val keyFields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapGet

    override fun toString(symbols: Symbols?): String = format("Get the value of the key", keyFields)

    internal companion object Codec : InstructionCodec<GetMapInstruction> {

        override fun BufferWriter.write(value: GetMapInstruction) {
            writeShort(value.keyFields)
        }

        override fun BufferReader.read(): GetMapInstruction =
            GetMapInstruction(keyFields = readShort())
    }
}

/**
 * Pops a key of the key fields, then a map, and pushes whether the map has the key.
 */
public class ContainsKeyMapInstruction(public val keyFields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapContainsKey

    override fun toString(symbols: Symbols?): String = format("Look for the key", keyFields)

    internal companion object Codec : InstructionCodec<ContainsKeyMapInstruction> {

        override fun BufferWriter.write(value: ContainsKeyMapInstruction) {
            writeShort(value.keyFields)
        }

        override fun BufferReader.read(): ContainsKeyMapInstruction =
            ContainsKeyMapInstruction(keyFields = readShort())
    }
}

/**
 * Pops a value of the value fields, then a map, and pushes whether a key maps to it.
 */
public class ContainsValueMapInstruction(public val valueFields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapContainsValue

    override fun toString(symbols: Symbols?): String = format("Look for the value", valueFields)

    internal companion object Codec : InstructionCodec<ContainsValueMapInstruction> {

        override fun BufferWriter.write(value: ContainsValueMapInstruction) {
            writeShort(value.valueFields)
        }

        override fun BufferReader.read(): ContainsValueMapInstruction =
            ContainsValueMapInstruction(valueFields = readShort())
    }
}

/**
 * Pops a map and pushes a view of its keys, a set which later changes of the map reach. Removing
 * a key from a mutable one removes its entry.
 */
public data object KeysMapInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapKeys

    override fun toString(symbols: Symbols?): String = format("View the keys")
}

/**
 * Pops a map and pushes a view of its values, a collection which later changes of the map reach.
 */
public data object ValuesMapInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapValues

    override fun toString(symbols: Symbols?): String = format("View the values")
}

/**
 * Pops a map and pushes a view of its entries, a set of the key fields then the value fields of
 * each, which later changes of the map reach.
 */
public class EntriesMapInstruction(public val keyFields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapEntries

    override fun toString(symbols: Symbols?): String = format("View the entries", keyFields)

    internal companion object Codec : InstructionCodec<EntriesMapInstruction> {

        override fun BufferWriter.write(value: EntriesMapInstruction) {
            writeShort(value.keyFields)
        }

        override fun BufferReader.read(): EntriesMapInstruction =
            EntriesMapInstruction(keyFields = readShort())
    }
}

/**
 * Pops a map and pushes a copy of it, which a later change of either does not reach.
 */
public data object CopyMapInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapCopy

    override fun toString(symbols: Symbols?): String = format("Copy the map")
}

/**
 * Pops a map, then another, and pushes a new map of the entries of both. The first one popped
 * gives the value of a key both have, like Kotlin's plus.
 */
public data object PlusMapInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapPlus

    override fun toString(symbols: Symbols?): String = format("Join two maps")
}

/**
 * Pops an entry of the key fields and the value fields, then a map, and pushes a new map with the
 * entry put.
 */
public class PlusEntryMapInstruction(
    public val keyFields: Short,
    public val valueFields: Short
) : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapPlusEntry

    override fun toString(symbols: Symbols?): String =
        format("Put the entry in a new map", keyFields, valueFields)

    internal companion object Codec : InstructionCodec<PlusEntryMapInstruction> {

        override fun BufferWriter.write(value: PlusEntryMapInstruction) {
            writeShort(value.keyFields)
            writeShort(value.valueFields)
        }

        override fun BufferReader.read(): PlusEntryMapInstruction = PlusEntryMapInstruction(
            keyFields = readShort(),
            valueFields = readShort()
        )
    }
}

/**
 * Pops a key of the key fields, then a map, and pushes a new map without the key.
 */
public class MinusKeyMapInstruction(public val keyFields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapMinusKey

    override fun toString(symbols: Symbols?): String =
        format("Remove the key from a new map", keyFields)

    internal companion object Codec : InstructionCodec<MinusKeyMapInstruction> {

        override fun BufferWriter.write(value: MinusKeyMapInstruction) {
            writeShort(value.keyFields)
        }

        override fun BufferReader.read(): MinusKeyMapInstruction =
            MinusKeyMapInstruction(keyFields = readShort())
    }
}

/**
 * Pops a collection of keys, then a map, and pushes a new map without them.
 */
public data object MinusKeysMapInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapMinusKeys

    override fun toString(symbols: Symbols?): String = format("Remove the keys from a new map")
}

/**
 * Pops an entry of the key fields and the value fields, then a mutable map, and puts the entry.
 * A present key keeps its place. Pushes the handle of the value it replaced, or null.
 */
public class PutMapInstruction(
    public val keyFields: Short,
    public val valueFields: Short
) : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapPut

    override fun toString(symbols: Symbols?): String =
        format("Put the entry", keyFields, valueFields)

    internal companion object Codec : InstructionCodec<PutMapInstruction> {

        override fun BufferWriter.write(value: PutMapInstruction) {
            writeShort(value.keyFields)
            writeShort(value.valueFields)
        }

        override fun BufferReader.read(): PutMapInstruction = PutMapInstruction(
            keyFields = readShort(),
            valueFields = readShort()
        )
    }
}

/**
 * Pops a key of the key fields, then a mutable map, removes its entry and pushes the handle of its
 * value, or null.
 */
public class RemoveMapInstruction(public val keyFields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapRemove

    override fun toString(symbols: Symbols?): String = format("Remove the key", keyFields)

    internal companion object Codec : InstructionCodec<RemoveMapInstruction> {

        override fun BufferWriter.write(value: RemoveMapInstruction) {
            writeShort(value.keyFields)
        }

        override fun BufferReader.read(): RemoveMapInstruction =
            RemoveMapInstruction(keyFields = readShort())
    }
}

/**
 * Pops a map, then a mutable map, and puts every entry of the first, in order.
 */
public data object PutAllMapInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapPutAll

    override fun toString(symbols: Symbols?): String = format("Put the entries")
}
