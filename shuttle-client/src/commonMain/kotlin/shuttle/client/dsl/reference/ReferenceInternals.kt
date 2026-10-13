package shuttle.client.dsl.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate
import shuttle.client.compiler.reference.PrimitiveType

internal sealed interface ReferenceInternal<T, P : PrimitiveReference<T, P>> : Reference<P> {

    val type: PrimitiveType<T, P>
}

///////////////////////////////////////////////////////////////////////////
// Primitives
///////////////////////////////////////////////////////////////////////////

internal interface PrimitiveReferenceInternal<T, P : PrimitiveReference<T, P>> :
    ReferenceInternal<T, P>,
    PrimitiveReference<T, P>,
    HasOperand {

    override fun Equals(other: P): BooleanReference =
        PrimitiveType.boolean(operate(other.impl, Operation.Comparison.Eq))

    override fun NotEquals(other: P): BooleanReference =
        PrimitiveType.boolean(operate(other.impl, Operation.Comparison.Neq))

    companion object {

        val <T, P : PrimitiveReference<T, P>> PrimitiveReference<T, P>.impl: PrimitiveReferenceInternal<T, P>
            get() = when (this) {
                is PrimitiveReferenceInternal -> this
            }

        val PrimitiveReference<*, *>.impl: PrimitiveReferenceInternal<*, *>
            get() = when (this) {
                is PrimitiveReferenceInternal -> this
            }
    }
}

internal class PrimitiveReferenceImpl<T, P : PrimitiveReference<T, P>>(
    override val type: PrimitiveType<T, P>,
    override val operand: Operand
) : PrimitiveReferenceInternal<T, P>

///////////////////////////////////////////////////////////////////////////
// Optional
///////////////////////////////////////////////////////////////////////////

internal class OptionalReferenceImpl<T, P : PrimitiveReference<T, P>, R : Reference<P>>(
    override val type: PrimitiveType<T, P>
) : ReferenceInternal<T, P>,
    OptionalReference<R> {

    override fun OrElse(fallback: R): R {
        TODO("Not yet implemented")
    }

    override fun Equals(other: P): BooleanReference {
        TODO("Not yet implemented")
    }

    override fun NotEquals(other: P): BooleanReference {
        TODO("Not yet implemented")
    }
}