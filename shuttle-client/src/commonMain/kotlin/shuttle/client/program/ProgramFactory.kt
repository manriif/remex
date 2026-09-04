package shuttle.client.program

import shuttle.client.exports.Exporter
import shuttle.client.imports.Importer
import shuttle.client.invocable.Invocable

public interface ProgramFactory<Api> {

    public fun <
            Input : Any,
            Import : Any,
            Export : Any,
            Output : Any
            > creating(
        importer : Importer<Input, Import>,
        exporter: Exporter<Export, Output>,
        build: ProgramBuilder<Api>.(Import) -> Export
    ): Invocable.Property<Input, Output>

    public fun <Export : Any, Output : Any> creating(
        exporter: Exporter<Export, Output>,
        build: ProgramBuilder<Api>.() -> Export
    ): Invocable.Property<Unit, Output>

    public fun <Input : Any, Import : Any> creating(
        importer: Importer<Input, Import>,
        build: ProgramBuilder<Api>.(Import) -> Unit
    ): Invocable.Property<Input, Unit>

    public fun creating(build: ProgramBuilder<Api>.() -> Unit): Invocable.Property<Unit, Unit>
}