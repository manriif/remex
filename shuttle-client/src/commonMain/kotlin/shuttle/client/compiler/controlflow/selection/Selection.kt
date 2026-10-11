@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.expression.Expression

public sealed interface Selection<R, T> {

    public fun Else(body: @BlockDsl BlockScope<R>.() -> T): Expression<T>
}