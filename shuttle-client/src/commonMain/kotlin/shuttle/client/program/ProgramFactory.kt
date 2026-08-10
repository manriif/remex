package shuttle.client.program

import kotlin.properties.ReadOnlyProperty

public sealed interface ProgramFactory<Functions> {

    public fun <Import : Any, Input : Any, Output : Any, Export : Any> creating(
        importMapper: ProgramImportMapper<Import, Input>,
        exportMapper: ProgramExportMapper<Export, Output>,
        exportFactory: () -> Export,
        build: ProgramBuilder<Functions, Import, Input, Output, Export>.() -> Unit
    ): ReadOnlyProperty<Any?, Program<Import, Input, Output, Export>>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

public fun <Functions, Import : Any, Input : Any> ProgramFactory<Functions>.creating(
    importMapper: ProgramImportMapper<Import, Input>,
    build: ProgramBuilder<Functions, Import, Input, Unit, Unit>.() -> Unit
): ReadOnlyProperty<Any?, Program.Consumer<Import, Input>> = creating(
    importMapper = importMapper,
    exportMapper = UnitProgramExportMapper,
    exportFactory = UnitProgramExportFactory,
    build = build
)

public fun <Functions, Export : Any, Output : Any> ProgramFactory<Functions>.creating(
    exportMapper: ProgramExportMapper<Export, Output>,
    exportFactory: () -> Export,
    build: ProgramBuilder<Functions, Unit, Unit, Output, Export>.() -> Unit
): ReadOnlyProperty<Any?, Program.Supplier<Export, Output>> = creating(
    importMapper = UnitProgramImportMapper,
    exportMapper = exportMapper,
    exportFactory = exportFactory,
    build = build
)

public fun <Functions> ProgramFactory<Functions>.creating(
    build: ProgramBuilder<Functions, Unit, Unit, Unit, Unit>.() -> Unit
): ReadOnlyProperty<Any?, Program.Void> = creating(
    importMapper = UnitProgramImportMapper,
    exportMapper = UnitProgramExportMapper,
    exportFactory = UnitProgramExportFactory,
    build = build
)