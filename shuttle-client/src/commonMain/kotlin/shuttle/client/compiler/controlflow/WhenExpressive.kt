@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluation

public sealed interface WhenExpressive<T> {

    @IgnorableReturnValue
    public operator fun Evaluation.invoke(body: @BlockDsl BlockScope.() -> T)

    public fun Else(body: @BlockDsl BlockScope.() -> T): Expression<T>
}