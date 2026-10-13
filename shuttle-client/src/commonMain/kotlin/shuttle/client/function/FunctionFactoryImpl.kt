package shuttle.client.function

import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ImportAdapter
import shuttle.client.adapter.UnitExportAdapter
import shuttle.client.adapter.UnitImportAdapter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableFunction
import shuttle.client.invocable.Invoker
import shuttle.client.invocable.invocableProvider
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.UnsafeCloseableScope
import shuttle.function.FunctionConfiguration

internal class FunctionFactoryImpl(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker
) : FunctionFactory,
    UnsafeCloseableScope() {

    override fun <Input : Any, Import : Any, Export : Any, Output : Any> creating(
        configuration: FunctionConfiguration<Input, Output>,
        importAdapter: ImportAdapter<Input, Import>,
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable.Provider<Input, Import, Export, Output> = notClosed {
        invocableProvider { name ->
            InvocableFunction(
                invoker = invoker,
                idGenerator = idGenerator,
                name = name,
                namespace = configuration.namespace,
                identifier = configuration.identifier,
                importAdapter = importAdapter,
                exportAdapter = exportAdapter
            )
        }
    }

    override fun <Export : Any, Output : Any> creating(
        configuration: FunctionConfiguration<Unit, Output>,
        exportAdapter: ExportAdapter<Export, Output>
    ): Invocable.Provider<Unit, Unit, Export, Output> = creating(
        configuration = configuration,
        importAdapter = UnitImportAdapter,
        exportAdapter = exportAdapter
    )

    override fun <Input : Any, Import : Any> creating(
        configuration: FunctionConfiguration<Input, Unit>,
        importAdapter: ImportAdapter<Input, Import>
    ): Invocable.Provider<Input, Import, Unit, Unit> = creating(
        configuration = configuration,
        importAdapter = importAdapter,
        exportAdapter = UnitExportAdapter
    )

    override fun creating(
        configuration: FunctionConfiguration<Unit, Unit>
    ): Invocable.Provider<Unit, Unit, Unit, Unit> = creating(
        configuration = configuration,
        importAdapter = UnitImportAdapter,
        exportAdapter = UnitExportAdapter
    )
}