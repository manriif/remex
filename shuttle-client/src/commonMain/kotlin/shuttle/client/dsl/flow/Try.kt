@file:Suppress("FunctionName")

package shuttle.client.dsl.flow

import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.Expression
import shuttle.client.dsl.ExpressionInternal

public abstract class Try<R, T> internal constructor() : ExpressionInternal<R, T> {

    @IgnorableReturnValue
    public abstract fun Catch(
        catchable: Catchable<*, *>,
        body: @BlockDsl BlockScope<R>.(exception: Caught) -> T
    ): Try<R, T>

    @IgnorableReturnValue
    public abstract fun Finally(body: @BlockDsl BlockScope<R>.() -> Unit): Expression<T>
}