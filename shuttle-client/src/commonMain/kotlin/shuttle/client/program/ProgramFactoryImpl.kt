package shuttle.client.program

import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ImportAdapter
import shuttle.client.adapter.UnitExportAdapter
import shuttle.client.adapter.UnitImportAdapter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableProgram
import shuttle.client.invocable.Invoker
import shuttle.client.invocable.invocableProvider
import shuttle.closeable.AtomicCloseableScope

internal class ProgramFactoryImpl<Environment>(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker,
    private val environment: Environment
) : ProgramFactory<Environment>,
    AtomicCloseableScope() {

    override fun <
            Input : Any,
            Import : Any,
            Export : Any,
            Output : Any> creating(
        importAdapter: ImportAdapter<Input, Import>,
        exportAdapter: ExportAdapter<Export, Output>,
        build: ProgramBuilder<Export, Environment>.(Import) -> Nothing
    ): Invocable.Provider<Input, Import, Export, Output> = notClosed({ "Factory is closed" }) {
        invocableProvider { name ->
            InvocableProgram(
                invoker = invoker,
                idGenerator = idGenerator,
                name = name,
                environment = environment,
                importAdapter = importAdapter,
                exportAdapter = exportAdapter,
                build = build
            )
        }
    }

    override fun <Export : Any, Output : Any> creating(
        exportAdapter: ExportAdapter<Export, Output>,
        build: ProgramBuilder<Export, Environment>.() -> Nothing
    ): Invocable.Provider<Unit, Unit, Export, Output> = creating(
        importAdapter = UnitImportAdapter,
        exportAdapter = exportAdapter,
        build = { build() }
    )

    override fun <Input : Any, Import : Any> creating(
        importAdapter: ImportAdapter<Input, Import>,
        build: ProgramBuilder<Unit, Environment>.(Import) -> Unit
    ): Invocable.Provider<Input, Import, Unit, Unit> = creating(
        importAdapter = importAdapter,
        exportAdapter = UnitExportAdapter,
        build = { import ->
            build(import)
            Return(Unit)
        }
    )

    override fun creating(
        build: ProgramBuilder<Unit, Environment>.() -> Unit
    ): Invocable.Provider<Unit, Unit, Unit, Unit> = creating(
        importAdapter = UnitImportAdapter,
        exportAdapter = UnitExportAdapter,
        build = {
            build()
            Return(Unit)
        }
    )
}