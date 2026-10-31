package shuttle.client.compiler.reference.operand

import shuttle.client.field.fieldGetters
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.fault.CatchableImpl
import shuttle.instruction.CreateExceptionInstruction
import shuttle.instruction.NullLiteralInstruction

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

        catchable.exportAdapter.fieldGetters().asReversed().forEach { getter ->
            (getter.get(data) as Reference).referenceImpl.operand.emit(block)
        }

        block.addInstruction(CreateExceptionInstruction(catchable.namespace, catchable.identifier))
    }
}
