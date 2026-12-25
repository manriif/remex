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
 * The instructions of maps. A map is a Kotlin map of keys to values, each an element, found by the
 * hash of its key. It keeps the order its keys were first put in. Read as a collection, its
 * elements are its entries, each the fields of its key, then those of its value.
 */
public sealed class MapInstruction : Instruction()

/**
 * Pops the entries, the last one on top, each a key then a value, and pushes a map of them.
 * A repeated key keeps its first place and its last value, like Kotlin's mapOf.
 *
 * @property size the number of entries
 * @property keyFields the number of fields of each key
 * @property valueFields the number of fields of each value
 */
public class CreateMapInstruction(
    public val size: Short,
    public val keyFields: Short,
    public val valueFields: Short
) : MapInstruction() {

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
public class ToMapInstruction(public val keyFields: Short) : MapInstruction() {

    override val instructionId: InstructionId
        get() = MapOfCollection

    override fun toString(symbols: Symbols?): String = format("Associate the pairs", keyFields)

    internal companion object Codec : ShortOperandCodec<ToMapInstruction>(
        operand = ToMapInstruction::keyFields,
        instantiate = ::ToMapInstruction
    )
}

/**
 * Pops a key of the key fields, then a map, and pushes the handle of its value, or null.
 */
public class GetMapInstruction(public val keyFields: Short) : MapInstruction() {

    override val instructionId: InstructionId
        get() = MapGet

    override fun toString(symbols: Symbols?): String = format("Get the value of the key", keyFields)

    internal companion object Codec : ShortOperandCodec<GetMapInstruction>(
        operand = GetMapInstruction::keyFields,
        instantiate = ::GetMapInstruction
    )
}

/**
 * Pops a key of the key fields, then a map, and pushes whether the map has the key.
 */
public class ContainsKeyMapInstruction(public val keyFields: Short) : MapInstruction() {

    override val instructionId: InstructionId
        get() = MapContainsKey

    override fun toString(symbols: Symbols?): String = format("Look for the key", keyFields)

    internal companion object Codec : ShortOperandCodec<ContainsKeyMapInstruction>(
        operand = ContainsKeyMapInstruction::keyFields,
        instantiate = ::ContainsKeyMapInstruction
    )
}

/**
 * Pops a value of the value fields, then a map, and pushes whether a key maps to it.
 */
public class ContainsValueMapInstruction(public val valueFields: Short) : MapInstruction() {

    override val instructionId: InstructionId
        get() = MapContainsValue

    override fun toString(symbols: Symbols?): String = format("Look for the value", valueFields)

    internal companion object Codec : ShortOperandCodec<ContainsValueMapInstruction>(
        operand = ContainsValueMapInstruction::valueFields,
        instantiate = ::ContainsValueMapInstruction
    )
}

/**
 * Pops a map and pushes a view of its keys, a set which later changes of the map reach. Removing
 * a key from a mutable one removes its entry.
 */
public data object KeysMapInstruction : MapInstruction() {

    override val instructionId: InstructionId
        get() = MapKeys

    override fun toString(symbols: Symbols?): String = format("View the keys")
}

/**
 * Pops a map and pushes a view of its values, a collection which later changes of the map reach.
 */
public data object ValuesMapInstruction : MapInstruction() {

    override val instructionId: InstructionId
        get() = MapValues

    override fun toString(symbols: Symbols?): String = format("View the values")
}

/**
 * Pops a map and pushes a view of its entries, a set of the key fields then the value fields of
 * each, which later changes of the map reach.
 */
public class EntriesMapInstruction(public val keyFields: Short) : MapInstruction() {

    override val instructionId: InstructionId
        get() = MapEntries

    override fun toString(symbols: Symbols?): String = format("View the entries", keyFields)

    internal companion object Codec : ShortOperandCodec<EntriesMapInstruction>(
        operand = EntriesMapInstruction::keyFields,
        instantiate = ::EntriesMapInstruction
    )
}

/**
 * Pops a map and pushes a copy of it, which a later change of either does not reach.
 */
public data object CopyMapInstruction : MapInstruction() {

    override val instructionId: InstructionId
        get() = MapCopy

    override fun toString(symbols: Symbols?): String = format("Copy the map")
}

/**
 * Pops a map, then another, and pushes a new map of the entries of both. The first one popped
 * gives the value of a key both have, like Kotlin's plus.
 */
public data object PlusMapInstruction : MapInstruction() {

    override val instructionId: InstructionId
        get() = MapPlus

    override fun toString(symbols: Symbols?): String = format("Join two maps")
}

/**
 * Pops an entry of the key fields and the value fields, then a map, and pushes a new map with the
 * entry put.
 *
 * @property keyFields the number of fields of each key
 * @property valueFields the number of fields of each value
 */
public class PlusEntryMapInstruction(
    public val keyFields: Short,
    public val valueFields: Short
) : MapInstruction() {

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
public class MinusKeyMapInstruction(public val keyFields: Short) : MapInstruction() {

    override val instructionId: InstructionId
        get() = MapMinusKey

    override fun toString(symbols: Symbols?): String =
        format("Remove the key from a new map", keyFields)

    internal companion object Codec : ShortOperandCodec<MinusKeyMapInstruction>(
        operand = MinusKeyMapInstruction::keyFields,
        instantiate = ::MinusKeyMapInstruction
    )
}

/**
 * Pops a collection of keys, then a map, and pushes a new map without them.
 */
public data object MinusKeysMapInstruction : MapInstruction() {

    override val instructionId: InstructionId
        get() = MapMinusKeys

    override fun toString(symbols: Symbols?): String = format("Remove the keys from a new map")
}

/**
 * Pops an entry of the key fields and the value fields, then a mutable map, and puts the entry.
 * A present key keeps its place. Pushes the handle of the value it replaced, or null.
 *
 * @property keyFields the number of fields of each key
 * @property valueFields the number of fields of each value
 */
public class PutMapInstruction(
    public val keyFields: Short,
    public val valueFields: Short
) : MapInstruction() {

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
public class RemoveMapInstruction(public val keyFields: Short) : MapInstruction() {

    override val instructionId: InstructionId
        get() = MapRemove

    override fun toString(symbols: Symbols?): String = format("Remove the key", keyFields)

    internal companion object Codec : ShortOperandCodec<RemoveMapInstruction>(
        operand = RemoveMapInstruction::keyFields,
        instantiate = ::RemoveMapInstruction
    )
}

/**
 * Pops a map, then a mutable map, and puts every entry of the first, in order.
 */
public data object PutAllMapInstruction : MapInstruction() {

    override val instructionId: InstructionId
        get() = MapPutAll

    override fun toString(symbols: Symbols?): String = format("Put the entries")
}
