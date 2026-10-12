@file:Suppress("FunctionName")

package shuttle.client.dsl.flow

import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope

public interface If<R, T> : Conditional<R, T> {

    @IgnorableReturnValue
    public fun ElseIf(
        condition: BooleanReference,
        body: @BlockDsl BlockScope<R>.() -> T
    ): If<R, T>
}