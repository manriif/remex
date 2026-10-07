package shuttle.client.imports

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.reference.PrimitiveProperty
import shuttle.client.compiler.reference.Reference.Primitive

internal sealed interface BoundImport<P : Primitive<*, P>> : Import<P> {

    fun getOrCreatePrimitive(
        block: Block,
        name: String
    ): P
}

internal class PullImport<Parent, Input, T, P : Primitive<T, P>>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: PrimitiveProperty<Input, T, P>,
) : BoundImport<P> {

    override fun getOrCreatePrimitive(
        block: Block,
        name: String
    ): P = property.metadata.factory(
        pullMap.createVariable(
            block = block,
            name = name,
            type = property.metadata.type,
            resolver = resolver[property.property]
        )
    )
}

internal class PrimitiveImport<P : Primitive<*, P>>(private val primitive: P) : BoundImport<P> {

    override fun getOrCreatePrimitive(
        block: Block,
        name: String
    ): P = primitive

    companion object {

        fun <T, P : Primitive<T, P>> from(
            property: PrimitiveProperty<*, T, P>,
            primitive: Primitive<*, P>
        ): PrimitiveImport<P> {
            @Suppress("UNCHECKED_CAST")
            return PrimitiveImport(property.metadata.factory(primitive))
        }
    }
}