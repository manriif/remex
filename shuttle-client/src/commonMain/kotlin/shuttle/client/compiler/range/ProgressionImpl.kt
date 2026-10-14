package shuttle.client.compiler.range

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.flow.IterationFlow
import shuttle.client.compiler.operation.Operation
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.LoopControl
import shuttle.client.dsl.range.Progression
import shuttle.client.dsl.range.ProgressionInternal
import shuttle.client.dsl.reference.PrimitiveReferenceInternal
import shuttle.instruction.IfTrueJumpInstruction
import shuttle.instruction.ToJumpInstruction

internal class ProgressionImpl<T : PrimitiveReferenceInternal<*, T>, S : PrimitiveReferenceInternal<*, S>>(
    private val start: T,
    private val end: T,
    private val step: S,
    private val operation: Operation
) : ProgressionInternal<T, S> {

    override fun Step(value: S): Progression<T, S> =
        ProgressionImpl(start, end, value, operation)

    override fun <R> loop(
        block: Block<R>,
        body: BlockScope<R>.(control: LoopControl, value: T) -> Unit
    ) {
        val counterVariable = block.variables.createLocal("counter", start.type.valueType)
        val lastVariable = block.variables.createLocal("last", end.type.valueType)
        val stepVariable = block.variables.createLocal("step", step.type.valueType)

        start.operand.emit(block)
        counterVariable.store(block)
        counterVariable.emit(block)
        end.operand.emit(block)
        step.operand.emit(block)
        stepVariable.store(block)
        stepVariable.emit(block)

        block.addInstruction(operation)
        lastVariable.store(block)

        val counter = start.type(counterVariable)
        val last = end.type(lastVariable)
        val step = step.type(stepVariable)
        val flow = IterationFlow(block)

        block.addInstruction { IfTrueJumpInstruction(flow.endLabel.index) }

        flow.applyBody { loop ->
            body(loop, counter)
        }

        flow.applyCondition {
            counter.operand.emit(block)
            last.operand.emit(block)
            block.addInstruction(Operation.Comparison.Eq)
            block.addInstruction { IfTrueJumpInstruction(flow.endLabel.index) }

            counter.operand.emit(block)
            step.operand.emit(block)

            // The step is positive, so a descending progression subtracts it.
            block.addInstruction(
                if (operation == Operation.ProgressionDownTo) {
                    Operation.Arithmetic.Sub
                } else {
                    Operation.Arithmetic.Add
                }
            )
            counterVariable.store(block)
            block.addInstruction { ToJumpInstruction(flow.bodyLabel.index) }
        }
    }
}