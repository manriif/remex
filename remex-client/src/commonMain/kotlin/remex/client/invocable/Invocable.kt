package remex.client.invocable

import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty

/**
 * A program or a service function that the client invokes.
 *
 * @param Input the type of its input
 * @param Import the twin of its input
 * @param Export the twin of its output
 * @param Output the type of its output
 */
public sealed interface Invocable<Input, Import, Export, Output> {

    /**
     * The delegate of a `val` that holds an invocable.
     */
    public typealias Property<Input, Import, Export, Output> =
            ReadOnlyProperty<Any?, Invocable<Input, Import, Export, Output>>

    /**
     * Provides the delegate of a `val` that holds an invocable.
     */
    public typealias Provider<Input, Import, Export, Output> =
            PropertyDelegateProvider<Any?, Property<Input, Import, Export, Output>>

    /**
     * Runs in the calling coroutine, which cancelling cancels the invocation.
     */
    public suspend operator fun invoke(input: Input): Output

    /**
     * Runs in its own coroutine, followed through the returned call.
     */
    public fun call(input: Input): Call<Output>

    /**
     * Returns a representation of this [Invocable].
     */
    override fun toString(): String
}