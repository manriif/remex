package shuttle.client.invocable

import kotlin.properties.ReadOnlyProperty

public sealed interface Invocable<Imports, Output> {

    public typealias Property<Imports, Output> = ReadOnlyProperty<Any?, Invocable<Imports, Output>>

    public operator fun invoke(imports: Imports): Invocation<Output>

    /**
     * Returns a representation of this [Invocable].
     */
    override fun toString(): String
}