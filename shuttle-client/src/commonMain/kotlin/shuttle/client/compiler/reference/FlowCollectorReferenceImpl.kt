package shuttle.client.compiler.reference

import shuttle.adapter.ExportAdapter
import shuttle.client.field.leaves
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.ReferenceInternal
import shuttle.client.dsl.reference.referenceToString
import shuttle.client.dsl.reference.resolved
import shuttle.client.compiler.reference.operand.emitLeaf
import shuttle.instruction.EmitStreamInstruction
import shuttle.toShortChecking
import shuttle.value.ValueType
import shuttle.reference.FlowCollectorReference

// Emits the leaves of each element. A produced flow lists them with its adapter, which also
// writes Null as null leaves. A derived flow emits elements that have their shape already.
internal class FlowCollectorReferenceImpl<E>(
    override val operand: Operand,
    private val leaves: (element: E) -> List<Operand>
) : FlowCollectorReference<E>,
    ReferenceInternal<FlowCollectorReference<E>> {

    override val valueType: ValueType<*>
        get() = ValueType.OfFlowCollector

    override fun withOperand(operand: Operand): FlowCollectorReference<E> =
        FlowCollectorReferenceImpl(operand, leaves)

    fun emit(block: Block<*>, element: E) {
        val fields = leaves(element)

        operand.emit(block)

        fields.asReversed().forEach { field ->
            field.emit(block)
        }

        block.addInstruction(EmitStreamInstruction(fields.size.toShortChecking()))
    }

    override fun toString(): String = referenceToString()

    companion object {

        fun <E> of(operand: Operand, adapter: ExportAdapter<E, *>) =
            FlowCollectorReferenceImpl<E>(operand) { element ->
                adapter.leaves(element).map { leaf -> Operand { block -> leaf.emitLeaf(block) } }
            }

        fun <E> derived(operand: Operand) = FlowCollectorReferenceImpl<E>(operand) { element ->
            leavesOf(element).map { it.operand }
        }
    }
}

@Suppress("UNCHECKED_CAST")
internal val <E> FlowCollectorReference<E>.impl: FlowCollectorReferenceImpl<E>
    get() = resolved<FlowCollectorReferenceImpl<*>>() as FlowCollectorReferenceImpl<E>
