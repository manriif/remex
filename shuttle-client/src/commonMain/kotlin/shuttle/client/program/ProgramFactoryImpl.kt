package shuttle.client.program

import shuttle.client.compiler.references.Reference.Root
import shuttle.client.function.FunctionContainer
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.Invoker
import shuttle.closeable.AtomicCloseableScope
import kotlin.properties.ReadOnlyProperty

internal class ProgramFactoryImpl<Functions : FunctionContainer>(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker,
    private val functions: Functions
) : ProgramFactory<Functions>,
    AtomicCloseableScope() {

    override fun <Imports : Any, Exports : Any> creating(
        build: ProgramBuilder.Exporting<Functions, Imports, Exports>.(
            Root<Imports>
        ) -> ProgramExport<Exports>
    ): ReadOnlyProperty<Any?, Invocable<Imports, Exports>> = notClosed {
        ProgramProperty(
            idGenerator = idGenerator,
            invoker = invoker,
            functions = functions,
            build = build
        )
    }

    override fun <Exports : Any> creating(
        build: ProgramBuilder.Exporting<Functions, Unit, Exports>.() -> ProgramExport<Exports>
    ): ReadOnlyProperty<Any?, Invocable<Unit, Exports>> = creating<Unit, Exports> {
        build()
    }

    override fun <Imports : Any> creating(
        build: ProgramBuilder<Functions, Imports>.(imports: Root<Imports>) -> Unit
    ): ReadOnlyProperty<Any?, Invocable<Imports, Unit>> = creating<Imports, Unit> { imports ->
        build(imports)
        UnitProgramExport
    }

    override fun creating(
        build: ProgramBuilder<Functions, Unit>.() -> Unit
    ): ReadOnlyProperty<Any?, Invocable<Unit, Unit>> = creating<Unit, Unit> {
        build()
        UnitProgramExport
    }
}