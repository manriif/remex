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

import remex.client.compiler.block.Block
import remex.client.compiler.block.ExpressionScopeImpl
import remex.client.compiler.reference.impl
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.Expression
import remex.client.dsl.ExpressionScope
import remex.client.dsl.flow.Conditional
import remex.client.dsl.flow.ExhaustiveWhen
import remex.client.dsl.flow.GuardedWhenScope
import remex.client.dsl.flow.WhenBranch
import remex.client.dsl.flow.WhenCaseBranch
import remex.client.dsl.reference.Condition

/**
 * What the Whens with a subject share: the flow of their branches, the branch that waits for its
 * guard, ElseIf and Else.
 */
internal abstract class GuardedWhenImpl<R : Any, T>(
    block: Block<R>,
    around: ExpressionScopeImpl<R>
) : ExpressionScopeImpl<R>(block, around),
    GuardedWhenScope<R, T>,
    Conditional<R, T> {

    val flow = ConditionalFlow<R, T>(block, "When") { missing() }

    // The branch written without a body, until its If gives it one.
    private var waiting: Any? = null

    /**
     * Names what the branches leave out of the values of the subject. Null when those values are
     * not all known, so only an Else completes the When.
     */
    protected open fun missing(): List<String>? = null

    /**
     * Writes a branch, once the one before it has its body.
     */
    protected fun <B> writing(branch: () -> B): B = notClosed {
        check(waiting == null) { UNGUARDED_BRANCH }
        branch()
    }

    /**
     * Writes a branch that tests [condition], then [guard], in its place among the others.
     */
    protected open fun tested(
        condition: BlockScope<R>.() -> Condition,
        guard: (BlockScope<R>.() -> Condition)? = null,
        body: @BlockDsl BlockScope<R>.() -> T
    ) {
        flow.applyBranch(condition, guard, body)
    }

    /**
     * Writes a branch that tests [condition] in its place among the others.
     */
    protected fun tested(condition: Condition, body: @BlockDsl BlockScope<R>.() -> T) {
        tested({ condition }, body = body)
    }

    /**
     * A branch on [condition] that waits for its guard.
     */
    protected fun guarded(condition: Condition): WhenBranch<R, T> = writing {
        Guarded(condition).also { waiting = it }
    }

    /**
     * A branch on any of the [conditions] that waits for its guard.
     */
    protected fun guarded(conditions: List<Condition>): WhenBranch<R, T> =
        guarded(anyOf(conditions))

    /**
     * A branch on [condition] that waits for its guard, which reads [value] like its body.
     */
    protected fun <V> guarded(condition: Condition, value: V): WhenCaseBranch<R, V, T> = writing {
        GuardedCase(condition, value).also { waiting = it }
    }

    override fun ElseIf(condition: Condition, body: @BlockDsl BlockScope<R>.() -> T) =
        ElseIf({ condition }, body)

    override fun ElseIf(
        condition: BlockScope<R>.() -> Condition,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = writing {
        tested(condition, body = body)
    }

    override fun Else(body: BlockScope<R>.() -> T): Expression<T> = flow.Else(body)

    /**
     * Ends the branches once the body of the scope ran. A body that left before its end, like with
     * a Return, never goes past its branches.
     */
    fun written(body: Result<Unit>) {
        if (body.isFailure) {
            flow.reachesEnd = false
            return
        }

        check(waiting == null) { UNGUARDED_BRANCH }
    }

    // A branch takes its guard where it is written, before the next branch.
    private fun completing(branch: Any) = notClosed {
        check(waiting === branch) { "A branch of a When takes one If, where it is written" }
        waiting = null
    }

    ///////////////////////////////////////////////////////////////////////////
    // Branches
    ///////////////////////////////////////////////////////////////////////////

    private inner class Guarded(private val condition: Condition) : WhenBranch<R, T> {

        override fun If(guard: Condition, body: @BlockDsl BlockScope<R>.() -> T) =
            If({ guard }, body)

        override fun If(
            guard: BlockScope<R>.() -> Condition,
            body: @BlockDsl BlockScope<R>.() -> T
        ) {
            completing(this)
            tested({ condition }, guard, body)
        }
    }

    private inner class GuardedCase<V>(
        private val condition: Condition,
        private val value: V
    ) : WhenCaseBranch<R, V, T> {

        override fun If(
            guard: @BlockDsl ExpressionScope<R>.(value: V) -> Condition,
            body: @BlockDsl BlockScope<R>.(value: V) -> T
        ) {
            completing(this)
            tested({ condition }, { guard(value) }, { body(value) })
        }
    }

    private companion object {

        const val UNGUARDED_BRANCH =
            "A branch of a When has no body. Give it one, or a guard and a body with If"
    }
}

/**
 * A When that gives its value without an Else, through the flow of its branches.
 */
internal interface ExhaustiveWhenInternal<R, T> : ExhaustiveWhen<R, T>, ExpressionInternal<R, T> {

    val flow: ConditionalFlow<R, T>

    override val values: List<T>
        get() = flow.values

    override fun handleBranches(handle: (Block<R>, T) -> Unit) = flow.handleBranches(handle)
}

/**
 * The values of a subject that the branches of a When take, each by its position, to name those
 * they leave out.
 */
internal class Coverage {

    private val taken = mutableSetOf<Int>()

    /**
     * Whether a branch takes the null subject.
     */
    var absent = false

    /**
     * Takes the positions for a branch, and returns those that no branch before it took.
     */
    fun take(positions: List<Int>): List<Int> = positions.filter(taken::add)

    /**
     * Names what is left of the positions, each given with its name, and of null for a subject
     * that may be null.
     */
    fun missing(names: Map<Int, String>, nullable: Boolean): List<String> {
        val left = names.filterKeys { it !in taken }.values
        return left + listOfNotNull(NULL.takeIf { nullable && !absent })
    }

    private companion object {

        const val NULL = "Null"
    }
}

///////////////////////////////////////////////////////////////////////////
// Utilities
///////////////////////////////////////////////////////////////////////////

/**
 * Holds when any of the conditions does, like the conditions of a Kotlin branch, `a, b ->`.
 */
internal fun anyOf(conditions: List<Condition>): Condition =
    conditions.reduce { any, next ->
        any.impl.Or(next)
    }
