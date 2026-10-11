package shuttle.client.function

import shuttle.client.exports.ExportAdapter
import shuttle.client.imports.ImportAdapter
import shuttle.client.invocable.Invocable
import shuttle.function.FunctionConfiguration

public sealed interface FunctionFactory {

    public fun <Input : Any, Import : Any, Export : Any, Output : Any> creating(
        configurator: FunctionConfiguration<Input, Output>,
        importAdapter: ImportAdapter<Input, Import>,
        exportAdapter: ExportAdapter<Export, Output>,
    ): Invocable.Property<Input, Import, Export, Output>

    public fun <Export : Any, Output : Any> FunctionFactory.creating(
        configurator: FunctionConfiguration<Unit, Output>,
        exportAdapter: ExportAdapter<Export, Output>,
    ): Invocable.Property<Unit, Unit, Export, Output>

    public fun <Input : Any, Import : Any> FunctionFactory.creating(
        configurator: FunctionConfiguration<Input, Unit>,
        importAdapter: ImportAdapter<Input, Import>,
    ): Invocable.Property<Input, Import, Unit, Unit>

    public fun FunctionFactory.creating(
        configurator: FunctionConfiguration<Unit, Unit>
    ): Invocable.Property<Unit, Unit, Unit, Unit>
}