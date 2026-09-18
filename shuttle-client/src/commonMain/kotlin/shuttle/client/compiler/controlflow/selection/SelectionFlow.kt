package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.controlflow.ExhaustiveExpression
import shuttle.client.compiler.controlflow.ExhaustiveExpressionImpl
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.evaluation.EvaluationInternal.Companion.impl
import shuttle.client.compiler.instruction.JumpInstructionResolver
import shuttle.closeable.UnsafeCloseableScope

internal abstract class SelectionFlow<T>(protected val block: Block) :
    Selection<T>,
    UnsafeCloseableScope() {

    private val branchReturns = mutableListOf<Pair<BlockMarker, T>>()
    private val endMarker = block.marker("condition_flow_end")
    private var currentBranchMarker: BlockMarker? = null

    protected val isElseSet: Boolean
        get() = currentBranchMarker == null

    init {
        block.addOnCloseListener(::close)
    }

    private fun applyBranchBody(body: @BlockDsl (BlockScope.() -> T)) {
        val result = block.scoped {
            val result = body()
        }
    }

    protected fun applyBranch(
        evaluation: Evaluation,
        body: @BlockDsl (BlockScope.() -> T)
    ) = block.run {
        val branchId = branchReturns.size
        val nextBranchId = branchId + 1
        // Marker for the return of the branch
        val branchReturnMarker = block.marker("condition_flow_branch_return_$branchId")
        // Marker for the next entry the current one will jump to if it evaluates to false
        val nextBranchMarker = block.marker("condition_flow_branch_$nextBranchId")

        // Mark the previous branch starting from here
        currentBranchMarker?.mark()
        currentBranchMarker = nextBranchMarker

        evaluation.impl.push(this)
        addInstruction(JumpInstructionResolver.IfFalse(nextBranchMarker))
        applyBranchBody(body)
        addInstruction(JumpInstructionResolver.To(branchReturnMarker))
    }

    override fun Else(body: @BlockDsl (BlockScope.() -> T)): ExhaustiveExpression<T> {
        val elseMarker = checkNotNull(currentBranchMarker) {
            "Only one else block is allowed in a condition flow"
        }

        // Make the last branch jump to the else block if it evaluates to false
        elseMarker.mark()
        applyBranchBody(body)

        // Prevent future elif
        currentBranchMarker = null
        return ExhaustiveExpressionImpl<T>()
    }

    override fun onClose() {
        check(!endMarker.isMarked)
        endMarker.mark()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Expression
    ///////////////////////////////////////////////////////////////////////////

}