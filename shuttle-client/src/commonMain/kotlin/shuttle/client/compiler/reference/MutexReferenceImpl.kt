package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.MutexReference
import shuttle.internal.value.ValueType

internal class MutexReferenceImpl(override val operand: Operand) : MutexReference() {

    override val valueType: ValueType<*>
        get() = ValueType.OfMutex

    override fun withOperand(operand: Operand): MutexReference = MutexReferenceImpl(operand)
}
