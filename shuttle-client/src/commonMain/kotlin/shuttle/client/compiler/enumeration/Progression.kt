@file:Suppress("FunctionName")

package shuttle.client.compiler.enumeration

public sealed interface Progression<T, S> : Enumerable<T> {

    public fun Step(value: S): Progression<T, S>
}