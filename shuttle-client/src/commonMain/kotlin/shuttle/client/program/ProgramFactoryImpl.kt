package shuttle.client.program

import shuttle.client.invocable.Invoker
import shuttle.client.reference.ExportMapper
import shuttle.client.reference.ImportMapper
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

    override fun <Import : Any, Input : Any, Output : Any, Export : Any> creating(
        importMapper: ProgramImportMapper<Import, Input>,
        exportMapper: ProgramExportMapper<Export, Output>,
        exportFactory: () -> Export,
        build: ProgramBuilder<Functions, Import, Input, Output, Export>.() -> Unit
    ): ReadOnlyProperty<Any?, Program<Import, Input, Output, Export>> = notClosed {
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

internal val UnitProgramImportMapper = ImportMapper<Unit, Unit, ProgramImportMapperScope<Unit>> {}
internal val UnitProgramExportMapper = ExportMapper<Unit, Unit, ProgramExportMapperScope<Unit>> {}
internal val UnitProgramExportFactory = {}