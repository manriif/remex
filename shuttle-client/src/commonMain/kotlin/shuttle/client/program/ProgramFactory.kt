package shuttle.client.program

import shuttle.client.external.Instantiator
import shuttle.client.invocable.Invocable
import shuttle.client.compiler.references.Reference
import kotlin.properties.ReadOnlyProperty

public interface ProgramFactory<Functions> {

    public fun <Imports : Any, Exports : Any> creating(
        build: ProgramBuilder<Functions, Imports>.(imports: Reference<Imports>) -> Instantiator<Exports>
    ): ReadOnlyProperty<Any?, Invocable<Imports, Exports>>

    public fun <Exports : Any> creating(
        build: ProgramBuilder<Functions, Unit>.() -> Instantiator<Exports>
    ): ReadOnlyProperty<Any?, Invocable<Unit, Exports>>

    public fun <Imports : Any> creating(
        build: ProgramBuilder<Functions, Imports>.(imports: Reference<Imports>) -> Unit
    ): ReadOnlyProperty<Any?, Invocable<Imports, Unit>>

    public fun creating(
        build: ProgramBuilder<Functions, Unit>.() -> Unit
    ): ReadOnlyProperty<Any?, Invocable<Unit, Unit>>
}