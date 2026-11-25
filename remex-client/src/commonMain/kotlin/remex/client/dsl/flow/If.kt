@file:Suppress("FunctionName")

package remex.client.dsl.flow

import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.reference.Condition

public interface If<R, T> : Conditional<R, T> {

    @IgnorableReturnValue
    public fun ElseIf(
        condition: Condition,
        body: @BlockDsl BlockScope<R>.() -> T
    ): If<R, T>
}