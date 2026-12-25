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
import remex.client.compiler.block.NoWhenBranchBlockInterruption
import remex.client.compiler.reference.impl
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.Expression
import remex.client.dsl.flow.Conditional
import remex.client.dsl.reference.Condition
import remex.internal.instruction.IfFalseJumpInstruction
import remex.internal.instruction.ToJumpInstruction
import remex.utils.closeable.UnsafeCloseableScope

/**
 * The branches of an `If` or a `When`, tested in order. The label a branch jumps to when it is not
 * taken is placed right after its body, so what the scope writes between two branches, like the
 * call of a condition, runs when the program tests the next one.
 *
 * [missing] names what the branches leave out of a subject whose values are all known, like the
 * entries of an enum. It gives null for any other flow, which only an Else completes. Kotlin's
 * when on such a subject covers every value or has an else, as a statement too. So a flow that ends
 * without its Else must leave nothing out, and then fails for a value that no branch takes, like
 * Kotlin's. Only the mapper of a composite gives such a value, since a call that returns a case
 * unknown to the client fails.
 */
internal class ConditionalFlow<R, T>(
    val block: Block<R>,
    val name: String,
    private val missing: () -> List<String>? = { null }
) : Conditional<R, T>,
    UnsafeCloseableScope() {

    private val branches = mutableListOf<Pair<Label, Result<T>>>()
    private val endLabel = block.label("conditional_end")
    private var isElseSet = false

    // Where the flow is written, which a value that no branch takes fails at.
    private val frame = block.frame

    /**
     * Whether the program goes past the last branch. It does not once the scope of the branches
     * left before its end, like with a Return, so nothing has to complete them.
     */
    var reachesEnd = true

    init {
        block.addOnCloseListener(::close)
    }

    private fun finalizeFlow(handle: ((Block<R>, T) -> Unit)?) {
        check(!endLabel.isPlaced) {
            "Flow has been finalized"
        }

        // A statement has no value to store, so its branches land directly on the end. The value of
        // an expression is stored after its branches in reverse, so the last branch falls into its
        // store and the last store into the end. An interrupted branch stores nothing.
        branches.asReversed().forEach { [label, result] ->
            label.place()

            if (handle != null && result.isSuccess) {
                handle(block, result.getOrThrow())
                block.addInstruction { ToJumpInstruction(endLabel.index) }
            }
        }

        endLabel.place()
    }

    override fun onClose() {
        if (!endLabel.isPlaced) {
            complete()
            finalizeFlow(null)
        }
    }

    // What a flow without Else ends with, once its branches cover every value of its subject.
    private fun complete() {
        if (isElseSet || !reachesEnd) {
            return
        }

        val missing = missing() ?: return
        check(missing.isEmpty()) { uncoveredMessage(missing) }

        applyBranchBody { throw NoWhenBranchBlockInterruption(frame) }
        isElseSet = true
    }

    fun applyBranchBody(body: @BlockDsl (BlockScope<R>.() -> T)) {
        check(!isElseSet) {
            "The $name takes no branch after its Else"
        }

        // Label for the return of the branch
        val branchId = branches.size
        val returnLabel = block.label("conditional_branch_return_$branchId")
        val bodyResult = block.scoped(body)

        branches.add(returnLabel to bodyResult)

        if (bodyResult.isSuccess) {
            block.addInstruction { ToJumpInstruction(returnLabel.index) }
        }
    }

    fun applyBranch(
        condition: Condition,
        body: @BlockDsl (BlockScope<R>.() -> T)
    ) = applyBranch({ condition }, body = body)

    /**
     * A branch whose [condition] runs where the branch is tested, so the functions it calls run
     * only when no branch before it is taken. Its [guard] runs only once the condition holds, like
     * the guard of a Kotlin branch. A condition that never gives a value, like a `Throw`, leaves
     * the body out.
     */
    fun applyBranch(
        condition: BlockScope<R>.() -> Condition,
        guard: (BlockScope<R>.() -> Condition)? = null,
        body: @BlockDsl (BlockScope<R>.() -> T)
    ) {
        check(!isElseSet) {
            "The $name takes no branch after its Else"
        }

        // Label for the next entry the current one will jump to if it evaluates to false
        val nextBranchId = branches.size + 1
        val nextBranchLabel = block.label("conditional_branch_$nextBranchId")

        val holds = listOfNotNull(condition, guard).all { test ->
            block.scoped(test).onSuccess { tested ->
                tested.impl.operand.emit(block)
                block.addInstruction { IfFalseJumpInstruction(nextBranchLabel.index) }
            }.isSuccess
        }

        if (holds) {
            applyBranchBody(body)
        }

        nextBranchLabel.place()
    }

    override fun Else(
        body: @BlockDsl (BlockScope<R>.() -> T)
    ): Expression<T> = notClosed({ closedMessage(name) }) {
        check(!isElseSet) {
            "The $name takes one Else"
        }

        applyBranchBody(body)
        isElseSet = true
        ExpressionImpl()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Expression
    ///////////////////////////////////////////////////////////////////////////

    /**
     * The values of the branches that give one, known before any is stored.
     */
    val values: List<T>
        get() = branches.mapNotNull { [_, result] -> result.getOrNull() }

    /**
     * Writes the end of the flow as an expression, each branch handing its value to [handle]. A
     * flow read without its Else covers every value of its subject, or fails here.
     */
    fun handleBranches(handle: (Block<R>, T) -> Unit) {
        notClosed({ closedMessage(name) }) {
            complete()
            finalizeFlow(handle)
            close()
        }
    }

    private inner class ExpressionImpl : ExpressionInternal<R, T> {

        override val values: List<T>
            get() = this@ConditionalFlow.values

        override fun handleBranches(handle: (Block<R>, T) -> Unit) =
            this@ConditionalFlow.handleBranches(handle)
    }
}

///////////////////////////////////////////////////////////////////////////
// Messages
///////////////////////////////////////////////////////////////////////////

/**
 * The message of a control flow called once closed, like an `If` kept in a Kotlin variable that
 * takes its `Else` too late.
 */
internal fun closedMessage(flow: String): String =
    "The $flow is closed by reading its value, the next statement or the end of its block"

private fun uncoveredMessage(missing: List<String>): String =
    "The When must cover every value of its subject, like Kotlin's when. Add a branch for " +
            "${missing.joinToString()}, or an Else"
