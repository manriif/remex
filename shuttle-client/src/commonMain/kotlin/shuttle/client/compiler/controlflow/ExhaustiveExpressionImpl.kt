package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.BlockMarker

internal class ExhaustiveExpressionImpl<T>(
    private val endMarker: BlockMarker,
    private val branchReturns: List<BranchReturn<T>>
) : ExhaustiveExpression<T> {

    data class BranchReturn<T>(
        val marker: BlockMarker,
        val value: T
    )
}