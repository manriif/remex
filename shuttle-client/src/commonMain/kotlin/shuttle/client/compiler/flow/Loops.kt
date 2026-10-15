package shuttle.client.compiler.flow

import shuttle.client.compiler.block.Block
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.DoWhileCondition
import shuttle.client.dsl.flow.DoWhileConditionImpl
import shuttle.client.dsl.flow.DoWhileScope
import shuttle.client.dsl.flow.LoopControl
import shuttle.client.dsl.enumerable.Enumerable
import shuttle.client.dsl.enumerable.EnumerableInternal
import shuttle.client.dsl.reference.Condition
import shuttle.instruction.IfFalseJumpInstruction
import shuttle.instruction.IfTrueJumpInstruction
import shuttle.instruction.ToJumpInstruction

internal fun <R> doWhileLoop(
    block: Block<R>,
    body: DoWhileScope<R>.(LoopControl) -> DoWhileCondition
) = IterationFlow(block).run {
    var doWhileCondition: DoWhileCondition? = null

    applyBody { control ->
        doWhileCondition = DoWhileScopeImpl(this).use { scope ->
            body(scope, control)
        }
    }

    val condition = when (val condition = doWhileCondition) {
        is DoWhileConditionImpl -> condition.condition
        null -> error("DoWhile body never reaches its While condition")
    }

    applyCondition {
        condition.operand.emit(block)
        block.addInstruction { IfTrueJumpInstruction(bodyLabel.index) }
    }
}

internal fun <R> whileLoop(
    block: Block<R>,
    condition: Condition,
    body: BlockScope<R>.(LoopControl) -> Unit
) = IterationFlow(block).run {
    applyCondition {
        condition.operand.emit(block)
        block.addInstruction { IfFalseJumpInstruction(endLabel.index) }
    }

    applyBody { loop ->
        body(loop)
        block.addInstruction { ToJumpInstruction(conditionLabel.index) }
    }
}

internal fun <R, T> forLoop(
    block: Block<R>,
    enumerable: Enumerable<T>,
    body: (BlockScope<R>.(control: LoopControl, value: T) -> Unit)
) = when (enumerable) {
    is EnumerableInternal -> enumerable.loop(block, body)
}