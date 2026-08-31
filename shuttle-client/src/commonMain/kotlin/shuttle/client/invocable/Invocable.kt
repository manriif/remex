package shuttle.client.invocable

import kotlin.properties.ReadOnlyProperty

public sealed interface Invocable<Input, Output> {

    public typealias Property<Input, Output> = ReadOnlyProperty<Any?, Invocable<Input, Output>>

    public operator fun invoke(input: Input): Invocation<Output>

    /**
     * Returns a representation of this [Invocable].
     */
    override fun toString(): String
}