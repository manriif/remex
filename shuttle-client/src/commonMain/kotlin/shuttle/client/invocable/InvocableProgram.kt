package shuttle.client.invocable

import shuttle.client.compiler.block.Block
import shuttle.client.dsl.BlockScope
import shuttle.client.compiler.block.ReturnBlockInterruption
import shuttle.client.compiler.variable.UninitializedVariable
import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ImportAdapter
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
        exports: Collection<UninitializedVariable<*>>
    ) {
        try {
            block.scoped {
                build(ProgramBuilderImpl(this), import)
            }
        } catch (exception: ReturnBlockInterruption) {
            exception.emit(block)
        } catch (cause: Exception) {
            throw IllegalStateException(
                message = "Invocable $name (from ${block.name}) did not returned a value",
                cause = cause
            )
        }
    }

    internal inner class ProgramBuilderImpl(scope: BlockScope<Export>) :
        ProgramBuilder<Export, Api>,
        BlockScope<Export> by scope {

        override val api: Api
            get() = this@InvocableProgram.api
    }
}