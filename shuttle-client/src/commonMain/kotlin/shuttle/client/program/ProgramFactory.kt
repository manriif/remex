package shuttle.client.program

import shuttle.client.adapter.ReferenceExportAdapter
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.invocable.Invocable

public interface ProgramFactory<Environment> {

    public fun <
            Input : Any,
            Import : Any,
            Export : Any,
            Output : Any
            > creating(
        importAdapter: ReferenceImportAdapter<Input, Import>,
        exportAdapter: ReferenceExportAdapter<Export, Output>,
        build: ProgramBuilder<Export, Environment>.(Import) -> Nothing
    ): Invocable.Provider<Input, Import, Export, Output>

    public fun <Export : Any, Output : Any> creating(
        exportAdapter: ReferenceExportAdapter<Export, Output>,
        build: ProgramBuilder<Export, Environment>.() -> Nothing
    ): Invocable.Provider<Unit, Unit, Export, Output>

    public fun <Input : Any, Import : Any> creating(
        importAdapter: ReferenceImportAdapter<Input, Import>,
        build: ProgramBuilder<Unit, Environment>.(Import) -> Unit
    ): Invocable.Provider<Input, Import, Unit, Unit>

    public fun creating(
        build: ProgramBuilder<Unit, Environment>.() -> Unit
    ): Invocable.Provider<Unit, Unit, Unit, Unit>
}