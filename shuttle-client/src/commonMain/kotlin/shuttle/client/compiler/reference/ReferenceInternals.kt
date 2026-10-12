package shuttle.client.compiler.reference

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.primitive.PrimitiveMetadata

internal sealed interface ReferenceInternal<T, P : Primitive<T, P>> : Reference<P> {

    val metadata: PrimitiveMetadata<T, P>
}

///////////////////////////////////////////////////////////////////////////
// Primitives
///////////////////////////////////////////////////////////////////////////

internal interface PrimitiveInternal<T, P : Primitive<T, P>> :
    ReferenceInternal<T, P>,
    Primitive<T, P>,
    StackValueSource.Owner {

    companion object {

        val <T, P : Primitive<T, P>> Primitive<T, P>.impl: PrimitiveInternal<T, P>
            get() = when (this) {
                is PrimitiveInternal -> this
            }

        val Primitive<*, *>.impl: PrimitiveInternal<*, *>
            get() = when (this) {
                is PrimitiveInternal -> this
            }
    }
}

internal class PrimitiveReference<T, P : Primitive<T, P>>(
    override val metadata: PrimitiveMetadata<T, P>,
    override val source: StackValueSource
) : PrimitiveInternal<T, P>

///////////////////////////////////////////////////////////////////////////
// Optional
///////////////////////////////////////////////////////////////////////////

internal class OptionalReference<T, P : Primitive<T, P>, R : Reference<P>>(
    override val metadata: PrimitiveMetadata<T, P>
) : ReferenceInternal<T, P>,
    Optional<R>