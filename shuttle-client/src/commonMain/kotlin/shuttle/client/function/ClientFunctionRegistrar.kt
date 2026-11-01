package shuttle.client.function

import shuttle.adapter.Descriptor
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.invocable.Invocable

@ShuttleGeneratedApi
public interface ClientFunctionRegistrar {

    public fun <Input, Import : Any, Export : Any, Output> create(
        name: String,
        signature: Long,
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
        exportAdapter: ExportAdapter<Export, Output>,
    ): Invocable<Input, Import, Export, Output>

    public fun <Export : Any, Output> create(
        name: String,
        signature: Long,
        exportAdapter: ExportAdapter<Export, Output>,
    ): Invocable<Unit, Unit, Export, Output>

    public fun <Input, Import : Any> create(
        name: String,
        signature: Long,
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
    ): Invocable<Input, Import, Unit, Unit>

    public fun create(
        name: String,
        signature: Long
    ): Invocable<Unit, Unit, Unit, Unit>
}