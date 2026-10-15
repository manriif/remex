package shuttle.client.dsl.flow

import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.literal.LiteralScope

public interface WhenScope<R, T> : LiteralScope {

    @IgnorableReturnValue
    public operator fun BooleanReference.invoke(body: @BlockDsl BlockScope<R>.() -> T)
}