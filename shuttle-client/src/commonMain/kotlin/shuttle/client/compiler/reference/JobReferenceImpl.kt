package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.DeferredReference
import shuttle.client.dsl.reference.JobReference
import shuttle.internal.instruction.Instruction
import shuttle.internal.instruction.IsActiveTaskInstruction
import shuttle.internal.instruction.IsCancelledTaskInstruction
import shuttle.internal.instruction.IsCompletedTaskInstruction
import shuttle.internal.value.ValueType
import shuttle.reference.BooleanReference

internal class JobReferenceImpl(override val operand: Operand) : JobReference() {

    override val valueType: ValueType<*>
        get() = ValueType.OfJob

    override fun withOperand(operand: Operand): JobReference = JobReferenceImpl(operand)

    override fun IsActive(): BooleanReference =
        BuiltinType.Boolean(TaskQueryOperand(operand, IsActiveTaskInstruction))

    override fun IsCompleted(): BooleanReference =
        BuiltinType.Boolean(TaskQueryOperand(operand, IsCompletedTaskInstruction))

    override fun IsCancelled(): BooleanReference =
        BuiltinType.Boolean(TaskQueryOperand(operand, IsCancelledTaskInstruction))
}

internal class DeferredReferenceImpl<T>(
    override val operand: Operand,
    override val result: T?
) : DeferredReference<T>() {

    override val valueType: ValueType<*>
        get() = ValueType.OfDeferred

    override fun withOperand(operand: Operand): DeferredReference<T> =
        DeferredReferenceImpl(operand, result)

    override fun IsActive(): BooleanReference =
        BuiltinType.Boolean(TaskQueryOperand(operand, IsActiveTaskInstruction))

    override fun IsCompleted(): BooleanReference =
        BuiltinType.Boolean(TaskQueryOperand(operand, IsCompletedTaskInstruction))

    override fun IsCancelled(): BooleanReference =
        BuiltinType.Boolean(TaskQueryOperand(operand, IsCancelledTaskInstruction))
}

private class TaskQueryOperand(
    private val handle: Operand,
    private val instruction: Instruction
) : Operand {

    override fun emit(block: Block<*>) {
        handle.emit(block)
        block.addInstruction(instruction)
    }
}
