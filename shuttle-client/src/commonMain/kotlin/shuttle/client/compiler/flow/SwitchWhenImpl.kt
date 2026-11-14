package shuttle.client.compiler.flow

import shuttle.client.compiler.Label
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.reference.contains
import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.instruction.Instruction
import shuttle.reference.CollectionReference

// A when on a subject read once before, whose branches jump in one go from a switch on its
// position, like the entry of an enum or the case of a sealed value. A branch on collections
// tests the subject in its place, like Kotlin's in, and the branches after it jump from a new
// switch, so the first branch that holds is taken.
internal abstract class SwitchWhenImpl<R, V, T>(block: Block<R>) : ConditionalFlow<R, T>(block) {

    // The subject the collections of a branch search for.
    protected abstract val subject: V

    // The targets of the open switch, none before the first branch and after a branch on
    // collections.
    private var targets: MutableMap<Int, Label>? = null

    // The positions an earlier branch takes, which stay with it.
    private val taken = mutableSetOf<Int>()

    init {
        currentBranchLabel = block.label("when_next")
    }

    // Emits what the switch reads.
    protected abstract fun emitSwitched()

    // The switch from the position first, each target the one of the next position.
    protected abstract fun switch(first: Int, targets: List<Short>, default: Short): Instruction

    protected fun branch(positions: List<Int>, body: @BlockDsl BlockScope<R>.() -> T) {
        check(!isElseSet) { "A branch cannot follow the else branch" }

        val targets = targets ?: open()
        val label = block.label("when_is")

        positions.filter { it !in taken }.forEach { position ->
            taken += position
            targets[position] = label
        }

        label.place()
        applyBranchBody(body)
    }

    protected fun branch(
        collections: Array<out CollectionReference<V>>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) {
        check(!isElseSet) { "A branch cannot follow the else branch" }
        require(collections.isNotEmpty()) { "A branch takes at least one collection" }

        val condition = collections
            .map { it.impl.contains(subject) }
            .reduce { any, next -> any.impl.Or(next) }

        targets = null
        applyBranch(condition, body)
    }

    // A switch where the flow goes when no branch so far is taken. The branches are known once
    // the scope ran, when the instruction is resolved.
    private fun open(): MutableMap<Int, Label> {
        val targets = mutableMapOf<Int, Label>()
        val default = block.label("when_else")

        currentBranchLabel?.place()
        currentBranchLabel = default
        emitSwitched()

        block.addInstruction {
            val first = targets.keys.minOrNull() ?: 0
            val last = targets.keys.maxOrNull() ?: -1
            val labels = (first..last).map { (targets[it] ?: default).index }

            switch(first, labels, default.index)
        }

        this.targets = targets
        return targets
    }
}
