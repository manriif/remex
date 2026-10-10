package shuttle.client.function

import shuttle.client.exports.FunctionExportAdapter
import shuttle.client.exports.UnitExportAdapter
import shuttle.client.imports.FunctionImportAdapter
import shuttle.client.imports.UnitImportAdapter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.UnsafeCloseableScope
import shuttle.function.FunctionConfiguration

internal class FunctionFactoryImpl(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker,
    private val builtin: Boolean
) : FunctionFactory,
    UnsafeCloseableScope() {

    override fun <Input : Any, Import : Any, Export : Any, Output : Any> creating(
        configurator: FunctionConfiguration<Input, Output>,
        importAdapter: FunctionImportAdapter<Input, Import>,
        exportAdapter: FunctionExportAdapter<Export, Output>
    ): Invocable.Property<Input, Import, Export, Output> = notClosed {
        FunctionProperty(
            idGenerator = idGenerator,
            invoker = invoker,
            builtin = builtin,
            identifier = configurator.identifier,
            importAdapter = importAdapter,
            exportAdapter = exportAdapter
        )
    }

    override fun <Export : Any, Output : Any> FunctionFactory.creating(
        configurator: FunctionConfiguration<Unit, Output>,
        exportAdapter: FunctionExportAdapter<Export, Output>
    ): Invocable.Property<Unit, Unit, Export, Output> = creating(
        configurator = configurator,
        importAdapter = UnitImportAdapter,
        exportAdapter = exportAdapter
    )

    override fun <Input : Any, Import : Any> FunctionFactory.creating(
        configurator: FunctionConfiguration<Input, Unit>,
        importAdapter: FunctionImportAdapter<Input, Import>
    ): Invocable.Property<Input, Import, Unit, Unit> = creating(
        configurator = configurator,
        importAdapter = importAdapter,
        exportAdapter = UnitExportAdapter
    )

    override fun FunctionFactory.creating(
        configurator: FunctionConfiguration<Unit, Unit>
    ): Invocable.Property<Unit, Unit, Unit, Unit> = creating(
        configurator = configurator,
        importAdapter = UnitImportAdapter,
        exportAdapter = UnitExportAdapter
    )
}