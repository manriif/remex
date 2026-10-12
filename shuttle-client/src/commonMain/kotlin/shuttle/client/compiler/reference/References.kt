package shuttle.client.compiler.reference

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.primitive.PrimitiveMetadata
import shuttle.client.compiler.reference.Reference.Primitive

internal sealed interface ReferenceInternal<T, P : Primitive<T, P>> : Reference<P> {

    val metadata: PrimitiveMetadata<T, P>
}

///////////////////////////////////////////////////////////////////////////
// Primitives
///////////////////////////////////////////////////////////////////////////

internal interface PrimitiveReference<T, P : Primitive<T, P>> :
    ReferenceInternal<T, P>,
    Primitive<T, P>,
    StackValueSource.Owner {

    companion object {

        val <T, P : Primitive<T, P>> Primitive<T, P>.impl: PrimitiveReference<T, P>
            get() = when (this) {
                is PrimitiveReference -> this
            }

        val Primitive<*, *>.impl: PrimitiveReference<*, *>
            get() = when (this) {
                is PrimitiveReference -> this
            }
    }
}

internal class PrimitiveReferenceImpl<T, P : Primitive<T, P>>(
    override val metadata: PrimitiveMetadata<T, P>,
    override val source: StackValueSource
) : PrimitiveReference<T, P>

///////////////////////////////////////////////////////////////////////////
// Optional
///////////////////////////////////////////////////////////////////////////

internal class OptionalReference<T, P : Primitive<T, P>, R : Reference<P>>(
    override val metadata: PrimitiveMetadata<T, P>
) : ReferenceInternal<T, P>,
    Reference.Optional<R>