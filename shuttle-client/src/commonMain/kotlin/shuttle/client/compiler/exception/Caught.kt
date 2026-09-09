@file:Suppress("FunctionName")

package shuttle.client.compiler.exception

public sealed interface Caught {

    public fun Throw(): Nothing
}