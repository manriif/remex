package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.evaluation.EvaluationInternal.Companion.impl
import shuttle.client.compiler.instruction.JumpInstructionResolver
import shuttle.closeable.UnsafeCloseableScope

internal abstract class ConditionalFlow(protected val block: Block): UnsafeCloseableScope() {

    private var conditionCount = 0
    private var currentMarker: BlockMarker? = null
    private val endMarker = block.marker("conditional_end")

    protected val isElseSet: Boolean
        get() = currentMarker == null

    init {
        block.addOnCloseListener(::close)
    }

    protected fun applyEntry(
        evaluation: Evaluation,
        body: @BlockDsl (BlockScope.() -> Unit)
    ) = block.run {
        // Mark the previous if or else if branch starting from here
        currentMarker?.mark()

        // Marker for the next entry the current one will jump to if it evaluates to false
        val nextMarker = block.marker("conditional_branch_${++conditionCount}")
        currentMarker = nextMarker

        evaluation.impl.push(this)
        addInstruction(JumpInstructionResolver.IfFalse(nextMarker))
        scoped(body)
        addInstruction(JumpInstructionResolver.To(endMarker))
    }

    protected fun applyElse(body: @BlockDsl (BlockScope.() -> Unit)): Expression<Unit> {
        val previousMarker = checkNotNull(currentMarker) {
            "Only one else block is allowed in a conditional control flow"
        }

        // Make the last entry jump to the else block if it evaluates to false
        previousMarker.mark()
        block.scoped(body)

        // Prevent future elif
        currentMarker = null
        return ExpressionImpl.cast()
    }

    override fun onClose() {
        check(!endMarker.isMarked)
        endMarker.mark()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Expression
    ///////////////////////////////////////////////////////////////////////////

    private object ExpressionImpl: Expression<Nothing> {

        @Suppress("UNCHECKED_CAST")
        fun <T> cast(): Expression<T> = this as Expression<T>
    }
}