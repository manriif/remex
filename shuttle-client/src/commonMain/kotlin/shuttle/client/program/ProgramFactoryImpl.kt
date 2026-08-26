package shuttle.client.program

import shuttle.client.invocable.Invocable
import shuttle.client.invocable.Invoker
import shuttle.closeable.AtomicCloseableScope
import kotlin.properties.ReadOnlyProperty

internal class ProgramFactoryImpl<Functions>(
    private val idGenerator: ProgramIdentifierGenerator,
    private val invoker: Invoker,
    private val functions: Functions
) : ProgramFactory<Functions>,
    AtomicCloseableScope() {

    override fun <Imports : Any, Exports : Any> creating(
        exportFactory: () -> Exports,
        build: ProgramBuilder<Functions, Imports, Exports>.() -> Unit
    ): ReadOnlyProperty<Any?, Invocable<Imports, Exports>> = notClosed {
        ProgramProperty(
            idGenerator = idGenerator,
            invoker = invoker,
            functions = functions,
            exportFactory = exportFactory,
            build = build
        )
    }
}