package shuttle.client.invocable

import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ImportAdapter
import shuttle.client.compiler.block.AbortBlockInterruption
import shuttle.client.compiler.block.Block
import shuttle.client.dsl.BlockScope
import shuttle.client.field.ExportField
import shuttle.client.program.ProgramBuilder
import shuttle.client.program.ProgramIdentifierGenerator

internal class InvocableProgram<Environment, Input, Import, Export : Any, Output>(
    invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    name: String,
    private val environment: Environment,
    importAdapter: ImportAdapter<Input, Import>,
    exportAdapter: ExportAdapter<Export, Output>,
    private val build: ProgramBuilder<Export, Environment>.(Import) -> Nothing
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
                build(ProgramBuilderImpl(this), import)
            } catch (abort: AbortBlockInterruption) {
                throw IllegalStateException(
                    message = "Program $name (from ${block.name}) must ends with a Return",
                    cause = abort
                )
            }
        }
    }

    internal inner class ProgramBuilderImpl(scope: BlockScope<Export>) :
        ProgramBuilder<Export, Environment>,
        BlockScope<Export> by scope {

        override val environment: Environment
            get() = this@InvocableProgram.environment
    }
}