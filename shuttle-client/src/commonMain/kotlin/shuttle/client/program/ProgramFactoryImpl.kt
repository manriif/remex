package shuttle.client.program

import shuttle.client.exports.ExportAdapter
import shuttle.client.exports.UnitExportAdapter
import shuttle.client.imports.ImportAdapter
import shuttle.client.imports.UnitImportAdapter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.Invoker
import shuttle.client.proxy.ProxyApi
import shuttle.closeable.AtomicCloseableScope

internal class ProgramFactoryImpl<Api : ProxyApi>(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker,
    private val api: Api
) : ProgramFactory<Api>,
    AtomicCloseableScope() {

    override fun <
            Input : Any,
            Import : Any,
            Export : Any,
            Output : Any> creating(
        importAdapter: ImportAdapter<Input, Import>,
        exportAdapter: ExportAdapter<Export, Output>,
        build: ProgramBuilder<Api>.(Import) -> Export
    ): Invocable.Property<Input, Import, Export, Output> = notClosed({ "Factory is closed" }) {
        ProgramProperty(
            idGenerator = idGenerator,
            invoker = invoker,
            api = api,
            importAdapter = importAdapter,
            exportAdapter = exportAdapter,
            build = build
        )
    }

    override fun <Export : Any, Output : Any> creating(
        exportAdapter: ExportAdapter<Export, Output>,
        build: ProgramBuilder<Api>.() -> Export
    ): Invocable.Property<Unit, Unit, Export, Output> = creating(
        importAdapter = UnitImportAdapter,
        exportAdapter = exportAdapter,
        build = { build() }
    )

    override fun <Input : Any, Import : Any> creating(
        importAdapter: ImportAdapter<Input, Import>,
        build: ProgramBuilder<Api>.(Import) -> Unit
    ): Invocable.Property<Input, Import, Unit, Unit> = creating(
        importAdapter = importAdapter,
        exportAdapter = UnitExportAdapter,
        build = build
    )

    override fun creating(
        build: ProgramBuilder<Api>.() -> Unit
    ): Invocable.Property<Unit, Unit, Unit, Unit> = creating(
        importAdapter = UnitImportAdapter,
        exportAdapter = UnitExportAdapter,
        build = { build() }
    )
}