package shuttle.client.program

import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ImportAdapter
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
        build: ProgramBuilder<Export, Api>.(Import) -> Nothing
    ): Invocable.Provider<Input, Import, Export, Output>

    public fun <Export : Any, Output : Any> creating(
        exportAdapter: ExportAdapter<Export, Output>,
        build: ProgramBuilder<Export, Api>.() -> Nothing
    ): Invocable.Provider<Unit, Unit, Export, Output>

    public fun <Input : Any, Import : Any> creating(
        importAdapter: ImportAdapter<Input, Import>,
        build: ProgramBuilder<Unit, Api>.(Import) -> Unit
    ): Invocable.Provider<Input, Import, Unit, Unit>

    public fun creating(
        build: ProgramBuilder<Unit, Api>.() -> Unit
    ): Invocable.Provider<Unit, Unit, Unit, Unit>
}