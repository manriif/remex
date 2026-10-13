package shuttle.client.function

import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ImportAdapter
import shuttle.client.invocable.Invocable
import shuttle.function.FunctionConfiguration

public interface FunctionFactory {

    public fun <Input : Any, Import : Any, Export : Any, Output : Any> creating(
        configuration: FunctionConfiguration<Input, Output>,
        importAdapter: ImportAdapter<Input, Import>,
        exportAdapter: ExportAdapter<Export, Output>,
    ): Invocable.Provider<Input, Import, Export, Output>

    public fun <Export : Any, Output : Any> creating(
        configuration: FunctionConfiguration<Unit, Output>,
        exportAdapter: ExportAdapter<Export, Output>,
    ): Invocable.Provider<Unit, Unit, Export, Output>

    public fun <Input : Any, Import : Any> creating(
        configuration: FunctionConfiguration<Input, Unit>,
        importAdapter: ImportAdapter<Input, Import>,
    ): Invocable.Provider<Input, Import, Unit, Unit>

    public fun creating(
        configuration: FunctionConfiguration<Unit, Unit>
    ): Invocable.Provider<Unit, Unit, Unit, Unit>
}