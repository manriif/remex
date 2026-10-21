package shuttle.client.invocable

import shuttle.adapter.ExportAdapter
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.compiler.block.AbortBlockInterruption
import shuttle.client.compiler.block.Block
import shuttle.client.dsl.BlockScope
import shuttle.client.field.ExportField
import shuttle.client.program.ProgramIdentifierGenerator

internal class InvocableProgram<Environment, Input, Import, Export : Any, Output>(
    invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    name: String,
    private val environment: Environment,
    importAdapter: ReferenceImportAdapter<Input, Import>,
    exportAdapter: ExportAdapter<Export, Output>,
    private val build: context(Environment) BlockScope<Export>.(Import) -> Nothing
) : InvocableImpl<Input, Import, Export, Output>(
    invoker = invoker,
    idGenerator = idGenerator,
    name = name,
    importAdapter = importAdapter,
    exportAdapter = exportAdapter
) {

    override fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: List<ExportField<*>>
    ) {
        block.scoped {
            try {
                build(environment, this, import)
            } catch (abort: AbortBlockInterruption) {
                throw IllegalStateException(
                    "Program $name (from ${block.name}) must ends with a Return",
                    abort
                )
            }
        }
    }
}