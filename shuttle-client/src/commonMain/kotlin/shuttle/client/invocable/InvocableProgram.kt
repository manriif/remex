package shuttle.client.invocable

import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ImportAdapter
import shuttle.client.compiler.block.AbortBlockInterruption
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.dsl.BlockScope
import shuttle.client.program.ProgramBuilder
import shuttle.client.program.ProgramIdentifierGenerator

internal class InvocableProgram<Api, Input, Import, Export : Any, Output>(
    invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    name: String,
    private val api: Api,
    importAdapter: ImportAdapter<Input, Import>,
    exportAdapter: ExportAdapter<Export, Output>,
    private val build: ProgramBuilder<Export, Api>.(Import) -> Nothing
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
        exports: Collection<LocalVariable<*>>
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
        ProgramBuilder<Export, Api>,
        BlockScope<Export> by scope {

        override val api: Api
            get() = this@InvocableProgram.api
    }
}