package shuttle.client.compiler.flow

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.Label
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.Expression
import shuttle.client.dsl.flow.Conditional
import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.reference.Condition
import shuttle.internal.instruction.IfFalseJumpInstruction
import shuttle.internal.instruction.ToJumpInstruction
import shuttle.utils.closeable.UnsafeCloseableScope

internal abstract class ConditionalFlow<R, T>(protected val block: Block<R>) :
    Conditional<R, T>,
    UnsafeCloseableScope() {

    private val branches = mutableListOf<Pair<Label, Result<T>>>()
    private val endLabel = block.label("conditional_end")

    // Where the flow goes when no branch so far is taken: the next branch, else the end.
    protected var currentBranchLabel: Label? = null

    protected val isElseSet: Boolean
        get() = currentBranchLabel == null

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
        branches.asReversed().forEach { (label, result) ->
            label.place()

            if (handle != null && result.isSuccess) {
                handle(block, result.getOrThrow())
                block.addInstruction { ToJumpInstruction(endLabel.index) }
            }
        }

        // Without an else block, the last condition jumps to the end when it is false.
        currentBranchLabel?.place()
        endLabel.place()
    }

    override fun onClose() {
        if (!endLabel.isPlaced) {
            finalizeFlow(null)
        }
    }

    protected fun applyBranchBody(body: @BlockDsl (BlockScope<R>.() -> T)) {
        // Label for the return of the branch
        val branchId = branches.size
        val returnLabel = block.label("conditional_branch_return_$branchId")
        val bodyResult = block.scoped(body)

        branches.add(returnLabel to bodyResult)

        if (bodyResult.isSuccess) {
            block.addInstruction { ToJumpInstruction(returnLabel.index) }
        }
    }

    protected fun applyBranch(
        condition: Condition,
        body: @BlockDsl (BlockScope<R>.() -> T)
    ) {
        // Label for the next entry the current one will jump to if it evaluates to false
        val nextBranchId = branches.size + 1
        val nextBranchLabel = block.label("conditional_branch_$nextBranchId")

        // Place the previous branch starting from here
        currentBranchLabel?.place()
        currentBranchLabel = nextBranchLabel

        condition.impl.operand.emit(block)
        block.addInstruction { IfFalseJumpInstruction(nextBranchLabel.index) }
        applyBranchBody(body)
    }

    override fun Else(body: @BlockDsl (BlockScope<R>.() -> T)): Expression<T> {
        val elseLabel = checkNotNull(currentBranchLabel) {
            "Only one else block is allowed in a conditional flow"
        }

        // Make the last branch jump to the else block if it evaluates to false
        elseLabel.place()
        applyBranchBody(body)

        // Prevent future branch
        currentBranchLabel = null
        return ExpressionImpl()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Expression
    ///////////////////////////////////////////////////////////////////////////

    private inner class ExpressionImpl : ExpressionInternal<R, T> {

        override fun handleBranches(handle: (Block<R>, T) -> Unit) =
            notClosed { finalizeFlow(handle) }
    }
}