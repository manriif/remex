package shuttle.client.compiler.enumeration

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.controlflow.iteration.IterationFlow
import shuttle.client.compiler.controlflow.iteration.Loop
import shuttle.client.compiler.instruction.JumpInstructionResolver
import shuttle.client.compiler.instruction.OperationInstructionResolver
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.reference.PrimitiveReference

internal interface ProgressionInternal<T, S> :
    EnumerableInternal<T>,
    Progression<T, S>

internal class ProgressionInternalImpl<T : PrimitiveReference<*, T>, S : PrimitiveReference<*, S>>(
    private val start: T,
    private val endInclusive: T,
    private val step: S
) : ProgressionInternal<T, S> {

    override fun Step(value: S): Progression<T, S> =
        ProgressionInternalImpl(start, endInclusive, value)

    override fun <R> loop(block: Block<R>, body: BlockScope<R>.(loop: Loop, value: T) -> Unit) {
        val counterVariable = block.variables.createUninitialized("counter", start.metadata.type)
        val lastVariable = block.variables.createUninitialized("last", endInclusive.metadata.type)
        val stepVariable = block.variables.createUninitialized("step", step.metadata.type)

        start.source.push(block)
        counterVariable.store(block)
        counterVariable.push(block)
        endInclusive.source.push(block)
        step.source.push(block)
        stepVariable.store(block)
        stepVariable.push(block)

        block.addInstruction(OperationInstructionResolver(Operation.Progression))
        lastVariable.store(block)

        val counter = start.metadata.factory(counterVariable)
        val last = endInclusive.metadata.factory(lastVariable)
        val step = step.metadata.factory(stepVariable)
        val flow = IterationFlow(block)

        block.addInstruction(JumpInstructionResolver.IfTrue(flow.endMarker))

        flow.applyBody { loop ->
            body(loop, counter)
        }

        flow.applyEvaluation {
            counter.source.push(block)
            last.source.push(block)
            block.addInstruction(OperationInstructionResolver(Operation.Comparison.Eq))
            block.addInstruction(JumpInstructionResolver.IfTrue(flow.endMarker))

            counter.source.push(block)
            step.source.push(block)
            block.addInstruction(OperationInstructionResolver(Operation.Arithmetic.Add))
            counterVariable.store(block)
            block.addInstruction(JumpInstructionResolver.To(flow.bodyMarker))
        }
    }
}