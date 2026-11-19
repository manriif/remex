package shuttle.client.compiler.reference

import shuttle.adapter.EnumMapper
import shuttle.adapter.Mapper
import shuttle.adapter.SealedObjectMapper
import shuttle.adapter.SubtypeMapper
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.internal.instruction.CompositeComparisonOperationInstruction
import shuttle.internal.instruction.CompositeStringConversionInstruction
import shuttle.internal.instruction.RankCompositeListInstruction
import shuttle.internal.instruction.SubArithmeticOperationInstruction
import shuttle.reference.CompositeReference
import shuttle.reference.BooleanReference
import shuttle.reference.IntReference
import shuttle.reference.StringReference

// The transfer in its program form: a builtin reference or a transfer twin. An enum knows the
// names of its entries, so its text is the name of its entry, like Kotlin's toString. So does a
// sealed hierarchy of objects. Any other composite gets the toString of its value from the server,
// which reads it back from the transfer through the mapper its service declared.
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
            return with(LiteralScopeImpl) {
                val literals = names.map(::Literal)
                ListOf(literals.first(), *literals.drop(1).toTypedArray())[ordinal]
            }
        }

        val declared = mapper?.declared() ?: return textOf(transfer)
        val leaves = leavesOf(transfer)

        return BuiltinType.String(Operand { block ->
            leaves.asReversed().forEach { it.operand.emit(block) }
            block.addInstruction { CompositeStringConversionInstruction(declared.compositeKey) }
        })
    }

    fun CompareTo(other: CompositeReference<T, M>): IntReference = compareTo(other.impl)

    // The order of two composites, like Kotlin's compareTo. An enum compares the positions of its
    // entries. Any other composite compares its values, which the server reads back from the
    // transfers through the mapper its service declared.
    fun compareTo(other: CompositeReferenceImpl<*, *>): IntReference {
        val declared = orderedMapper()

        return BuiltinType.Int(Operand { block ->
            leavesOf(transfer).asReversed().forEach { it.operand.emit(block) }
            leavesOf(other.transfer).asReversed().forEach { it.operand.emit(block) }

            when (declared) {
                null -> block.addInstruction(SubArithmeticOperationInstruction)

                else -> block.addInstruction {
                    CompositeComparisonOperationInstruction(declared.compositeKey)
                }
            }
        })
    }

    // Ranks the list of keys of this composite on the stack, so that the server orders them by
    // their first leaf. An enum needs none, the position of its entry being its first leaf.
    fun rank(block: Block<*>, optional: Boolean) {
        val declared = orderedMapper() ?: return
        block.addInstruction { RankCompositeListInstruction(declared.compositeKey, optional) }
    }

    // The position of the entry of an enum, null for any other composite.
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

// Null below an absent nullable model.
internal fun transferOf(value: CompositeReference<*, *>?): Any? = value?.transfer
