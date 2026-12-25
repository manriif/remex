/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.client.compiler.range

import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.client.compiler.flow.IterationFlow
import remex.client.compiler.literal.LiteralOperand
import remex.client.compiler.reference.BuiltinReferenceInternal.Companion.impl
import remex.client.compiler.reference.Leaf
import remex.client.compiler.reference.zipLeaves
import remex.client.dsl.BlockScope
import remex.client.dsl.flow.LoopControl
import remex.client.dsl.range.Progression
import remex.internal.instruction.IfTrueJumpInstruction
import remex.internal.instruction.NeqComparisonOperationInstruction
import remex.internal.instruction.ToJumpInstruction
import remex.internal.value.Value
import remex.reference.BuiltinReference

/**
 * A progression, or a range going through its values. Remex makes every progression.
 */
internal open class ProgressionImpl<T : BuiltinReference<T>, S : BuiltinReference<S>>(
    protected val start: T,
    protected val end: T,
    protected val step: S,
    private val kind: ProgressionKind
) : Progression<T, S>,
    RangeInternal {

    override fun Step(value: S): Progression<T, S> =
        ProgressionImpl(start, end, value, kind)

    // A progression holds its step with its bounds, like a triple.
    override fun zip(other: RangeInternal?, combine: (Leaf, Leaf?) -> Operand): RangeInternal {
        @Suppress("UNCHECKED_CAST")
        val progression = other as ProgressionImpl<T, S>?

        return ProgressionImpl(
            start = start.zipLeaves(progression?.start, combine),
            end = end.zipLeaves(progression?.end, combine),
            step = step.zipLeaves(progression?.step, combine),
            kind = kind
        )
    }

    /**
     * The counter steps before every iteration but the first, so an iteration takes one jump. A
     * literal step of one increments the counter without a local.
     */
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
        else -> error("${this::class.simpleName} is not a progression of the Remex client")
    }
