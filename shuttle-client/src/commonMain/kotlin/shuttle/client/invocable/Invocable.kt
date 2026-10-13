package shuttle.client.invocable

import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty

public sealed interface Invocable<Input, Import, Export, Output> {

    public typealias Property<Input, Import, Export, Output> =
            ReadOnlyProperty<Any?, Invocable<Input, Import, Export, Output>>

    public typealias Provider<Input, Import, Export, Output> =
            PropertyDelegateProvider<Any?, Property<Input, Import, Export, Output>>

    public operator fun invoke(input: Input): Invocation<Output>

    /**
     * Returns a representation of this [Invocable].
     */
    override fun toString(): String
}