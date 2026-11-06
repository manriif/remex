package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.ResourceReference
import shuttle.value.ValueType

internal class ResourceReferenceImpl<T>(override val operand: Operand) :
    ResourceReference<T>() {

    override val valueType: ValueType<*>
        get() = ValueType.OfResource

    override fun withOperand(operand: Operand): ResourceReference<T> =
        ResourceReferenceImpl(operand)
}
