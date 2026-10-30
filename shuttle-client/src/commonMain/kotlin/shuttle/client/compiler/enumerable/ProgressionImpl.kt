package shuttle.client.compiler.enumerable

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.flow.IterationFlow
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.LoopControl
import shuttle.client.dsl.enumerable.Progression
import shuttle.client.dsl.enumerable.ProgressionInternal
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.instruction.EqComparisonOperationInstruction
import shuttle.instruction.IfTrueJumpInstruction
import shuttle.instruction.ToJumpInstruction

internal class ProgressionImpl<T : BuiltinReferenceInternal<T>, S : BuiltinReferenceInternal<S>>(
    private val start: T,
    private val end: T,
    private val step: S,
    private val kind: ProgressionKind
) : ProgressionInternal<T, S> {

    override fun Step(value: S): Progression<T, S> =
        ProgressionImpl(start, end, value, kind)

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

        block.addInstruction(kind.operation)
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
            block.addInstruction(EqComparisonOperationInstruction)
            block.addInstruction { IfTrueJumpInstruction(flow.endLabel.index) }

            counter.operand.emit(block)
            step.operand.emit(block)
            block.addInstruction(kind.stepOperation)
            counterVariable.store(block)
            block.addInstruction { ToJumpInstruction(flow.bodyLabel.index) }
        }
    }
}