@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.BooleanReference

public interface If<T> : Selection<T> {

    @IgnorableReturnValue
    public fun Elif(
        evaluation: BooleanReference,
        body: @BlockDsl BlockScope.() -> T
    ): If<T>
}