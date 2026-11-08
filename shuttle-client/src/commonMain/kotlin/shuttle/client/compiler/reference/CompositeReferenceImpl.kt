package shuttle.client.compiler.reference

import shuttle.adapter.Mapper
import shuttle.client.dsl.reference.resolved
import shuttle.reference.CompositeReference
import shuttle.reference.BooleanReference
import shuttle.reference.StringReference

// The transfer in its program form: a builtin reference or a transfer twin.
internal class CompositeReferenceImpl<T, M : Mapper<T, *>>(val transfer: Any?) :
    CompositeReference<T, M> {

    fun Equals(other: CompositeReference<T, M>): BooleanReference =
        equalsOf(transfer, other.impl.transfer)

    fun NotEquals(other: CompositeReference<T, M>): BooleanReference = Equals(other).impl.Not()

    fun ToString(): StringReference = textOf(transfer)

    fun withTransfer(transfer: Any?): CompositeReferenceImpl<T, M> =
        CompositeReferenceImpl(transfer)
}

@Suppress("UNCHECKED_CAST")
internal val <T, M : Mapper<T, *>> CompositeReference<T, M>.impl: CompositeReferenceImpl<T, M>
    get() = resolved<CompositeReferenceImpl<*, *>>() as CompositeReferenceImpl<T, M>

internal val CompositeReference<*, *>.transfer: Any?
    get() = impl.transfer

// Null below an absent nullable model.
internal fun transferOf(value: CompositeReference<*, *>?): Any? = value?.transfer
