@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluatable

public interface If {

    @IgnorableReturnValue
    public fun Elif(
        evaluatable: Evaluatable,
        body: @BlockDsl BlockScope.() -> Unit
    ): If

    public fun Else(body: @BlockDsl BlockScope.() -> Unit)
}