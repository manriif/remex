package shuttle.client.program

import shuttle.client.compiler.references.Reference.Root
import shuttle.client.export.ExportMapper
import shuttle.client.function.FunctionContainer
import shuttle.client.invocable.Invoker
import shuttle.client.invocable.UnitExportMapper
import shuttle.closeable.AtomicCloseableScope

internal class ProgramFactoryImpl<Functions : FunctionContainer>(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker,
    private val functions: Functions
) : ProgramFactory<Functions>,
    AtomicCloseableScope() {

    override fun <Imports : Any, Exports : Any, Output : Any> creating(
        mapper: ExportMapper<Exports, Output>,
        build: ProgramBuilder<Functions, Imports>.(Root<Imports>) -> Exports
    ) = notClosed({ "Factory is closed" }) {
        ProgramProperty(
            idGenerator = idGenerator,
            invoker = invoker,
            functions = functions,
            mapper = mapper,
            build = build
        )
    }

    override fun <Exports : Any, Output : Any> creating(
        mapper: ExportMapper<Exports, Output>,
        build: ProgramBuilder<Functions, Unit>.() -> Exports
    ) = creating<Unit, Exports, Output>(
        mapper = mapper,
        build = { build() }
    )

    override fun <Imports : Any> creating(
        build: ProgramBuilder<Functions, Imports>.(Root<Imports>) -> Unit
    ) = creating(
        mapper = UnitExportMapper,
        build = build
    )

    override fun creating(
        build: ProgramBuilder<Functions, Unit>.() -> Unit
    ) = creating<Unit, Unit, Unit>(
        mapper = UnitExportMapper,
        build = { build() }
    )
}