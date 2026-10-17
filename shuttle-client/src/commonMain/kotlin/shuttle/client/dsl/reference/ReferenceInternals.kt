package shuttle.client.dsl.reference

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.stream.StreamCollector
import shuttle.value.ValueType

internal sealed interface ReferenceInternal<out R : Reference> : Reference, HasOperand {

    val valueType: ValueType<*>

    fun withOperand(operand: Operand): R

    companion object {

        @Suppress("UNCHECKED_CAST")
        val <R : Reference> R.referenceImpl: ReferenceInternal<R>
            get() = when (val reference: Reference = this) {
                is ReferenceInternal<*> -> reference as ReferenceInternal<R>
            }
    }
}

internal interface OptionalReferenceInternal<R : PrimitiveReference<R>, out S : Reference> :
    OptionalReference<R>,
    ReferenceInternal<S>

internal interface PrimitiveReferenceInternal<P : PrimitiveReference<P>> :
    OptionalReferenceInternal<P, P>,
    PrimitiveReference<P> {

    val type: PrimitiveType<*, P>

    companion object {

        val <R : PrimitiveReference<R>> PrimitiveReference<R>.impl: PrimitiveReferenceInternal<R>
            get() = when (this) {
                is PrimitiveReferenceInternal -> this
            }
    }
}

internal interface FlowCollectorReferenceInternal<E, O> {

    val collector: StreamCollector<E, O>
}

internal interface DeferredReferenceInternal<out T : OptionalReference<*>> {

    val result: ReferenceInternal<T>
}