@file:Suppress("FunctionName")

package shuttle.client.dsl.flow

import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.reference.Condition

public interface If<R, T> : Conditional<R, T> {

    @IgnorableReturnValue
    public fun ElseIf(
        condition: Condition,
        body: @BlockDsl BlockScope<R>.() -> T
    ): If<R, T>
}