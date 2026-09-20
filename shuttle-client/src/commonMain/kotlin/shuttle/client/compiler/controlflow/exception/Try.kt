@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow.exception

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.controlflow.Expression
import shuttle.client.compiler.controlflow.ExpressionInternal

public abstract class Try<T> internal constructor() : ExpressionInternal<T> {

    @IgnorableReturnValue
    public abstract fun Catch(
        catchable: Catchable,
        body: @BlockDsl BlockScope.(exception: Caught) -> T
    ): Try<T>

    @IgnorableReturnValue
    public abstract fun Finally(body: @BlockDsl BlockScope.() -> Unit): Expression<T>
}