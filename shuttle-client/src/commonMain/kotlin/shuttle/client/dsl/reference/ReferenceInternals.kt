package shuttle.client.dsl.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.reference.PrimitiveType

internal sealed interface ReferenceInternal<T, P : PrimitiveReference<T, P>> : Reference<P> {

    val type: PrimitiveType<T, P>

    override fun Equals(other: Reference<*>): BooleanReference {
        TODO("Not yet implemented")
    }
}

///////////////////////////////////////////////////////////////////////////
// Primitives
///////////////////////////////////////////////////////////////////////////

internal interface PrimitiveReferenceInternal<T, P : PrimitiveReference<T, P>> :
    ReferenceInternal<T, P>,
    PrimitiveReference<T, P>,
    HasOperand {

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
}