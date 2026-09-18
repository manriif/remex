@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow.exception

public sealed interface Caught {

    public fun Throw(): Nothing
}