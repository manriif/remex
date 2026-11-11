package shuttle.client.invocable

import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty

public sealed interface Invocable<Input, Import, Export, Output> {

    public typealias Property<Input, Import, Export, Output> =
            ReadOnlyProperty<Any?, Invocable<Input, Import, Export, Output>>

    public typealias Provider<Input, Import, Export, Output> =
            PropertyDelegateProvider<Any?, Property<Input, Import, Export, Output>>

    // Runs in the calling coroutine, which cancelling cancels the invocation.
    public suspend operator fun invoke(input: Input): Output

    // Runs in its own coroutine, followed through the returned call.
    public fun call(input: Input): Call<Output>

    /**
     * Returns a representation of this [Invocable].
     */
    override fun toString(): String
}