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
package remex.client.compiler.flow

import remex.client.compiler.Label
import remex.client.compiler.block.Block
import remex.client.compiler.block.ExpressionScopeImpl
import remex.client.compiler.reference.contains
import remex.client.compiler.reference.impl
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.flow.WhenBranch
import remex.client.dsl.reference.Condition
import remex.internal.instruction.Instruction
import remex.reference.CollectionReference

/**
 * A when on a subject read once before, whose branches jump in one go from a switch on its
 * position, like the entry of an enum or the case of a sealed value. A branch that tests the
 * subject in its place, like one on collections, with a guard or on null, ends the switch, and the
 * branches after it jump from a new one, so the first branch that holds is taken. What the scope
 * writes between two branches, like the call of an `In` argument, ends the switch too, so it runs
 * when no branch before is taken.
 */
internal abstract class SwitchWhenImpl<R : Any, V, T>(
    block: Block<R>,
    around: ExpressionScopeImpl<R>
) : GuardedWhenImpl<R, T>(block, around),
    ExhaustiveWhenInternal<R, T> {

    /**
     * The subject the collections of a branch search for.
     */
    protected abstract val subject: V

    /**
     * The positions the subject may be at, each with the name of what stands there, like an entry.
     */
    protected abstract val positions: Map<Int, String>

    /**
     * Tells whether the subject is null, null itself for a subject that never is.
     */
    protected abstract val absent: Condition?

    // The switch the next branch joins, none before the first branch and after a branch tested
    // in its place.
    private var openSwitch: Switch? = null

    // The positions an earlier branch takes, which stay with it.
    private val coverage = Coverage()

    /**
     * Emits what the switch reads.
     */
    protected abstract fun emitSwitched()

    /**
     * The switch from the position first, each target the one of the next position.
     */
    protected abstract fun switch(first: Int, targets: List<Short>, default: Short): Instruction

    override fun missing(): List<String> = coverage.missing(positions, nullable = absent != null)

    protected fun branch(positions: List<Int>, body: @BlockDsl BlockScope<R>.() -> T) {
        val switch = openSwitch?.takeUnless { it.default.isFollowed } ?: open()
        val label = scopeBlock.label("when_is")

        coverage.take(positions).forEach { switch.targets[it] = label }

        label.place()
        flow.applyBranchBody(body)

        // A position no branch takes goes after the last branch.
        switch.default = scopeBlock.label("when_else", place = true)
    }

    protected fun branchIn(
        collections: List<CollectionReference<V>>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) {
        tested(anyOf(collections.map { it.impl.contains(subject) }), body)
    }

    /**
     * A branch on any of the collections holding the subject, which waits for its guard.
     */
    protected fun guardedIn(collections: List<CollectionReference<V>>): WhenBranch<R, T> =
        guarded(collections.map { it.impl.contains(subject) })

    /**
     * The branch of a null subject, which a switch sends past its branches.
     */
    protected fun branchAbsent(body: @BlockDsl BlockScope<R>.() -> T) {
        coverage.absent = true
        tested(nullable(), body)
    }

    /**
     * The branch of a null subject that waits for its guard.
     */
    protected fun guardedAbsent(): WhenBranch<R, T> = guarded(nullable())

    private fun nullable(): Condition = checkNotNull(absent) { "The subject is never null" }

    override fun tested(
        condition: BlockScope<R>.() -> Condition,
        guard: (BlockScope<R>.() -> Condition)?,
        body: @BlockDsl BlockScope<R>.() -> T
    ) {
        openSwitch = null
        super.tested(condition, guard, body)
    }

    // The branches are known once the scope ran, when the instruction is resolved.
    private fun open(): Switch {
        val switch = Switch()

        emitSwitched()

        scopeBlock.addInstruction {
            val first = switch.targets.keys.minOrNull() ?: 0
            val last = switch.targets.keys.maxOrNull() ?: -1
            val labels = (first..last).map { (switch.targets[it] ?: switch.default).index }

            switch(first, labels, switch.default.index)
        }

        openSwitch = switch
        return switch
    }

    private class Switch {

        val targets = mutableMapOf<Int, Label>()
        lateinit var default: Label
    }
}
