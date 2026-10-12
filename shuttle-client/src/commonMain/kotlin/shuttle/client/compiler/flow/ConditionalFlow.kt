package shuttle.client.compiler.flow

import shuttle.client.compiler.block.Block
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.compiler.block.Label
import shuttle.client.dsl.Expression
import shuttle.client.dsl.ExpressionInternal
import shuttle.client.compiler.instruction.JumpPendingInstruction
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.flow.Conditional
import shuttle.closeable.UnsafeCloseableScope

internal abstract class ConditionalFlow<R, T>(protected val block: Block<R>) :
    Conditional<R, T>,
    UnsafeCloseableScope() {

    private val branches = mutableListOf<Pair<Label, Result<T>>>()
    private val endMarker = block.marker("selection_end")
    private var currentBranchMarker: Label? = null

    protected val isElseSet: Boolean
        get() = currentBranchMarker == null

    init {
        block.addOnCloseListener(::close)
    }

    private fun finalizeFlow(handle: ((Block<R>, T) -> Unit)?) {
        check(!endMarker.isPlaced) {
            "Selection has been finalized"
        }

        branches.forEach { (marker, result) ->
            marker.place()

            result.onSuccess { value ->
                handle?.invoke(block, value)
            }

            block.addInstruction(JumpPendingInstruction.To(endMarker))
        }

        endMarker.place()
    }

    override fun onClose() {
        if (!endMarker.isPlaced) {
            finalizeFlow(null)
        }
    }

    private fun applyBranchBody(body: @BlockDsl (BlockScope<R>.() -> T)) {
        // Marker for the return of the branch
        val branchId = branches.size
        val returnMarker = block.marker("selection_branch_return_$branchId")
        val bodyResult = block.scoped(body)

        branches.add(returnMarker to bodyResult)
        block.addInstruction(JumpPendingInstruction.To(returnMarker))
    }

    protected fun applyBranch(
        condition: BooleanReference,
        body: @BlockDsl (BlockScope<R>.() -> T)
    ) {
        // Marker for the next entry the current one will jump to if it evaluates to false
        val nextBranchId = branches.size + 1
        val nextBranchMarker = block.marker("selection_branch_$nextBranchId")

        // Mark the previous branch starting from here
        currentBranchMarker?.place()
        currentBranchMarker = nextBranchMarker

        condition.operand.emit(block)
        block.addInstruction(JumpPendingInstruction.IfFalse(nextBranchMarker))
        applyBranchBody(body)
    }

    override fun Else(body: @BlockDsl (BlockScope<R>.() -> T)): Expression<T> {
        val elseMarker = checkNotNull(currentBranchMarker) {
            "Only one else block is allowed in a selection flow"
        }

        // Make the last branch jump to the else block if it evaluates to false
        elseMarker.place()
        applyBranchBody(body)

        // Prevent future branch
        currentBranchMarker = null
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