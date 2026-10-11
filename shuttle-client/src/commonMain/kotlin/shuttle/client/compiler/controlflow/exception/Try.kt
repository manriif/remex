@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow.exception

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.expression.Expression
import shuttle.client.compiler.expression.ExpressionInternal

public abstract class Try<R, T> internal constructor() : ExpressionInternal<R, T> {

    @IgnorableReturnValue
    public abstract fun Catch(
        catchable: Catchable,
        body: @BlockDsl BlockScope<R>.(exception: Caught) -> T
    ): Try<R, T>

    @IgnorableReturnValue
    public abstract fun Finally(body: @BlockDsl BlockScope<R>.() -> Unit): Expression<T>
}