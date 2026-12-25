/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.client.compiler.reference

import remex.client.compiler.block.Operand
import remex.client.compiler.reference.operand.ThrowableSource
import remex.client.dsl.reference.FaultReference
import remex.client.dsl.reference.ThrowableReference
import remex.client.fault.Catchable
import remex.client.fault.CatchableImpl
import remex.client.fault.CatchableImpl.Companion.impl
import remex.internal.instruction.CastExceptionInstruction
import remex.internal.instruction.CauseExceptionInstruction
import remex.internal.instruction.CheckExceptionInstruction
import remex.internal.instruction.Instruction
import remex.internal.instruction.MessageExceptionInstruction
import remex.internal.value.ValueType
import remex.reference.BooleanReference
import remex.reference.OptionalReference
import remex.reference.StringReference

// A throwable of any fault, the one a program reads as the cause of another.
private class ThrowableReferenceImpl(override val operand: Operand) : ThrowableReference() {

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

/**
 * A throwable of a known fault, whose data each field reads when used.
 */
internal class FaultReferenceImpl<T>(
    override val operand: Operand,
    private val catchable: CatchableImpl<*, T>,
    override val Data: T = ReferenceBuilder(
        ThrowableSource(operand, catchable.namespace, catchable.identifier)
    ).twin(catchable.exportDescriptor)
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
