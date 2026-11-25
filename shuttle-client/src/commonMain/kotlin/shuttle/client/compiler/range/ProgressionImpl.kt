package shuttle.client.compiler.range

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.flow.IterationFlow
import shuttle.client.compiler.literal.LiteralOperand
import shuttle.client.compiler.reference.BuiltinReferenceInternal.Companion.impl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.LoopControl
import shuttle.client.dsl.range.Progression
import shuttle.internal.instruction.IfTrueJumpInstruction
import shuttle.internal.instruction.NeqComparisonOperationInstruction
import shuttle.internal.instruction.ToJumpInstruction
import shuttle.internal.value.Value
import shuttle.reference.BuiltinReference

// A progression, or a range going through its values. Shuttle makes every progression.
internal open class ProgressionImpl<T : BuiltinReference<T>, S : BuiltinReference<S>>(
    private val start: T,
    private val end: T,
    private val step: S,
    private val kind: ProgressionKind
) : Progression<T, S> {

    override fun Step(value: S): Progression<T, S> =
        ProgressionImpl(start, end, value, kind)

    // The counter steps before every iteration but the first, so an iteration takes one jump. A
    // literal step of one increments the counter without a local.
    fun <R> loop(
        block: Block<R>,
        body: BlockScope<R>.(control: LoopControl, value: T) -> Unit
    ) {
        val literalStep = (step.impl.operand as? LiteralOperand)?.value
        val unitStep = literalStep == Value.OfInt(1) || literalStep == Value.OfLong(1)
        val counterVariable = block.variables.createLocal("counter", start.impl.type.valueType)
        val lastVariable = block.variables.createLocal("last", end.impl.type.valueType)

        val stepVariable = if (unitStep) {
            null
        } else {
            block.variables.createLocal("step", step.impl.type.valueType)
        }

        start.impl.operand.emit(block)
        counterVariable.store(block)
        counterVariable.emit(block)
        end.impl.operand.emit(block)
        step.impl.operand.emit(block)
        stepVariable?.store(block)
        stepVariable?.emit(block)

        block.addInstruction(kind.operation)
        lastVariable.store(block)

        val counter = start.impl.type(counterVariable)
        val last = end.impl.type(lastVariable)
        val flow = IterationFlow(block)
        val stepLabel = block.label("loop_step")

        block.addInstruction { IfTrueJumpInstruction(flow.endLabel.index) }
        block.addInstruction { ToJumpInstruction(flow.bodyLabel.index) }

        stepLabel.place()
        counter.impl.operand.emit(block)
        stepVariable?.emit(block)
        block.addInstruction(if (unitStep) kind.unitStepOperation else kind.stepOperation)
        counterVariable.store(block)

        flow.applyBody { loop ->
            body(loop, counter)
        }

        flow.applyCondition {
            counter.impl.operand.emit(block)
            last.impl.operand.emit(block)
            block.addInstruction(NeqComparisonOperationInstruction)
            block.addInstruction { IfTrueJumpInstruction(stepLabel.index) }
        }
    }
}

internal val <T : BuiltinReference<T>> Progression<T, *>.impl: ProgressionImpl<T, *>
    get() = when (this) {
        is ProgressionImpl<T, *> -> this
        else -> error("${this::class.simpleName} is not a progression of the Shuttle client")
    }
