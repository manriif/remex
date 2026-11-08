package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.ReferenceInternal
import shuttle.client.dsl.reference.referenceToString
import shuttle.value.ValueType
import shuttle.reference.ResourceReference

internal class ResourceReferenceImpl<T>(override val operand: Operand) :
    ResourceReference<T>,
    ReferenceInternal<ResourceReference<T>> {

    override val valueType: ValueType<*>
        get() = ValueType.OfResource

    override fun withOperand(operand: Operand): ResourceReference<T> =
        ResourceReferenceImpl(operand)

    override fun toString(): String = referenceToString()
}
