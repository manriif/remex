package shuttle.client.function

import shuttle.adapter.Descriptor
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.client.invocable.Invocable

public interface FunctionRegistrar {

    public fun <Input : Any, Import : Any, Export : Any, Output : Any> creating(
        signature: Long,
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
        exportAdapter: ExportAdapter<Export, Output>,
    ): Invocable.Provider<Input, Import, Export, Output>

    public fun <Export : Any, Output : Any> creating(
        signature: Long,
        exportAdapter: ExportAdapter<Export, Output>,
    ): Invocable.Provider<Unit, Unit, Export, Output>

    public fun <Input : Any, Import : Any> creating(
        signature: Long,
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
    ): Invocable.Provider<Input, Import, Unit, Unit>

    public fun creating(signature: Long): Invocable.Provider<Unit, Unit, Unit, Unit>
}