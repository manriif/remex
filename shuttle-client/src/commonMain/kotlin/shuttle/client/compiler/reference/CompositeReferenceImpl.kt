package shuttle.client.compiler.reference

import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.CompositeReference
import shuttle.client.dsl.reference.StringReference
import shuttle.adapter.Mapper
import shuttle.primitive.CompositePrimitive

// The transfer in its program form: a builtin reference or a transfer twin.
internal class CompositeReferenceImpl<T, M : Mapper<T, *>>(val transfer: Any?) :
    CompositeReference<T, M>() {

    override fun Equals(other: CompositePrimitive<T, M>): BooleanReference =
        equalsOf(transfer, other.impl.transfer)

    override fun NotEquals(other: CompositePrimitive<T, M>): BooleanReference =
        Equals(other).Not()

    override fun ToString(): StringReference = textOf(transfer)

    fun withTransfer(transfer: Any?): CompositeReferenceImpl<T, M> =
        CompositeReferenceImpl(transfer)
}

// Every composite of a program is created by the client.
internal val CompositePrimitive<*, *>.impl: CompositeReferenceImpl<*, *>
    get() = this as CompositeReferenceImpl<*, *>

internal val CompositePrimitive<*, *>.transfer: Any?
    get() = impl.transfer

// Null below an absent nullable model.
internal fun transferOf(value: CompositePrimitive<*, *>?): Any? = value?.transfer
