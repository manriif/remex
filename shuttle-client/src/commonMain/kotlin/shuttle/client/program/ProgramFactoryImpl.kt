package shuttle.client.program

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

    override fun <Imports : Any, Inputs : Any, Outputs : Any, Exports : Any> creating(
        importMapper: ProgramImportMapper<Imports, Inputs>,
        exportMapper: ProgramExportMapper<Exports, Outputs>,
        exportFactory: () -> Exports,
        build: ProgramBuilder<Functions, Imports, Inputs, Outputs, Exports>.() -> Unit
    ): ReadOnlyProperty<Any?, Program<Imports, Inputs, Outputs, Exports>> = notClosed {
        ProgramProperty(
            identifier = nextProgramIdentifier.getAndIncrementChecking(Short.MAX_VALUE) {
                "Reached the maximum number of programs that can be created"
            },
            invoker = invoker,
            functions = functions,
            importMapper = importMapper,
            exportMapper = exportMapper,
            exportFactory = exportFactory,
            build = build
        )
    }
}

///////////////////////////////////////////////////////////////////////////
// Unit
///////////////////////////////////////////////////////////////////////////

internal val UnitProgramImportMapper: ProgramImportMapper<Unit, Unit> = {}
internal val UnitProgramExportMapper: ProgramExportMapper<Unit, Unit> = {}
internal val UnitProgramExportFactory = {}