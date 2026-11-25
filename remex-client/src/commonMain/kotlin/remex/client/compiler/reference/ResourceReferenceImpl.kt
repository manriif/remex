package remex.client.compiler.reference

import remex.client.compiler.block.Operand
import remex.internal.value.ValueType
import remex.reference.ResourceReference

internal class ResourceReferenceImpl<T>(override val operand: Operand) :
    ResourceReference<T>,
    ReferenceInternal<ResourceReference<T>> {

    override val valueType: ValueType<*>
        get() = ValueType.OfResource

    override fun withOperand(operand: Operand): ResourceReference<T> =
        ResourceReferenceImpl(operand)

    override fun toString(): String = referenceToString()
}
