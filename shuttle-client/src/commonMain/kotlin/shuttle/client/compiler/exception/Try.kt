@file:Suppress("FunctionName")

package shuttle.client.compiler.exception

import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockScope

public sealed interface Try {

    @IgnorableReturnValue
    public fun Catch(
        catchable: Catchable,
        body: @BlockDsl BlockScope.(exception: Caught) -> Unit
    ): Try

    public fun Finally(body: @BlockDsl BlockScope.() -> Unit)
}