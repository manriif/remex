@file:Suppress("FunctionName")

package remex.client.dsl.flow

import remex.client.compiler.flow.ExpressionInternal
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.Expression
import remex.client.dsl.reference.FaultReference
import remex.client.fault.Catchable

public abstract class Try<R, T> internal constructor() : ExpressionInternal<R, T> {

    @IgnorableReturnValue
    public abstract fun <U> Catch(
        catchable: Catchable<*, U>,
        body: @BlockDsl BlockScope<R>.(throwable: FaultReference<U>) -> T
    ): Try<R, T>

    @IgnorableReturnValue
    public abstract fun Finally(body: @BlockDsl BlockScope<R>.() -> Unit): Expression<T>
}