package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.flow.IterationFlow
import shuttle.client.compiler.reference.operand.StreamIteration
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.LoopControl
import shuttle.client.dsl.reference.FlowCollectorReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.instruction.CloseStreamInstruction
import shuttle.instruction.IfFalseJumpInstruction
import shuttle.instruction.NextStreamInstruction
import shuttle.instruction.OpenStreamInstruction
import shuttle.instruction.ToJumpInstruction
import shuttle.value.ValueType

internal class FlowReferenceImpl<E>(
    override val operand: Operand,
    private val createElement: (iteration: StreamIteration) -> E
) : FlowReference<E>() {

    override val valueType: ValueType<*>
        get() = ValueType.OfFlow

    override fun withOperand(operand: Operand): FlowReference<E> =
        FlowReferenceImpl(operand, createElement)

    override fun <R> loop(
        block: Block<R>,
        body: BlockScope<R>.(control: LoopControl, value: E) -> Unit
    ) {
        val iteration = StreamIteration(
            task = block.task,
            collection = block.variables.createLocal("collection", ValueType.OfInt),
            element = block.variables.createLocal("element", ValueType.OfInt)
        )

        // Each loop builds its own element, so nested loops over the same flow stay independent.
        val element = createElement(iteration)

        operand.emit(block)
        block.addInstruction(OpenStreamInstruction)
        iteration.collection.store(block)

        val flow = IterationFlow(block)

        // Registered after the iteration flow, so it runs once the end label is placed.
        block.addOnCloseListener {
            iteration.collection.emit(block)
            block.addInstruction(CloseStreamInstruction)
        }

        flow.applyCondition {
            iteration.collection.emit(block)
            block.addInstruction(NextStreamInstruction)
            iteration.element.store(block)
            block.addInstruction { IfFalseJumpInstruction(flow.endLabel.index) }
        }

        flow.applyBody { loop ->
            body(loop, element)
            block.addInstruction { ToJumpInstruction(flow.conditionLabel.index) }
        }

        iteration.active = false
    }
}

internal class FlowCollectorReferenceImpl<E>(override val operand: Operand) : FlowCollectorReference<E>() {

    override val valueType: ValueType<*>
        get() = ValueType.OfFlowCollector

    override fun withOperand(operand: Operand): FlowCollectorReference<E> = FlowCollectorReferenceImpl(operand)
}
