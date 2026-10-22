@file:Suppress("FunctionName")

package shuttle.client.dsl.flow

import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.Expression
import shuttle.client.dsl.ExpressionInternal
import shuttle.client.dsl.reference.ThrowableReference
import shuttle.client.fault.Catchable

public abstract class Try<R, T> internal constructor() : ExpressionInternal<R, T> {

    @IgnorableReturnValue
    public abstract fun <U> Catch(
        catchable: Catchable<*, U>,
        body: @BlockDsl BlockScope<R>.(throwable: ThrowableReference<U>) -> T
    ): Try<R, T>

    @IgnorableReturnValue
    public abstract fun Finally(body: @BlockDsl BlockScope<R>.() -> Unit): Expression<T>
}