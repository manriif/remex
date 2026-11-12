package shuttle.client.compiler.flow

import shuttle.client.compiler.Label
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.EnumWhenScope
import shuttle.client.dsl.reference.ordinal
import shuttle.instruction.SwitchJumpInstruction
import shuttle.reference.EnumReference

// One jump by the position of the entry, to the branch taking it, else to the else branch.
internal class EnumWhenImpl<R, E : Enum<E>, T>(
    block: Block<R>,
    value: EnumReference<E>
) : EnumWhenScope<R, E, T>,
    ConditionalFlow<R, T>(block) {

    private val targets = mutableMapOf<Int, Label>()

    init {
        val default = block.label("when_else")
        currentBranchLabel = default

        value.ordinal.impl.operand.emit(block)

        // The branches are known once the scope ran, when the instruction is resolved.
        block.addInstruction {
            val first = targets.keys.minOrNull() ?: 0
            val last = targets.keys.maxOrNull() ?: -1
            val labels = (first..last).map { (targets[it] ?: default).index }

            SwitchJumpInstruction(first, labels, default.index)
        }
    }

    // An entry an earlier branch takes stays with it.
    override fun Is(vararg entries: E, body: @BlockDsl BlockScope<R>.() -> T) = notClosed {
        check(!isElseSet) { "A branch cannot follow the else branch" }

        val label = block.label("when_is")

        entries.map { it.ordinal }.filter { it !in targets }.forEach { targets[it] = label }
        label.place()
        applyBranchBody(body)
    }
}
