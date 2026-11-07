package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.flow.IterationFlow
import shuttle.client.compiler.flow.TryImpl
import shuttle.client.compiler.reference.operand.StreamIteration
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.LoopControl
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

    override fun element(iteration: StreamIteration): E = createElement(iteration)

    override fun <R> loop(
        block: Block<R>,
        body: BlockScope<R>.(control: LoopControl, value: E) -> Unit
    ) {
        val collection = block.variables.createLocal("collection", ValueType.OfFlowCollection)

        val iteration = StreamIteration(
            task = block.task,
            element = block.variables.createLocal("element", ValueType.OfFlowElement)
        )

        // Each loop builds its own element, so nested loops over the same flow stay independent.
        val element = createElement(iteration)

        operand.emit(block)
        block.addInstruction(OpenStreamInstruction)
        collection.store(block)

        // The collection closes on every way out of the loop, jumps and exceptions included.
        TryImpl(block) { tryBlock ->
            val flow = IterationFlow(tryBlock)

            flow.applyCondition {
                collection.emit(tryBlock)
                tryBlock.addInstruction(NextStreamInstruction)
                iteration.element.store(tryBlock)
                tryBlock.addInstruction { IfFalseJumpInstruction(flow.endLabel.index) }
            }

            flow.applyBody { loop ->
                body(loop, element)
                tryBlock.addInstruction { ToJumpInstruction(flow.conditionLabel.index) }
            }

            Result.success(Unit)
        }.finally { finallyBlock ->
            collection.emit(finallyBlock)
            finallyBlock.addInstruction(CloseStreamInstruction)
        }

        iteration.active = false
    }
}

