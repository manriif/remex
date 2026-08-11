package shuttle.client.program

import shuttle.client.invocable.UnitExportFactory
import kotlin.properties.ReadOnlyProperty

public sealed interface ProgramFactory<Functions> {

    public fun <Imports : Any, Exports : Any> creating(
        exportFactory: () -> Exports,
        build: ProgramBuilder<Functions, Imports, Exports>.() -> Unit
    ): ReadOnlyProperty<Any?, Program<Imports, Exports>>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

public fun <Functions, Imports : Any> ProgramFactory<Functions>.creating(
    build: ProgramBuilder<Functions, Imports, Unit>.() -> Unit
): ReadOnlyProperty<Any?, Program<Imports, Unit>> = creating(
    exportFactory = UnitExportFactory,
    build = build
)

public fun <Functions, Exports : Any> ProgramFactory<Functions>.creating(
    exportFactory: () -> Exports,
    build: ProgramBuilder<Functions, Unit, Exports>.() -> Unit
): ReadOnlyProperty<Any?, Program<Unit, Exports>> = creating(
    exportFactory = exportFactory,
    build = build
)

public fun <Functions> ProgramFactory<Functions>.creating(
    build: ProgramBuilder<Functions, Unit, Unit>.() -> Unit
): ReadOnlyProperty<Any?, Program<Unit, Unit>> = creating(
    exportFactory = UnitExportFactory,
    build = build
)