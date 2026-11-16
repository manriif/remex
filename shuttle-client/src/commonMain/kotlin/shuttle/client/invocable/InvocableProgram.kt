package shuttle.client.invocable

import shuttle.adapter.ExportAdapter
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.compiler.SourceFrame
import shuttle.client.compiler.block.Block
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.SourceCall
import shuttle.client.field.ExportField

internal class InvocableProgram<Environment, Input, Import, Export : Any, Output>(
    invoker: Invoker,
    name: String,
    private val environment: Environment,
    importAdapter: ReferenceImportAdapter<Input, Import>,
    exportAdapter: ExportAdapter<Export, Output>,
    private val build: context(Environment) BlockScope<Export>.(Import) -> Export
) : InvocableImpl<Input, Import, Export, Output>(
    invoker = invoker,
    name = name,
    importAdapter = importAdapter,
    exportAdapter = exportAdapter
) {

    override fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: List<ExportField<*>>
    ) {
        val caller = block.frame

        // The body is a frame of its own, called from the statement invoking the program when it
        // runs inside another one.
        block.frame = SourceFrame(SourceCall(name, task = false), null, caller)
        // The body gives its output, or returns it early. Both go through Return.
        block.scoped { Return(build(environment, this, import)) }
        block.frame = caller
    }
}