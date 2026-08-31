package shuttle.client.program

import shuttle.client.compiler.references.Reference.Root
import shuttle.client.export.ExportMapper
import shuttle.client.invocable.Invocable

public interface ProgramFactory<Functions> {

    public fun <Imports : Any, Exports : Any, Output: Any> creating(
        mapper: ExportMapper<Exports, Output>,
        build: ProgramBuilder<Functions, Imports>.(ref: Root<Imports>) -> Exports
    ): Invocable.Property<Imports, Output>

    public fun <Exports : Any, Output: Any> creating(
        mapper: ExportMapper<Exports, Output>,
        build: ProgramBuilder<Functions, Unit>.() -> Exports
    ):  Invocable.Property<Unit, Output>

    public fun <Imports : Any> creating(
        build: ProgramBuilder<Functions, Imports>.(ref: Root<Imports>) -> Unit
    ): Invocable.Property<Imports, Unit>

    public fun creating(
        build: ProgramBuilder<Functions, Unit>.() -> Unit
    ): Invocable.Property<Unit, Unit>
}