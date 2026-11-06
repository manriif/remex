package shuttle.client.compiler.reference

import shuttle.adapter.TransferAdapter
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.CompositeReference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal
import shuttle.client.field.leaves
import shuttle.adapter.Mapper
import shuttle.instruction.EqComparisonOperationInstruction
import shuttle.primitive.CompositePrimitive

// The transfer in its program form, with the adapter that lists its leaves.
internal class CompositeReferenceImpl<T, M : Mapper<T, *>>(
    val transfer: Any?,
    private val adapter: TransferAdapter<*, *>
) : CompositeReference<T, M>() {

    // Equal when every leaf of the transfers is.
    override fun Equals(other: CompositePrimitive<T, M>): BooleanReference =
        leaves().zip(other.impl.leaves()) { mine, theirs ->
            BuiltinType.Boolean(mine.operation(theirs, EqComparisonOperationInstruction))
        }.reduce(BooleanReference::And)

    override fun NotEquals(other: CompositePrimitive<T, M>): BooleanReference =
        Equals(other).Not()

    // The leaves of the transfer, in the order of its adapter.
    @Suppress("UNCHECKED_CAST")
    fun leaves(): List<ReferenceInternal<*>> {
        val leaves = (adapter as TransferAdapter<*, Any?>).leaves(transfer)
        return leaves.map { (it as Reference).referenceImpl }
    }
}

// Every composite of a program is created by the client.
internal val CompositePrimitive<*, *>.impl: CompositeReferenceImpl<*, *>
    get() = this as CompositeReferenceImpl<*, *>

internal val CompositePrimitive<*, *>.transfer: Any?
    get() = impl.transfer

// Null below an absent nullable model.
internal fun transferOf(value: CompositePrimitive<*, *>?): Any? = value?.transfer
