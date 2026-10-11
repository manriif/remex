package shuttle.client.compiler.controlflow.selection

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.literal.LiteralScope

public interface WhenScope<R, T> : LiteralScope {

    @IgnorableReturnValue
    public operator fun BooleanReference.invoke(body: @BlockDsl BlockScope<R>.() -> T)
}