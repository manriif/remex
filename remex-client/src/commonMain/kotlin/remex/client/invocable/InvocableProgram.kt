package remex.client.invocable

import remex.adapter.Adapter
import remex.client.compiler.SourceFrame
import remex.client.compiler.block.Block
import remex.client.compiler.variable.LocalVariable
import remex.client.dsl.BlockScope
import remex.client.dsl.SourceCall

internal class InvocableProgram<Environment, Input, Import, Export : Any, Output>(
    invoker: Invoker,
    name: String,
    private val environment: Environment,
    inputAdapter: Adapter<Input, Import>,
    outputAdapter: Adapter<Output, Export>,
    private val build: context(Environment) BlockScope<Export>.(Import) -> Export
) : InvocableImpl<Input, Import, Export, Output>(
    invoker = invoker,
    name = name,
    inputAdapter = inputAdapter,
    outputAdapter = outputAdapter
) {

    override fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: List<LocalVariable<*>>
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