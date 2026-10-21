package shuttle.client.program

import shuttle.adapter.ExportAdapter
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.invocable.Invocable

public interface ProgramFactory<Environment> {

    public fun <Input, Import : Any, Export : Any, Output> creating(
        importAdapter: ReferenceImportAdapter<Input, Import>,
        exportAdapter: ExportAdapter<Export, Output>,
        build: context(Environment) ProgramBuilder<Export, Environment>.(Import) -> Nothing
    ): Invocable.Provider<Input, Import, Export, Output>

    public fun <Export : Any, Output> creating(
        exportAdapter: ExportAdapter<Export, Output>,
        build: context(Environment) ProgramBuilder<Export, Environment>.() -> Nothing
    ): Invocable.Provider<Unit, Unit, Export, Output>

    public fun <Input, Import : Any> creating(
        importAdapter: ReferenceImportAdapter<Input, Import>,
        build: context(Environment) ProgramBuilder<Unit, Environment>.(Import) -> Unit
    ): Invocable.Provider<Input, Import, Unit, Unit>

    public fun creating(
        build: context(Environment) ProgramBuilder<Unit, Environment>.() -> Unit
    ): Invocable.Provider<Unit, Unit, Unit, Unit>
}