package shuttle.client.compiler.reference.operand

import shuttle.client.adapter.ExporterImpl
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.fault.CatchableImpl
import shuttle.client.field.ExportField
import shuttle.client.field.FieldGetter
import shuttle.instruction.CreateExceptionInstruction

// Creates a new throwable each time it is emitted, like a constructor call.
internal class CreateThrowableOperand<T>(
    private val catchable: CatchableImpl<*, T>,
    private val data: T
) : Operand {

    override fun emit(block: Block<*>) {
        val exports = mutableListOf<ExportField<T>>()

        ExporterImpl(FieldGetter.self(), block.variables, exports).use { scope ->
            catchable.exportAdapter.run { scope.describe() }
        }

        exports.asReversed().forEach { (getter, _) ->
            (getter.get(data) as Reference).referenceImpl.operand.emit(block)
        }

        block.addInstruction(CreateExceptionInstruction(catchable.namespace, catchable.identifier))
    }
}
