package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.flow.IterationFlow
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.reference.PrimitiveType.Companion.boolean
import shuttle.client.compiler.reference.operand.StreamIteration
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.LoopControl
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.instruction.CloseStreamInstruction
import shuttle.instruction.IfFalseJumpInstruction
import shuttle.instruction.NextStreamInstruction
import shuttle.instruction.OpenStreamInstruction
import shuttle.instruction.ToJumpInstruction
import shuttle.value.ValueType

internal class FlowReferenceImpl<T, E>(
    override val operand: Operand,
    private val createElement: (iteration: StreamIteration, registry: VariableRegistry) -> E
) : FlowReference<T, E>() {

    // A handle is an index into the interpreter's handle table.
    override val valueType: ValueType<*>
        get() = ValueType.OfInt

    override fun withOperand(operand: Operand): FlowReference<T, E> =
        FlowReferenceImpl(operand, createElement)

    override fun Equals(other: FlowReference<T, E>): BooleanReference =
        boolean(operation(other.referenceImpl, Operation.Comparison.Eq))

    override fun NotEquals(other: FlowReference<T, E>): BooleanReference =
        boolean(operation(other.referenceImpl, Operation.Comparison.Neq))

    override fun <R> loop(
        block: Block<R>,
        body: BlockScope<R>.(control: LoopControl, value: E) -> Unit
    ) {
        val iteration = StreamIteration(
            collection = block.variables.createLocal("collection", ValueType.OfInt),
            element = block.variables.createLocal("element", ValueType.OfInt)
        )

        // Each loop builds its own element, so nested loops over the same flow stay independent.
        val element = createElement(iteration, block.variables)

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
