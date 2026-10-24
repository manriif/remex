package shuttle.client.compiler.reference

import shuttle.client.adapter.pulledFrom
import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.ThrowableReference
import shuttle.client.fault.CatchableImpl
import shuttle.value.ValueType

internal class ThrowableReferenceImpl<T>(
    override val operand: Operand,
    private val catchable: CatchableImpl<*, T>,
    override val data: T = catchable.exportAdapter.pulledFrom(operand)
) : ThrowableReference<T>() {

    override val valueType: ValueType<*>
        get() = ValueType.OfThrowable

    override fun withOperand(operand: Operand): ThrowableReference<T> =
        ThrowableReferenceImpl(operand, catchable)
}
