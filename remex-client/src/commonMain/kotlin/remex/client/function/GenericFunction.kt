package remex.client.function

import remex.adapter.Adapter
import remex.annotation.RemexGeneratedApi
import remex.client.invocable.Invocable

/**
 * A service function with type parameters, registered once like any other. Each call gets the
 * invocable for the adapters of its type arguments. The generated API calls it.
 *
 * A value of a type parameter crosses like a value of its type argument. The server never knows
 * that type, so the call sends the shape of each argument first.
 */
@RemexGeneratedApi
public interface GenericFunction {

    /**
     * Returns the invocable of the function for the adapters of its type arguments, in the order
     * of its type parameters, and those of its input and output. A function that takes or gives
     * nothing has the `UnitAdapter` there.
     */
    public fun <Input, Import : Any, Export : Any, Output> invocable(
        typeArguments: List<Adapter<*, *>>,
        input: Adapter<Input, Import>,
        output: Adapter<Output, Export>
    ): Invocable<Input, Import, Export, Output>
}
