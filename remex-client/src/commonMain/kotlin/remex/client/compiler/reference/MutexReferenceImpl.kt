package remex.client.compiler.reference

import remex.client.compiler.block.Operand
import remex.client.dsl.reference.MutexReference
import remex.internal.value.ValueType

internal class MutexReferenceImpl(override val operand: Operand) : MutexReference() {

    override val valueType: ValueType<*>
        get() = ValueType.OfMutex

    override fun withOperand(operand: Operand): MutexReference = MutexReferenceImpl(operand)
}
