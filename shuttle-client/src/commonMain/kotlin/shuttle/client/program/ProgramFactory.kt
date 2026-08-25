package shuttle.client.program

import shuttle.client.external.UnitExportFactory
import shuttle.client.invocable.Invocable
import kotlin.properties.ReadOnlyProperty

public sealed interface ProgramFactory<Functions> {

    public fun <Imports : Any, Exports : Any> creating(
        exportFactory: () -> Exports,
        build: ProgramBuilder<Functions, Imports, Exports>.() -> Unit
    ): ReadOnlyProperty<Any?, Invocable<Imports, Exports>>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

public fun <Functions, Imports : Any> ProgramFactory<Functions>.creating(
    build: ProgramBuilder<Functions, Imports, Unit>.() -> Unit
): ReadOnlyProperty<Any?, Invocable<Imports, Unit>> = creating(
    exportFactory = UnitExportFactory,
    build = build
)

public fun <Functions, Exports : Any> ProgramFactory<Functions>.creating(
    exportFactory: () -> Exports,
    build: ProgramBuilder<Functions, Unit, Exports>.() -> Unit
): ReadOnlyProperty<Any?, Invocable<Unit, Exports>> = creating(
    exportFactory = exportFactory,
    build = build
)

public fun <Functions> ProgramFactory<Functions>.creating(
    build: ProgramBuilder<Functions, Unit, Unit>.() -> Unit
): ReadOnlyProperty<Any?, Invocable<Unit, Unit>> = creating(
    exportFactory = UnitExportFactory,
    build = build
)