package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.FaultReference
import shuttle.client.dsl.reference.ThrowableReference
import shuttle.client.fault.Catchable
import shuttle.client.fault.CatchableImpl
import shuttle.client.fault.CatchableImpl.Companion.impl
import shuttle.client.field.pulledFrom
import shuttle.internal.instruction.CastExceptionInstruction
import shuttle.internal.instruction.CauseExceptionInstruction
import shuttle.internal.instruction.CheckExceptionInstruction
import shuttle.internal.instruction.Instruction
import shuttle.internal.instruction.MessageExceptionInstruction
import shuttle.internal.value.ValueType
import shuttle.reference.BooleanReference
import shuttle.reference.OptionalReference
import shuttle.reference.StringReference

// A throwable of any fault, the one a program reads as the cause of another.
internal class ThrowableReferenceImpl(override val operand: Operand) : ThrowableReference() {

    override val valueType: ValueType<*>
        get() = ValueType.OfThrowable

    override val Message: OptionalReference<StringReference>
        get() = OptionalReferenceImpl.of(BuiltinType.String, read(MessageExceptionInstruction))

    override val Cause: OptionalReference<ThrowableReference>
        get() {
            val cause = read(CauseExceptionInstruction)
            return presentOf(cause, ThrowableReferenceImpl(cause))
        }

    override fun withOperand(operand: Operand): ThrowableReference = ThrowableReferenceImpl(operand)

    override fun Is(fault: Catchable<*, *>): BooleanReference {
        val catchable = fault.impl
        val check = CheckExceptionInstruction(catchable.namespace, catchable.identifier)

        return BuiltinType.Boolean(read(check))
    }

    override fun <T> As(fault: Catchable<*, T>): FaultReference<T> {
        val catchable = fault.impl
        val cast = CastExceptionInstruction(catchable.namespace, catchable.identifier, true)

        return FaultReferenceImpl(read(cast), catchable)
    }

    override fun <T> AsOrNull(fault: Catchable<*, T>): OptionalReference<FaultReference<T>> {
        val catchable = fault.impl
        val cast = CastExceptionInstruction(catchable.namespace, catchable.identifier, false)
        val read = read(cast)

        return presentOf(read, FaultReferenceImpl(read, catchable))
    }

    // The throwable, then the instruction reading it.
    private fun read(instruction: Instruction): Operand = Operand { block ->
        operand.emit(block)
        block.addInstruction(instruction)
    }
}

// A throwable of a known fault, whose data each field reads when used.
internal class FaultReferenceImpl<T>(
    override val operand: Operand,
    private val catchable: CatchableImpl<*, T>,
    override val data: T = catchable.pulledFrom(operand)
) : FaultReference<T>() {

    private val throwable = ThrowableReferenceImpl(operand)

    override val valueType: ValueType<*>
        get() = ValueType.OfThrowable

    override val Message: OptionalReference<StringReference>
        get() = throwable.Message

    override val Cause: OptionalReference<ThrowableReference>
        get() = throwable.Cause

    override fun withOperand(operand: Operand): FaultReference<T> =
        FaultReferenceImpl(operand, catchable)

    override fun Is(fault: Catchable<*, *>): BooleanReference = throwable.Is(fault)

    override fun <U> As(fault: Catchable<*, U>): FaultReference<U> = throwable.As(fault)

    override fun <U> AsOrNull(fault: Catchable<*, U>): OptionalReference<FaultReference<U>> =
        throwable.AsOrNull(fault)
}
