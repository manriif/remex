package shuttle.client.program

import kotlin.properties.ReadOnlyProperty

public sealed interface ProgramFactory<Functions> {

    public fun <Imports : Any, Inputs : Any, Outputs : Any, Exports : Any> creating(
        importMapper: ProgramImportMapper<Imports, Inputs>,
        exportMapper: ProgramExportMapper<Exports, Outputs>,
        exportFactory: () -> Exports,
        build: ProgramBuilder<Functions, Imports, Inputs, Outputs, Exports>.() -> Unit
    ): ReadOnlyProperty<Any?, Program<Imports, Inputs, Outputs, Exports>>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

public fun <Functions, Imports : Any, Inputs : Any> ProgramFactory<Functions>.creating(
    importMapper: ProgramImportMapper<Imports, Inputs>,
    build: ProgramBuilder<Functions, Imports, Inputs, Unit, Unit>.() -> Unit
): ReadOnlyProperty<Any?, Program.Consumer<Imports, Inputs>> = creating(
    importMapper = importMapper,
    exportMapper = UnitProgramExportMapper,
    exportFactory = UnitProgramExportFactory,
    build = build
)

public fun <Functions, Exports : Any, Outputs : Any> ProgramFactory<Functions>.creating(
    exportMapper: ProgramExportMapper<Exports, Outputs>,
    exportFactory: () -> Exports,
    build: ProgramBuilder<Functions, Unit, Unit, Outputs, Exports>.() -> Unit
): ReadOnlyProperty<Any?, Program.Supplier<Exports, Outputs>> = creating(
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