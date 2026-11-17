package shuttle.client.function

import shuttle.adapter.Descriptor
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.invocable.Invocable

// A function with type parameters, registered once like any other. Each call takes the invocable
// of its adapters, made of those of its type arguments.
@ShuttleGeneratedApi
public interface GenericFunction {

    public fun <Input, Import : Any, Export : Any, Output> invocable(
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable<Input, Import, Export, Output>

    public fun <Export : Any, Output> invocable(
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable<Unit, Unit, Export, Output>

    public fun <Input, Import : Any> invocable(
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>
    ): Invocable<Input, Import, Unit, Unit>
}
