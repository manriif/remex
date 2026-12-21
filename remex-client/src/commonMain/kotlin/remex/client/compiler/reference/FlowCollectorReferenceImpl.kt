package remex.client.compiler.reference

import remex.adapter.Adapter
import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.client.compiler.block.Task
import remex.client.compiler.variable.LocalVariable
import remex.client.toShortChecking
import remex.internal.instruction.EmitStreamInstruction
import remex.internal.value.ValueType
import remex.reference.FlowCollectorReference

/**
 * Emits the leaves of each element. A produced flow lists them with its adapter, which also
 * writes Null as null leaves. A derived flow emits elements that have their shape already.
 */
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
        val operand = operand

        if (operand is ProducerCollector && block.task === operand.task) {
            operand.load(block)
        } else {
            operand.emit(block)
        }

        fields.asReversed().forEach { field ->
            field.emit(block)
        }

        block.addInstruction(EmitStreamInstruction(fields.size.toShortChecking()))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        // The elements are laid out like the type of the adapter.
        fun <E> of(operand: Operand, adapter: Adapter<*, *>) =
            FlowCollectorReferenceImpl<E>(operand) { element ->
                leavesOf(element.typedBy(adapter)).map { it.operand }
            }

        fun <E> derived(operand: Operand) = FlowCollectorReferenceImpl<E>(operand) { element ->
            leavesOf(element).map { it.operand }
        }
    }
}

/**
 * The collector of a producer. When only its own task emits through it, its collection may run
 * the producer in place. Any other use lets it escape: another task, a lambda or a function may
 * emit through it while the producer runs.
 */
internal class ProducerCollector(private val local: LocalVariable<*>, val task: Task) : Operand {

    var escapes: Boolean = false
        private set

    override fun emit(block: Block<*>) {
        escapes = true
        local.emit(block)
    }

    /**
     * An emit of its own task.
     */
    fun load(block: Block<*>) = local.emit(block)
}

@Suppress("UNCHECKED_CAST")
internal val <E> FlowCollectorReference<E>.impl: FlowCollectorReferenceImpl<E>
    get() = resolved<FlowCollectorReferenceImpl<*>>() as FlowCollectorReferenceImpl<E>
