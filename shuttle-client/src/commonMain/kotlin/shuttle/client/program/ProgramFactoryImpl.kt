package shuttle.client.program

import shuttle.client.invocable.Invocable
import shuttle.client.invocable.Invoker
import shuttle.closeable.AtomicCloseableScope
import shuttle.getAndIncrementChecking
import kotlin.concurrent.atomics.AtomicInt
import kotlin.properties.ReadOnlyProperty

internal class ProgramFactoryImpl<Functions>(
    private val invoker: Invoker,
    private val functions: Functions
) : ProgramFactory<Functions>,
    AtomicCloseableScope() {

    private val nextProgramIdentifier = AtomicInt(Short.MIN_VALUE.toInt())

    override fun <Imports : Any, Exports : Any> creating(
        exportFactory: () -> Exports,
        build: ProgramBuilder<Functions, Imports, Exports>.() -> Unit
    ): ReadOnlyProperty<Any?, Invocable<Imports, Exports>> = notClosed {
        ProgramProperty(
            identifier = nextProgramIdentifier.getAndIncrementChecking(Short.MAX_VALUE) {
                "Reached the maximum number of programs that can be created"
            },
            invoker = invoker,
            functions = functions,
            exportFactory = exportFactory,
            build = build
        )
    }
}