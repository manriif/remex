package shuttle.client.compiler.range

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.flow.IterationFlow
import shuttle.client.compiler.instruction.JumpPendingInstruction
import shuttle.client.compiler.instruction.OperationPendingInstruction
import shuttle.client.compiler.operation.Operation
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.LoopControl
import shuttle.client.dsl.range.Progression
import shuttle.client.dsl.range.ProgressionInternal
import shuttle.client.dsl.reference.PrimitiveReferenceInternal

internal class ProgressionImpl<T : PrimitiveReferenceInternal<*, T>, S : PrimitiveReferenceInternal<*, S>>(
    private val start: T,
    private val end: T,
    private val step: S,
    private val endExclusive: Boolean
) : ProgressionInternal<T, S> {

    override fun Step(value: S): Progression<T, S> =
        ProgressionImpl(start, end, value, endExclusive)

    override fun <R> loop(block: Block<R>, body: BlockScope<R>.(control: LoopControl, value: T) -> Unit) {
        val counterVariable = block.variables.createUninitialized("counter", start.type.valueType)
        val lastVariable = block.variables.createUninitialized("last", end.type.valueType)
        val stepVariable = block.variables.createUninitialized("step", step.type.valueType)

        start.operand.emit(block)
        counterVariable.store(block)
        counterVariable.emit(block)
        end.operand.emit(block)
        step.operand.emit(block)
        stepVariable.store(block)
        stepVariable.emit(block)

        val operation = if (endExclusive) Operation.ProgressionUntil else Operation.Progression

        block.addInstruction(OperationPendingInstruction(operation))
        lastVariable.store(block)

        val counter = start.type(counterVariable)
        val last = end.type(lastVariable)
        val step = step.type(stepVariable)
        val flow = IterationFlow(block)

        block.addInstruction(JumpPendingInstruction.IfTrue(flow.endLabel))

        flow.applyBody { loop ->
            body(loop, counter)
        }

        flow.applyCondition {
            counter.operand.emit(block)
            last.operand.emit(block)
            block.addInstruction(OperationPendingInstruction(Operation.Comparison.Eq))
            block.addInstruction(JumpPendingInstruction.IfTrue(flow.endLabel))

            counter.operand.emit(block)
            step.operand.emit(block)
            block.addInstruction(OperationPendingInstruction(Operation.Arithmetic.Add))
            counterVariable.store(block)
            block.addInstruction(JumpPendingInstruction.To(flow.bodyLabel))
        }
    }
}