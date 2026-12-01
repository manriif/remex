package remex.client.program

import remex.adapter.ExportAdapter
import remex.client.adapter.ReferenceImportAdapter
import remex.client.dsl.BlockScope
import remex.client.invocable.Invocable

/**
 * A program body gives its output as its last expression, or returns it early with Return.
 */
public interface ProgramFactory<Environment> {

    /**
     * Creates a program from [build], as the delegate of a `val`, like `val report by
     * client.programs.creating { }`.
     */
    public fun <Input, Import : Any, Export : Any, Output> creating(
        importAdapter: ReferenceImportAdapter<Input, Import>,
        exportAdapter: ExportAdapter<Export, Output>,
        build: context(Environment) BlockScope<Export>.(Import) -> Export
    ): Invocable.Provider<Input, Import, Export, Output>

    /**
     * Creates a program from [build], as the delegate of a `val`, like `val report by
     * client.programs.creating { }`.
     */
    public fun <Export : Any, Output> creating(
        exportAdapter: ExportAdapter<Export, Output>,
        build: context(Environment) BlockScope<Export>.() -> Export
    ): Invocable.Provider<Unit, Unit, Export, Output>

    /**
     * Creates a program from [build], as the delegate of a `val`, like `val report by
     * client.programs.creating { }`.
     */
    public fun <Input, Import : Any> creating(
        importAdapter: ReferenceImportAdapter<Input, Import>,
        build: context(Environment) BlockScope<Unit>.(Import) -> Unit
    ): Invocable.Provider<Input, Import, Unit, Unit>

    /**
     * Creates a program from [build], as the delegate of a `val`, like `val report by
     * client.programs.creating { }`.
     */
    public fun creating(
        build: context(Environment) BlockScope<Unit>.() -> Unit
    ): Invocable.Provider<Unit, Unit, Unit, Unit>
}