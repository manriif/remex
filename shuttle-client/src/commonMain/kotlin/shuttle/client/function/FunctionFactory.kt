package shuttle.client.function

import shuttle.client.exports.FunctionExportAdapter
import shuttle.client.imports.FunctionImportAdapter
import shuttle.client.invocable.Invocable
import shuttle.function.FunctionConfiguration

public sealed interface FunctionFactory {

    public fun <Input : Any, Import : Any, Export : Any, Output : Any> creating(
        configurator: FunctionConfiguration<Input, Output>,
        importAdapter: FunctionImportAdapter<Input, Import>,
        exportAdapter: FunctionExportAdapter<Export, Output>,
    ): Invocable.Property<Input, Import, Export, Output>

    public fun <Export : Any, Output : Any> FunctionFactory.creating(
        configurator: FunctionConfiguration<Unit, Output>,
        exportAdapter: FunctionExportAdapter<Export, Output>,
    ): Invocable.Property<Unit, Unit, Export, Output>

    public fun <Input : Any, Import : Any> FunctionFactory.creating(
        configurator: FunctionConfiguration<Input, Unit>,
        importAdapter: FunctionImportAdapter<Input, Import>,
    ): Invocable.Property<Input, Import, Unit, Unit>

    public fun FunctionFactory.creating(
        configurator: FunctionConfiguration<Unit, Unit>
    ): Invocable.Property<Unit, Unit, Unit, Unit>
}