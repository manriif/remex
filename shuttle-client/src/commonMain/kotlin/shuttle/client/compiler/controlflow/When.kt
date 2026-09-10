package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluatable

public sealed interface When {

    public sealed interface Else

    @IgnorableReturnValue
    public operator fun Evaluatable.invoke(body: @BlockDsl BlockScope.() -> Unit): Else

    public fun Else(body: @BlockDsl BlockScope.() -> Unit): Else
}