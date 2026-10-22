package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.ThrowableReference
import shuttle.value.ValueType

internal class ThrowableReferenceImpl<T>(override val operand: Operand) : ThrowableReference<T>() {

    override val valueType: ValueType<*>
        get() = ValueType.OfThrowable

    override fun withOperand(operand: Operand): ThrowableReference<T> = ThrowableReferenceImpl(operand)
}
