@file:Suppress("FunctionName")

package shuttle.client.compiler.controlflow

public interface Loop {

    public fun Break(): Nothing

    public fun Continue(): Nothing
}