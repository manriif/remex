package remex.client.function

import remex.adapter.Descriptor
import remex.adapter.ExportAdapter
import remex.adapter.ImportAdapter
import remex.adapter.InOutAdapter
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
     * of its type parameters, and those of its input and output.
     */
    public fun <Input, Import : Any, Export : Any, Output> invocable(
        typeArguments: List<InOutAdapter<*, *>>,
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable<Input, Import, Export, Output>

    /**
     * Returns the invocable of the function for the adapters of its type arguments, in the order
     * of its type parameters, and that of its output.
     */
    public fun <Export : Any, Output> invocable(
        typeArguments: List<InOutAdapter<*, *>>,
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable<Unit, Unit, Export, Output>

    /**
     * Returns the invocable of the function for the adapters of its type arguments, in the order
     * of its type parameters, and those of its input.
     */
    public fun <Input, Import : Any> invocable(
        typeArguments: List<InOutAdapter<*, *>>,
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>
    ): Invocable<Input, Import, Unit, Unit>

    /**
     * Returns the invocable of the function for the adapters of its type arguments, in the order
     * of its type parameters, for a function whose lambdas alone hold them.
     */
    public fun invocable(typeArguments: List<InOutAdapter<*, *>>): Invocable<Unit, Unit, Unit, Unit>
}
