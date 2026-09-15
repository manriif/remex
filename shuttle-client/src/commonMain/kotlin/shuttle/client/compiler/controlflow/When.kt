@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluation

public sealed interface When {

    @IgnorableReturnValue
    public operator fun Evaluation.invoke(body: @BlockDsl BlockScope.() -> Unit)

    public fun Else(body: @BlockDsl BlockScope.() -> Unit): Expression<Unit>
}