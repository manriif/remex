@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluation

public interface If {

    @IgnorableReturnValue
    public fun Elif(
        evaluation: Evaluation,
        body: @BlockDsl BlockScope.() -> Unit
    ): If

    public fun Else(body: @BlockDsl BlockScope.() -> Unit): Expression<Unit>
}