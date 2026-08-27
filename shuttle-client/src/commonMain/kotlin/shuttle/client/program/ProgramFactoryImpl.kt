package shuttle.client.program

import shuttle.client.external.Exporter
import shuttle.client.external.UnitExporter
import shuttle.client.function.FunctionContainer
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.Invoker
import shuttle.client.compiler.references.Reference
import shuttle.closeable.AtomicCloseableScope
import kotlin.properties.ReadOnlyProperty

internal class ProgramFactoryImpl<Functions: FunctionContainer>(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker,
    private val functions: Functions
) : ProgramFactory<Functions>,
    AtomicCloseableScope() {

    override fun <Imports : Any, Exports : Any> creating(
        build: ProgramBuilder<Functions, Imports>.(imports: Reference<Imports>) -> Exporter<Exports>
    ): ReadOnlyProperty<Any?, Invocable<Imports, Exports>> = notClosed {
        ProgramProperty(
            idGenerator = idGenerator,
            invoker = invoker,
            functions = functions,
            build = build
        )
    }

    override fun <Exports : Any> creating(
        build: ProgramBuilder<Functions, Unit>.() -> Exporter<Exports>
    ): ReadOnlyProperty<Any?, Invocable<Unit, Exports>> = creating<Unit, Exports> {
        build()
    }

    override fun <Imports : Any> creating(
        build: ProgramBuilder<Functions, Imports>.(imports: Reference<Imports>) -> Unit
    ): ReadOnlyProperty<Any?, Invocable<Imports, Unit>> = creating<Imports, Unit> { imports ->
        build(imports)
        UnitExporter
    }

    override fun creating(
        build: ProgramBuilder<Functions, Unit>.() -> Unit
    ): ReadOnlyProperty<Any?, Invocable<Unit, Unit>> = creating<Unit, Unit> {
        build()
        UnitExporter
    }
}