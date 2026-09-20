package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.BlockMarker

internal class ExhaustiveExpression<T>(
    private val endMarker: BlockMarker,
    private val branchReturns: List<BranchReturn<T>>
) : Expression<T> {

    data class BranchReturn<T>(
        val marker: BlockMarker,
        val value: T
    )
}