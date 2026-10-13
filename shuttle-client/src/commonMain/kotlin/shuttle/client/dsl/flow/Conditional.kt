@file:Suppress("FunctionName")

package shuttle.client.dsl.flow

import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.Expression

public interface Conditional<R, T> {

    @IgnorableReturnValue
    public fun Else(body: @BlockDsl BlockScope<R>.() -> T): Expression<T>
}