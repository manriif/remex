package shuttle.client.compiler.reference

import shuttle.adapter.EnumMapper
import shuttle.adapter.Mapper
import shuttle.adapter.SealedObjectMapper
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.dsl.reference.resolved
import shuttle.reference.CompositeReference
import shuttle.reference.BooleanReference
import shuttle.reference.IntReference
import shuttle.reference.StringReference

// The transfer in its program form: a builtin reference or a transfer twin. An enum knows the
// names of its entries, so its text is the name of its entry, like Kotlin's toString. So does a
// sealed hierarchy of objects.
internal class CompositeReferenceImpl<T, M : Mapper<T, *>>(
    val transfer: Any?,
    private val names: List<String>? = null
) : CompositeReference<T, M> {

    fun Equals(other: CompositeReference<T, M>): BooleanReference =
        equalsOf(transfer, other.impl.transfer)

    fun NotEquals(other: CompositeReference<T, M>): BooleanReference = Equals(other).impl.Not()

    fun ToString(): StringReference {
        val names = names ?: return textOf(transfer)
        val ordinal = transfer as? IntReference ?: return textOf(transfer)

        return with(LiteralScopeImpl) {
            val literals = names.map(::Literal)
            ListOf(literals.first(), *literals.drop(1).toTypedArray())[ordinal]
        }
    }

    fun withTransfer(transfer: Any?): CompositeReferenceImpl<T, M> =
        CompositeReferenceImpl(transfer, names)
}

// The names of the entries of an enum, or the texts of the objects of a sealed hierarchy, like
// Kotlin's toString, from its mapper.
internal fun namesOf(mapper: Mapper<*, *>): List<String>? = when (mapper) {
    is EnumMapper<*> -> mapper.entries.map { it.name }
    is SealedObjectMapper<*> -> mapper.objects.map { it.toString() }
    else -> null
}?.takeIf { it.isNotEmpty() }

@Suppress("UNCHECKED_CAST")
internal val <T, M : Mapper<T, *>> CompositeReference<T, M>.impl: CompositeReferenceImpl<T, M>
    get() = resolved<CompositeReferenceImpl<*, *>>() as CompositeReferenceImpl<T, M>

internal val CompositeReference<*, *>.transfer: Any?
    get() = impl.transfer

// Null below an absent nullable model.
internal fun transferOf(value: CompositeReference<*, *>?): Any? = value?.transfer
