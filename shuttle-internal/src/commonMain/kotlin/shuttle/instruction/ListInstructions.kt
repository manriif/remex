package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter
import shuttle.bytecode.Symbols

// A list is a handle to its elements, each read like the element of a flow, with
// PullStreamInstruction. Size and Get also apply to lists. An element given as an operand is
// popped like call arguments, its first field on top.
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
 * Pops the end and start indices, then a list, and pushes a view of the elements between them,
 * the end excluded.
 */
public data object SubListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListSubList

    override fun toString(symbols: Symbols?): String = format("Take a part of the list")
}

/**
 * Pops a list, then another, and pushes a list of the elements of both, in order.
 */
public data object PlusListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListPlus

    override fun toString(symbols: Symbols?): String = format("Join two lists")
}

/**
 * Pops an element of the fields, then a list, and pushes a list ending with the element.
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
 * Pops a list, then another, and pushes whether they have equal elements in the same order.
 */
public data object EqualsListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListEquals

    override fun toString(symbols: Symbols?): String = format("Compare two lists")
}

/**
 * Pops a list and pushes a new list of its distinct elements, in order of first occurrence,
 * which a set holds. A mutable set may change it.
 */
public data object ToSetInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListToSet

    override fun toString(symbols: Symbols?): String = format("Keep the distinct elements")
}

/**
 * Pops a list, then another, and pushes whether they hold equal elements, in any order, like
 * two sets.
 */
public data object EqualsSetInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListEqualsSet

    override fun toString(symbols: Symbols?): String = format("Compare two sets")
}

/**
 * Pops a list, then another, and pushes the elements of the second not in the first.
 */
public data object MinusListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListMinus

    override fun toString(symbols: Symbols?): String = format("Remove the elements of a list")
}

/**
 * Pops an element of the fields, then a list, and pushes a list without its first occurrence.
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
 * Pops a list and pushes a copy of it, which a later change of either does not reach.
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
 * Pops an element of the fields, then a mutable list, adds the element at its end when absent,
 * like a set, and pushes whether it did.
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
 * Pops an element of the fields, then a mutable list, removes its first occurrence and pushes
 * whether it did.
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
 * Pops a list, then a mutable list, adds the elements of the first at its end and pushes
 * whether it changed.
 */
public data object AddAllListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListAddAll

    override fun toString(symbols: Symbols?): String = format("Add the elements")
}

/**
 * Pops a list, then a mutable list, adds the elements of the first it lacks at its end, like a
 * set, and pushes whether it changed.
 */
public data object AddAllSetInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListAddAllSet

    override fun toString(symbols: Symbols?): String = format("Add the absent elements")
}

/**
 * Pops a list, then a mutable list, removes every element of the first and pushes whether it
 * changed.
 */
public data object RemoveAllListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListRemoveAll

    override fun toString(symbols: Symbols?): String = format("Remove the elements")
}

/**
 * Pops a list, then a mutable list, keeps only the elements of the first and pushes whether it
 * changed.
 */
public data object RetainAllListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListRetainAll

    override fun toString(symbols: Symbols?): String = format("Keep only the elements")
}

/**
 * Pops a mutable list and removes all its elements.
 */
public data object ClearListInstruction : ListInstruction() {

    override val instructionId: InstructionId
        get() = ListClear

    override fun toString(symbols: Symbols?): String = format("Remove all the elements")
}

/**
 * Pops a list of keys, then a list, and pushes a new list of the elements of the second, in the
 * ascending order of the first field of their keys, at the same index. The sort is stable.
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

///////////////////////////////////////////////////////////////////////////
// Maps
///////////////////////////////////////////////////////////////////////////

// A map is a list of entries, each the fields of its key, then those of its value. Keys are
// distinct, compared field by field.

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
 * Pops a key of the key fields, then a map, and pushes the handle of its entry, or null.
 */
public class GetMapInstruction(public val keyFields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapGet

    override fun toString(symbols: Symbols?): String = format("Get the entry of the key", keyFields)

    internal companion object Codec : InstructionCodec<GetMapInstruction> {

        override fun BufferWriter.write(value: GetMapInstruction) {
            writeShort(value.keyFields)
        }

        override fun BufferReader.read(): GetMapInstruction =
            GetMapInstruction(keyFields = readShort())
    }
}

/**
 * Pops a map and pushes a new list of its keys, in order.
 */
public class KeysMapInstruction(public val keyFields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapKeys

    override fun toString(symbols: Symbols?): String = format("Take the keys", keyFields)

    internal companion object Codec : InstructionCodec<KeysMapInstruction> {

        override fun BufferWriter.write(value: KeysMapInstruction) {
            writeShort(value.keyFields)
        }

        override fun BufferReader.read(): KeysMapInstruction =
            KeysMapInstruction(keyFields = readShort())
    }
}

/**
 * Pops a map and pushes a new list of its values, in order.
 */
public class ValuesMapInstruction(public val keyFields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapValues

    override fun toString(symbols: Symbols?): String = format("Take the values", keyFields)

    internal companion object Codec : InstructionCodec<ValuesMapInstruction> {

        override fun BufferWriter.write(value: ValuesMapInstruction) {
            writeShort(value.keyFields)
        }

        override fun BufferReader.read(): ValuesMapInstruction =
            ValuesMapInstruction(keyFields = readShort())
    }
}

/**
 * Pops an entry of the key fields and the value fields, then a mutable map, and puts the entry.
 * A present key keeps its place. Pushes the handle of the entry it replaced, or null.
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
 * Pops a key of the key fields, then a mutable map, removes its entry and pushes its handle, or
 * null.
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
public class PutAllMapInstruction(public val keyFields: Short) : ListInstruction() {

    override val instructionId: InstructionId
        get() = MapPutAll

    override fun toString(symbols: Symbols?): String = format("Put the entries", keyFields)

    internal companion object Codec : InstructionCodec<PutAllMapInstruction> {

        override fun BufferWriter.write(value: PutAllMapInstruction) {
            writeShort(value.keyFields)
        }

        override fun BufferReader.read(): PutAllMapInstruction =
            PutAllMapInstruction(keyFields = readShort())
    }
}
