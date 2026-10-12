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
    ): Invocable.Property<Input, Import, Export, Output>

    public fun <Export : Any, Output : Any> FunctionFactory.creating(
        configuration: FunctionConfiguration<Unit, Output>,
        exportAdapter: ExportAdapter<Export, Output>,
    ): Invocable.Property<Unit, Unit, Export, Output>

    public fun <Input : Any, Import : Any> FunctionFactory.creating(
        configuration: FunctionConfiguration<Input, Unit>,
        importAdapter: ImportAdapter<Input, Import>,
    ): Invocable.Property<Input, Import, Unit, Unit>

    public fun FunctionFactory.creating(
        configuration: FunctionConfiguration<Unit, Unit>
    ): Invocable.Property<Unit, Unit, Unit, Unit>
}