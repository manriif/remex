@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow.exception

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope

public sealed interface Try<T> {

    @IgnorableReturnValue
    public fun Catch(
        catchable: Catchable,
        body: @BlockDsl BlockScope.(exception: Caught) -> T
    ): Try<T>

    public fun Finally(body: @BlockDsl BlockScope.() -> Unit)
}