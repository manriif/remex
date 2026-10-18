package shuttle.client.function

import shuttle.adapters.Descriptor
import shuttle.adapters.ExportAdapter
import shuttle.adapters.ImportAdapter
import shuttle.client.invocable.Invocable

public interface FunctionFactory {

    public fun <Input : Any, Import : Any, Export : Any, Output : Any> creating(
        namespace: Short,
        identifier: Short,
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
        exportAdapter: ExportAdapter<Export, Output>,
    ): Invocable.Provider<Input, Import, Export, Output>

    public fun <Export : Any, Output : Any> creating(
        namespace: Short,
        identifier: Short,
        exportAdapter: ExportAdapter<Export, Output>,
    ): Invocable.Provider<Unit, Unit, Export, Output>

    public fun <Input : Any, Import : Any> creating(
        namespace: Short,
        identifier: Short,
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
    ): Invocable.Provider<Input, Import, Unit, Unit>

    public fun creating(
        namespace: Short,
        identifier: Short,
    ): Invocable.Provider<Unit, Unit, Unit, Unit>
}