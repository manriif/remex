package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.expression.Expression
import shuttle.client.compiler.expression.ExpressionInternal
import shuttle.client.compiler.instruction.JumpInstructionResolver
import shuttle.client.compiler.reference.PrimitiveReference.Companion.impl
import shuttle.closeable.UnsafeCloseableScope

internal abstract class SelectionFlow<R, T>(protected val block: Block<R>) :
    Selection<R, T>,
    UnsafeCloseableScope() {

    private val branches = mutableListOf<Pair<BlockMarker, Result<T>>>()
    private val endMarker = block.marker("selection_end")
    private var currentBranchMarker: BlockMarker? = null

    protected val isElseSet: Boolean
        get() = currentBranchMarker == null

    init {
        block.addOnCloseListener(::close)
    }

    private fun finalizeFlow(handle: ((Block<R>, T) -> Unit)?) {
        check(!endMarker.isMarked) {
            "Selection has been finalized"
        }

        branches.forEach { (marker, result) ->
            marker.mark()

            result.onSuccess { value ->
                handle?.invoke(block, value)
            }

            block.addInstruction(JumpInstructionResolver.To(endMarker))
        }

        endMarker.mark()
    }

    override fun onClose() {
        if (!endMarker.isMarked) {
            finalizeFlow(null)
        }
    }

    private fun applyBranchBody(body: @BlockDsl (BlockScope<R>.() -> T)) {
        // Marker for the return of the branch
        val branchId = branches.size
        val returnMarker = block.marker("selection_branch_return_$branchId")
        val bodyResult = block.scoped(body)

        branches.add(returnMarker to bodyResult)
        block.addInstruction(JumpInstructionResolver.To(returnMarker))
    }

    protected fun applyBranch(
        evaluation: BooleanReference,
        body: @BlockDsl (BlockScope<R>.() -> T)
    ) {
        // Marker for the next entry the current one will jump to if it evaluates to false
        val nextBranchId = branches.size + 1
        val nextBranchMarker = block.marker("selection_branch_$nextBranchId")

        // Mark the previous branch starting from here
        currentBranchMarker?.mark()
        currentBranchMarker = nextBranchMarker

        evaluation.impl.source.push(block)
        block.addInstruction(JumpInstructionResolver.IfFalse(nextBranchMarker))
        applyBranchBody(body)
    }

    override fun Else(body: @BlockDsl (BlockScope<R>.() -> T)): Expression<T> {
        val elseMarker = checkNotNull(currentBranchMarker) {
            "Only one else block is allowed in a selection flow"
        }

        // Make the last branch jump to the else block if it evaluates to false
        elseMarker.mark()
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