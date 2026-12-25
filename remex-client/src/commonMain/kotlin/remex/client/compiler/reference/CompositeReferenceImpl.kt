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
@file:Suppress("FunctionName")

package remex.client.compiler.reference

import remex.adapter.EnumMapper
import remex.adapter.Mapper
import remex.adapter.SealedObjectMapper
import remex.adapter.SubtypeMapper
import remex.client.compiler.block.Block
import remex.client.compiler.literal.Literals
import remex.internal.instruction.CompositeStringConversionInstruction
import remex.internal.instruction.OrderedComparisonOperationInstruction
import remex.internal.instruction.RankOrderedListInstruction
import remex.internal.instruction.SubArithmeticOperationInstruction
import remex.reference.BooleanReference
import remex.reference.CompositeReference
import remex.reference.IntReference
import remex.reference.StringReference

/**
 * The transfer in its program form: a builtin reference or the twin of a model. An enum
 * knows the names of its entries, so its text is the name of its entry, like Kotlin's toString. So
 * does a sealed hierarchy of objects. Any other composite gets the toString of its value from the
 * server, which reads it back from the transfer through the mapper its service declared.
 */
internal class CompositeReferenceImpl<T, M : Mapper<*, *>>(
    val transfer: Any?,
    private val mapper: Mapper<*, *>?,
    private val names: List<String>? = mapper?.let(::namesOf)
) : CompositeReference<T, M> {

    fun Equals(other: CompositeReference<T, M>): BooleanReference =
        equalsOf(transfer, other.impl.transfer)

    fun NotEquals(other: CompositeReference<T, M>): BooleanReference = Equals(other).impl.Not()

    fun ToString(): StringReference {
        val ordinal = transfer as? IntReference

        if (names != null && ordinal != null) {
            val literals = names.map(Literals::Literal)
            return listOfElements(literals.first(), literals.drop(1)).impl.elementAt(ordinal)
        }

        val declared = mapper?.declared() ?: return textOf(transfer)
        val leaves = leavesOf(transfer)

        return BuiltinType.String { block ->
            leaves.asReversed().forEach { it.operand.emit(block) }
            block.addInstruction { CompositeStringConversionInstruction(declared.compositeKey) }
        }
    }

    fun CompareTo(other: CompositeReference<T, M>): IntReference = compareTo(other.impl)

    /**
     * The order of two composites, like Kotlin's compareTo. An enum compares the positions of its
     * entries. Any other composite compares its values, which the server reads back from the
     * transfers through the mapper its service declared.
     */
    fun compareTo(other: CompositeReferenceImpl<*, *>): IntReference {
        val declared = orderedMapper()

        return BuiltinType.Int { block ->
            leavesOf(transfer).asReversed().forEach { it.operand.emit(block) }
            leavesOf(other.transfer).asReversed().forEach { it.operand.emit(block) }

            when (declared) {
                null -> block.addInstruction(SubArithmeticOperationInstruction)

                else -> block.addInstruction {
                    OrderedComparisonOperationInstruction(declared.compositeKey)
                }
            }
        }
    }

    /**
     * Ranks the list of keys of this composite on the stack, so that the server orders them by
     * their first leaf. An enum needs none, the position of its entry being its first leaf.
     */
    fun rank(block: Block<*>, optional: Boolean) {
        val declared = orderedMapper() ?: return
        block.addInstruction { RankOrderedListInstruction(declared.compositeKey, optional) }
    }

    /**
     * The names of the entries of an enum, in order.
     */
    val entries: List<String>
        get() = checkNotNull(names) { "The entries of the enum are not known here" }

    /**
     * The position of the entry of an enum, null for any other composite.
     */
    val ordinal: IntReference?
        get() = (transfer as? IntReference).takeIf { orderedMapper() == null }

    // The mapper whose order the server gives, null for an enum, which orders by its entries.
    private fun orderedMapper(): Mapper<*, *>? = when (val declared = mapper?.declared()) {
        null, is EnumMapper<*> -> null

        is SealedObjectMapper<*> -> {
            error("Programs cannot order the objects of a sealed hierarchy, by their compareTo")
        }

        else -> declared
    }

    fun withTransfer(transfer: Any?): CompositeReferenceImpl<T, M> =
        CompositeReferenceImpl(transfer, mapper, names)
}

// The names of the entries of an enum, or the texts of the objects of a sealed hierarchy, like
// Kotlin's toString, from the mapper of its hierarchy.
private fun namesOf(mapper: Mapper<*, *>): List<String>? {
    val names = when (val declared = mapper.declared()) {
        is EnumMapper<*> -> declared.entries.map { it.name }
        is SealedObjectMapper<*> -> declared.objects.map { it.toString() }
        else -> null
    }

    return names?.takeIf { it.isNotEmpty() }
}

// The mapper a service declared, the one of its hierarchy for a subtype.
private fun Mapper<*, *>.declared(): Mapper<*, *> = when (this) {
    is SubtypeMapper<*, *> -> root
    else -> this
}

@Suppress("UNCHECKED_CAST")
internal val <T, M : Mapper<*, *>> CompositeReference<T, M>.impl: CompositeReferenceImpl<T, M>
    get() = resolved<CompositeReferenceImpl<*, *>>() as CompositeReferenceImpl<T, M>

internal val CompositeReference<*, *>.transfer: Any?
    get() = impl.transfer
