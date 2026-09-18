@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluation

public interface If<T> : Selection<T> {

    @IgnorableReturnValue
    public fun Elif(
        evaluation: Evaluation,
        body: @BlockDsl BlockScope.() -> T
    ): If<T>
}