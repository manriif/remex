package shuttle.client.compiler.flow

import shuttle.adapter.SealedObjectMapper
import shuttle.client.compiler.Label
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.SealedObjectWhenScope
import shuttle.client.dsl.position
import shuttle.instruction.SwitchJumpInstruction
import shuttle.reference.SealedObjectReference

// One jump by the position of the object, to the branch taking it, else to the else branch.
internal class SealedObjectWhenImpl<R, M : Any, T>(
    block: Block<R>,
    value: SealedObjectReference<M>,
    private val objects: SealedObjectMapper<M>
) : SealedObjectWhenScope<R, M, T>,
    ConditionalFlow<R, T>(block) {

    private val targets = mutableMapOf<Int, Label>()

    init {
        val default = block.label("when_else")
        currentBranchLabel = default

        value.position.impl.operand.emit(block)

        // The branches are known once the scope ran, when the instruction is resolved.
        block.addInstruction {
            val first = targets.keys.minOrNull() ?: 0
            val last = targets.keys.maxOrNull() ?: -1
            val labels = (first..last).map { (targets[it] ?: default).index }

            SwitchJumpInstruction(first, labels, default.index)
        }
    }

    override fun Is(vararg values: M, body: @BlockDsl BlockScope<R>.() -> T) =
        branch(values.flatMap { objects.positions(it) }, body)

    override fun Equals(vararg values: M, body: @BlockDsl BlockScope<R>.() -> T) =
        branch(values.map { objects.map(it) }, body)

    // A position an earlier branch takes stays with it.
    private fun branch(positions: List<Int>, body: @BlockDsl BlockScope<R>.() -> T) = notClosed {
        check(!isElseSet) { "A branch cannot follow the else branch" }

        val label = block.label("when_is")

        positions.filter { it !in targets }.forEach { targets[it] = label }
        label.place()
        applyBranchBody(body)
    }
}
