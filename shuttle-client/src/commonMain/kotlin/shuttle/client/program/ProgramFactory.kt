package shuttle.client.program

import shuttle.adapter.ExportAdapter
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.dsl.BlockScope
import shuttle.client.invocable.Invocable

// A program body gives its output as its last expression, or returns it early with Return.
public interface ProgramFactory<Environment> {

    public fun <Input, Import : Any, Export : Any, Output> creating(
        importAdapter: ReferenceImportAdapter<Input, Import>,
        exportAdapter: ExportAdapter<Export, Output>,
        build: context(Environment) BlockScope<Export>.(Import) -> Export
    ): Invocable.Provider<Input, Import, Export, Output>

    public fun <Export : Any, Output> creating(
        exportAdapter: ExportAdapter<Export, Output>,
        build: context(Environment) BlockScope<Export>.() -> Export
    ): Invocable.Provider<Unit, Unit, Export, Output>

    public fun <Input, Import : Any> creating(
        importAdapter: ReferenceImportAdapter<Input, Import>,
        build: context(Environment) BlockScope<Unit>.(Import) -> Unit
    ): Invocable.Provider<Input, Import, Unit, Unit>

    public fun creating(
        build: context(Environment) BlockScope<Unit>.() -> Unit
    ): Invocable.Provider<Unit, Unit, Unit, Unit>
}