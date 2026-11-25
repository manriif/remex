@file:Suppress("FunctionName")

package remex.client.dsl.flow

import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.Expression

public interface Conditional<R, T> {

    @IgnorableReturnValue
    public fun Else(body: @BlockDsl BlockScope<R>.() -> T): Expression<T>
}