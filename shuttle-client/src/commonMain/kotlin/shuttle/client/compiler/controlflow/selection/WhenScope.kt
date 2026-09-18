package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.literal.LiteralScope

public interface WhenScope<T> : LiteralScope {

    @IgnorableReturnValue
    public operator fun Evaluation.invoke(body: @BlockDsl BlockScope.() -> T)
}