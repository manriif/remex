package shuttle.client.compiler.reference

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.primitive.PrimitiveMetadata
import shuttle.client.compiler.reference.Reference.Primitive

internal sealed interface ReferenceInternal<T> : Reference<T>

///////////////////////////////////////////////////////////////////////////
// Primitives
///////////////////////////////////////////////////////////////////////////

internal interface PrimitiveReference<T, P : Primitive<T, P>> :
    ReferenceInternal<P>,
    Primitive<T, P>,
    StackValueSource.Owner {

    val metadata: PrimitiveMetadata<T, P>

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