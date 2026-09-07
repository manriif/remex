@file:Suppress("FunctionName")

package shuttle.client.compiler.exception

public sealed interface Try {

    @IgnorableReturnValue
    public fun Catch(
        catchable: Catchable,
        block: (exception: Caught) -> Unit
    ): Try

    public fun Finally(block: () -> Unit)
}