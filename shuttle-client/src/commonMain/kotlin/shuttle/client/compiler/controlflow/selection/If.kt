@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.BooleanReference

public interface If<R, T> : Selection<R, T> {

    @IgnorableReturnValue
    public fun Elif(
        evaluation: BooleanReference,
        body: @BlockDsl BlockScope<R>.() -> T
    ): If<R, T>
}