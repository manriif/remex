package shuttle.client.program

import shuttle.client.exports.ExportMapper
import shuttle.client.imports.ImportMapper
import shuttle.client.invocable.Invocable

public interface ProgramFactory<Api> {

    public fun <
            Input : Any,
            Import : Any,
            Export : Any,
            Output : Any
            > creating(
        importMapper: ImportMapper<Input, Import>,
        exportMapper: ExportMapper<Export, Output>,
        build: ProgramBuilder<Api>.(Import) -> Export
    ): Invocable.Property<Input, Output>

    public fun <Export : Any, Output : Any> creating(
        exportMapper: ExportMapper<Export, Output>,
        build: ProgramBuilder<Api>.() -> Export
    ): Invocable.Property<Unit, Output>

    public fun <Input : Any, Import : Any> creating(
        importMapper: ImportMapper<Input, Import>,
        build: ProgramBuilder<Api>.(Import) -> Unit
    ): Invocable.Property<Input, Unit>

    public fun creating(build: ProgramBuilder<Api>.() -> Unit): Invocable.Property<Unit, Unit>
}