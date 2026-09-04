package shuttle.client.program

import shuttle.client.exports.Exporter
import shuttle.client.exports.UnitExporter
import shuttle.client.imports.Importer
import shuttle.client.imports.UnitImporter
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
        importer: Importer<Input, Import>,
        exporter: Exporter<Export, Output>,
        build: ProgramBuilder<Api>.(Import) -> Export
    ): Invocable.Property<Input, Output> = notClosed({ "Factory is closed" }) {
        ProgramProperty(
            idGenerator = idGenerator,
            invoker = invoker,
            api = api,
            importer = importer,
            exporter = exporter,
            build = build
        )
    }

    override fun <Export : Any, Output : Any> creating(
        exporter: Exporter<Export, Output>,
        build: ProgramBuilder<Api>.() -> Export
    ): Invocable.Property<Unit, Output> = creating(
        importer = UnitImporter,
        exporter = exporter,
        build = { build() }
    )

    override fun <Input : Any, Import : Any> creating(
        importer: Importer<Input, Import>,
        build: ProgramBuilder<Api>.(Import) -> Unit
    ): Invocable.Property<Input, Unit> = creating(
        importer = importer,
        exporter = UnitExporter,
        build = build
    )

    override fun creating(build: ProgramBuilder<Api>.() -> Unit) = creating(
        importer = UnitImporter,
        exporter = UnitExporter,
        build = { build() }
    )
}