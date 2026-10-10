package shuttle.client.program

import shuttle.client.exports.ExportAdapter
import shuttle.client.imports.ImportAdapter
import shuttle.client.invocable.Invocable

public interface ProgramFactory<Api> {

    public fun <
            Input : Any,
            Import : Any,
            Export : Any,
            Output : Any
            > creating(
        importAdapter: ImportAdapter<Input, Import>,
        exportAdapter: ExportAdapter<Export, Output>,
        build: ProgramBuilder<Api>.(Import) -> Export
    ): Invocable.Property<Input, Import, Export, Output>

    public fun <Export : Any, Output : Any> creating(
        exportAdapter: ExportAdapter<Export, Output>,
        build: ProgramBuilder<Api>.() -> Export
    ): Invocable.Property<Unit, Unit, Export, Output>

    public fun <Input : Any, Import : Any> creating(
        importAdapter: ImportAdapter<Input, Import>,
        build: ProgramBuilder<Api>.(Import) -> Unit
    ): Invocable.Property<Input, Import, Unit, Unit>

    public fun creating(
        build: ProgramBuilder<Api>.() -> Unit
    ): Invocable.Property<Unit, Unit, Unit, Unit>
}