package shuttle.client.compiler.reference

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.client.imports.Importer
import shuttle.client.imports.PrimitiveImporter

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
    }
}

internal class PrimitiveReferenceImpl<T, P : Primitive<T, P>>(
    override val metadata: PrimitiveMetadata<T, P>,
    override val source: StackValueSource
) : PrimitiveReference<T, P> {

    override fun createImporter(): Importer<P> = PrimitiveImporter(this)
}