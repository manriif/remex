package shuttle.client.program

import shuttle.client.compiler.references.Reference.Root
import shuttle.client.invocable.Invocable
import kotlin.properties.ReadOnlyProperty

public interface ProgramFactory<Functions> {

    public fun <Imports : Any, Exports : Any> creating(
        build: ProgramBuilder.Exporting<Functions, Imports, Exports>.(
            imports: Root<Imports>
        ) -> ProgramExport<Exports>
    ): ReadOnlyProperty<Any?, Invocable<Imports, Exports>>

    public fun <Exports : Any> creating(
        build: ProgramBuilder.Exporting<Functions, Unit, Exports>.() -> ProgramExport<Exports>
    ): ReadOnlyProperty<Any?, Invocable<Unit, Exports>>

    public fun <Imports : Any> creating(
        build: ProgramBuilder<Functions, Imports>.(imports: Root<Imports>) -> Unit
    ): ReadOnlyProperty<Any?, Invocable<Imports, Unit>>

    public fun creating(
        build: ProgramBuilder<Functions, Unit>.() -> Unit
    ): ReadOnlyProperty<Any?, Invocable<Unit, Unit>>
}