package shuttle.client.dsl.reference

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.Leaf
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

// A nullable value. Its operand is its check, null when the value is absent.
// A builtin checks itself, any other value has a presence before its leaves.
internal interface OptionalReferenceInternal<T> :
    OptionalReference<T>,
    ReferenceInternal<OptionalReference<T>> {

    val value: T
    val checksItself: Boolean

    // The check combined with the other check, then each leaf with the other leaf.
    fun zip(
        other: OptionalReferenceInternal<*>?,
        combine: (Leaf, Leaf?) -> Operand
    ): OptionalReferenceInternal<T>
}

internal interface BuiltinReferenceInternal<P : BuiltinReference<P>> :
    ReferenceInternal<P>,
    BuiltinReference<P> {

    val type: BuiltinType<*, P>

    companion object {

        val <R : BuiltinReference<R>> BuiltinReference<R>.impl: BuiltinReferenceInternal<R>
            get() = when (this) {
                is BuiltinReferenceInternal -> this
            }
    }
}

internal interface DeferredReferenceInternal<out T> {

    val result: T
}
