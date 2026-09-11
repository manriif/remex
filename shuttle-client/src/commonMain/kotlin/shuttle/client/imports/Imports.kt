package shuttle.client.imports

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.compiler.primitives.Primitive
import shuttle.client.compiler.primitives.PrimitiveProperty

internal sealed interface BoundImport<P> : Import<P> {

    fun getOrCreatePrimitive(
        block: Block,
        name: String
    ): P
}

internal class PullImport<Parent, Input, T, P : Primitive<T>>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: PrimitiveProperty<Input, T, P>,
) : BoundImport<P> {

    override fun getOrCreatePrimitive(
        block: Block,
        name: String
    ): P = property.primitiveConstructor(
        pullMap.createVariable(
            block = block,
            name = name,
            type = property.type,
            resolver = resolver[property.property]
        )
    )
}

internal class VariableImport<P : Primitive<*>>(private val primitive: P) : BoundImport<P> {

    override fun getOrCreatePrimitive(
        block: Block,
        name: String
    ): P = primitive

    companion object {

        fun <T, P : Primitive<T>> from(
            property: PrimitiveProperty<*, T, P>,
            variable: ReadableVariable<out Any?>
        ): VariableImport<P> {
            check(property.type == variable.type) {
                "Import type differs from variable type (${property.type} vs ${variable.type})"
            }

            @Suppress("UNCHECKED_CAST")
            return VariableImport(property.primitiveConstructor(variable as ReadableVariable<T>))
        }
    }
}