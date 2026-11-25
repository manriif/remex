package shuttle.client.compiler.reference.operand

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.fault.CatchableImpl
import shuttle.client.field.leaves
import shuttle.internal.instruction.CreateExceptionInstruction
import shuttle.internal.instruction.NullLiteralInstruction

// Creates a new throwable each time it is emitted, like a constructor call.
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

        catchable.exportDescriptor.leaves(data).asReversed().forEach { leaf ->
            leaf.emitLeaf(block)
        }

        block.addInstruction(CreateExceptionInstruction(catchable.namespace, catchable.identifier))
    }
}
