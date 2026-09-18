@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.controlflow.ExhaustiveExpression

public sealed interface Selection<T> {

    public fun Else(body: @BlockDsl BlockScope.() -> T): ExhaustiveExpression<T>
}