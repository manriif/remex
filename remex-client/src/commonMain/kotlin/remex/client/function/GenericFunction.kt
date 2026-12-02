package remex.client.function

import remex.adapter.Descriptor
import remex.adapter.ExportAdapter
import remex.adapter.ImportAdapter
import remex.annotation.RemexGeneratedApi
import remex.client.invocable.Invocable

/**
 * A service function with type parameters, registered once like any other. Each call gets the
 * invocable for the adapters of its type arguments. The generated API calls it.
 */
@RemexGeneratedApi
public interface GenericFunction {

    /**
     * Returns the invocable of the function for the adapters of its type arguments.
     */
    public fun <Input, Import : Any, Export : Any, Output> invocable(
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable<Input, Import, Export, Output>

    /**
     * Returns the invocable of the function for the adapters of its type arguments.
     */
    public fun <Export : Any, Output> invocable(
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable<Unit, Unit, Export, Output>

    /**
     * Returns the invocable of the function for the adapters of its type arguments.
     */
    public fun <Input, Import : Any> invocable(
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>
    ): Invocable<Input, Import, Unit, Unit>
}
