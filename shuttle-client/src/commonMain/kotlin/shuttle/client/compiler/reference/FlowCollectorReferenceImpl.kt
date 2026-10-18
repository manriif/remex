package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.FlowCollectorReference
import shuttle.value.ValueType

internal class FlowCollectorReferenceImpl<E>(override val operand: Operand) :
    FlowCollectorReference<E>() {

    override val valueType: ValueType<*>
        get() = ValueType.OfFlowCollector

    override fun withOperand(operand: Operand): FlowCollectorReference<E> =
        FlowCollectorReferenceImpl(operand)
}