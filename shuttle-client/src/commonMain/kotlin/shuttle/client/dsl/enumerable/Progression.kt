@file:Suppress("FunctionName")

package shuttle.client.dsl.enumerable

public sealed interface Progression<T, S> : Enumerable<T> {

    public infix fun Step(value: S): Progression<T, S>
}