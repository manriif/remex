package remex.client.dsl.flow

import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.literal.LiteralScope
import remex.reference.BooleanReference

public interface WhenScope<R, T> : LiteralScope {

    @IgnorableReturnValue
    public operator fun BooleanReference.invoke(body: @BlockDsl BlockScope<R>.() -> T)
}