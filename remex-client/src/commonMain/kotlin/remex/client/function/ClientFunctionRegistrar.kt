package remex.client.function

import remex.adapter.Adapter
import remex.annotation.RemexGeneratedApi
import remex.client.invocable.Invocable

/**
 * Registers the functions of a client service, each as an [Invocable] that its generated API calls.
 *
 * The receiver of a function is the name of the type that it belongs to, or null for a function of
 * the service itself.
 */
@RemexGeneratedApi
public interface ClientFunctionRegistrar {

    /**
     * Registers the function [name] of [receiver], or of the service itself when it is `null`, with
     * the adapters of its input and its output. A function that takes or gives nothing has the
     * `UnitAdapter` there.
     */
    public fun <Input, Import : Any, Export : Any, Output> register(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean,
        input: Adapter<Input, Import>,
        output: Adapter<Output, Export>
    ): Invocable<Input, Import, Export, Output>

    /**
     * Registers a function with type parameters, whose adapters each call builds from those of its
     * type arguments.
     */
    public fun registerGeneric(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean
    ): GenericFunction
}