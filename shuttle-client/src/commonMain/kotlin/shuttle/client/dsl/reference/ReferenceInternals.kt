package shuttle.client.dsl.reference

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.PrimitiveType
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

internal interface OptionalReferenceInternal<R : BuiltinReference<R>, out S : Reference> :
    OptionalReference<R>,
    ReferenceInternal<S>

internal interface BuiltinReferenceInternal<P : BuiltinReference<P>> :
    OptionalReferenceInternal<P, P>,
    BuiltinReference<P> {

    val type: PrimitiveType<*, P>

    companion object {

        val <R : BuiltinReference<R>> BuiltinReference<R>.impl: BuiltinReferenceInternal<R>
            get() = when (this) {
                is BuiltinReferenceInternal -> this
            }
    }
}

internal interface DeferredReferenceInternal<out T : OptionalReference<*>> {

    val result: ReferenceInternal<T>
}