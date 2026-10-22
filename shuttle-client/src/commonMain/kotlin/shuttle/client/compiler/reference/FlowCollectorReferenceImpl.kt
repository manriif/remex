package shuttle.client.compiler.reference

import shuttle.adapter.ExportAdapter
import shuttle.client.adapter.ExporterImpl
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.FlowCollectorReference
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.field.ExportField
import shuttle.client.field.FieldGetter
import shuttle.instruction.EmitStreamInstruction
import shuttle.primitive.Primitive
import shuttle.toShortChecking
import shuttle.value.ValueType

// A null adapter means builtin elements, which are a single field.
internal class FlowCollectorReferenceImpl<E>(
    override val operand: Operand,
    private val adapter: ExportAdapter<E, *>?
) : FlowCollectorReference<E>() {

    override val valueType: ValueType<*>
        get() = ValueType.OfFlowCollector

    override fun withOperand(operand: Operand): FlowCollectorReference<E> =
        FlowCollectorReferenceImpl(operand, adapter)

    fun emit(block: Block<*>, element: E) {
        val fields = if (adapter == null) {
            listOf(element as Primitive)
        } else {
            val exports = mutableListOf<ExportField<E>>()

            ExporterImpl(FieldGetter.self(), block.variables, exports).use { scope ->
                adapter.run { scope.describe() }
            }

            exports.map { (getter, _) -> getter.get(element) }
        }

        operand.emit(block)

        fields.asReversed().forEach { field ->
            (field as Reference).referenceImpl.operand.emit(block)
        }

        block.addInstruction(EmitStreamInstruction(fields.size.toShortChecking()))
    }
}
