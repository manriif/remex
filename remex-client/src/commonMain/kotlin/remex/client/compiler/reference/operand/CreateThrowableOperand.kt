package remex.client.compiler.reference.operand

import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.client.compiler.reference.leavesOf
import remex.client.fault.CatchableImpl
import remex.internal.instruction.CreateExceptionInstruction
import remex.internal.instruction.NullLiteralInstruction

/**
 * Creates a new throwable each time it is emitted, like a constructor call.
 */
internal class CreateThrowableOperand<T>(
    private val catchable: CatchableImpl.Concrete<*, T>,
    private val data: T,
    private val cause: Operand?
) : Operand {

    override fun emit(block: Block<*>) {
        when (cause) {
            null -> block.addInstruction(NullLiteralInstruction)
            else -> cause.emit(block)
        }

        leavesOf(data, catchable.adapter).asReversed().forEach { leaf ->
            leaf.operand.emit(block)
        }

        block.addInstruction(CreateExceptionInstruction(catchable.namespace, catchable.identifier))
    }
}
