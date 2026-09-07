package shuttle.client.program

import shuttle.client.exports.ExportMapper
import shuttle.client.exports.UnitExportMapper
import shuttle.client.imports.ImportMapper
import shuttle.client.imports.UnitImportMapper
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
        importMapper: ImportMapper<Input, Import>,
        exportMapper: ExportMapper<Export, Output>,
        build: ProgramBuilder<Api>.(Import) -> Export
    ): Invocable.Property<Input, Output> = notClosed({ "Factory is closed" }) {
        ProgramProperty(
            idGenerator = idGenerator,
            invoker = invoker,
            api = api,
            importMapper = importMapper,
            exportMapper = exportMapper,
            build = build
        )
    }

    override fun <Export : Any, Output : Any> creating(
        exportMapper: ExportMapper<Export, Output>,
        build: ProgramBuilder<Api>.() -> Export
    ): Invocable.Property<Unit, Output> = creating(
        importMapper = UnitImportMapper,
        exportMapper = exportMapper,
        build = { build() }
    )

    override fun <Input : Any, Import : Any> creating(
        importMapper: ImportMapper<Input, Import>,
        build: ProgramBuilder<Api>.(Import) -> Unit
    ): Invocable.Property<Input, Unit> = creating(
        importMapper = importMapper,
        exportMapper = UnitExportMapper,
        build = build
    )

    override fun creating(build: ProgramBuilder<Api>.() -> Unit) = creating(
        importMapper = UnitImportMapper,
        exportMapper = UnitExportMapper,
        build = { build() }
    )
}