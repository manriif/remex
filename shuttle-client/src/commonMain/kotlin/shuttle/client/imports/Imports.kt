package shuttle.client.imports

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.reference.PrimitiveProperty
import shuttle.client.compiler.reference.PrimitiveReference.Companion.impl
import shuttle.client.compiler.reference.ReadableVariable
import shuttle.client.compiler.reference.Reference

internal sealed interface BoundImport<P> : Import<P> {

    fun getOrCreatePrimitive(
        block: Block,
        name: String
    ): P
}

internal class PullImport<Parent, Input, T, P : Reference<T>>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: PrimitiveProperty<Input, T, P>,
) : BoundImport<P> {

    override fun getOrCreatePrimitive(
        block: Block,
        name: String
    ): P = property.constructor(
        pullMap.createVariable(
            block = block,
            name = name,
            type = property.type,
            resolver = resolver[property.property]
        )
    )
}

internal class PrimitiveImport<P : Reference<*>>(private val primitive: P) : BoundImport<P> {

    override fun getOrCreatePrimitive(
        block: Block,
        name: String
    ): P = primitive

    companion object {

        fun <T, P : Reference<T>> from(
            property: PrimitiveProperty<*, T, P>,
            primitive: Reference.Primitive<*>
        ): PrimitiveImport<P> {
            @Suppress("UNCHECKED_CAST")
            return PrimitiveImport(property.constructor(primitive.impl))
        }
    }
}