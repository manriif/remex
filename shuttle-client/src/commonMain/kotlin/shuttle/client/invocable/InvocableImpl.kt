package shuttle.client.invocable

import shuttle.bytecode.DebugSymbols
import shuttle.client.compiler.Compilation
import shuttle.client.compiler.RootCompilation
import shuttle.client.compiler.instructions.CallInstructionResolver
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.ExportedVariable
import shuttle.client.compiler.references.Variable
import shuttle.client.export.Export
import shuttle.client.export.Exporter
import shuttle.client.export.ExporterScope
import shuttle.client.export.PushMap
import shuttle.client.export.Pusher
import shuttle.client.function.FunctionExporter
import shuttle.client.function.FunctionImporter
import shuttle.client.import.Import
import shuttle.client.import.Importer
import shuttle.client.import.ProducingImporterScope
import shuttle.client.import.PullMap
import shuttle.client.import.Puller
import shuttle.client.program.Program
import shuttle.client.program.ProgramBuilder
import shuttle.client.program.ProgramBuilderImpl
import shuttle.client.program.ProgramIdentifierGenerator

internal sealed class InvocableImpl<Input, Import, Export, Output>(
    private val invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    val name: String,
    exporter: Exporter<Export, Output>
) : Invocable<Input, Output> {

    private val program = lazy {
        RootCompilation(name).use { compilation ->
            val pullers = mutableMapOf<Short, Puller<Input, *>>()
            val pushers = mutableMapOf<Short, Pusher<*>>()
            val pullMap = PullMap(compilation, pullers)
            val pushMap = PushMap(pushers)
            val scope = ProducingImporterScope(pullMap)
            val export = contribute(compilation, scope)
            val symbolCollector = if (!invoker.debug) null else DebugSymbols.collector()
            val binary = compilation.compile(symbolCollector)

            Program(
                identifier = idGenerator.generate(),
                name = name,
                export = export,
                exporter = exporter,
                pullers = pullers,
                pushers = pushers,
                symbols = symbolCollector?.build(),
                binary = binary
            )
        }
    }

    abstract fun contribute(
        compilation: Compilation,
        importerScope: Importer.Scope<Input>
    ): Export

    final override fun invoke(input: Input): Invocation<Output> = invoker.execute(program, input)

    final override fun toString(): String = program.value.toString()

    ///////////////////////////////////////////////////////////////////////////
    // Function variant
    ///////////////////////////////////////////////////////////////////////////

    class OfFunction<Input, Output>(
        invoker: Invoker,
        idGenerator: ProgramIdentifierGenerator,
        name: String,
        private val identifier: Short,
        private val importer: FunctionImporter<Input>,
        private val exporter: FunctionExporter<Output>
    ) : InvocableImpl<Input, List<Import<*>>, List<Export<*>>, Output>(
        invoker = invoker,
        idGenerator = idGenerator,
        name = name,
        exporter = exporter
    ) {

        override fun contribute(
            compilation: Compilation,
            importerScope: Importer.Scope<Input>
        ): List<Export<*>> {
            val block = compilation.currentBlock
            val imports = mutableListOf<Import<*>>()
            val exports = mutableListOf<Export<*>>()

            forEachVariable(imports) { variable ->
                block.addInstruction(VariableInstructionResolver.Load(variable))
            }

            block.addInstruction(CallInstructionResolver.Function(identifier, false)) // TODO

            forEachVariable(outputs) { variable ->
                block.addInstruction(VariableInstructionResolver.Store(variable))
            }

            return exports
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Program variant
    ///////////////////////////////////////////////////////////////////////////

    class OfProgram<Api, Input, Import, Export, Output>(
        invoker: Invoker,
        idGenerator: ProgramIdentifierGenerator,
        name: String,
        private val api: Api,
        private val importer: Importer<Input, Import>,
        exporter: Exporter<Export, Output>,
        private val build: ProgramBuilder<Api>.(Import) -> Export
    ) : InvocableImpl<Input, Import, Export, Output>(
        invoker = invoker,
        idGenerator = idGenerator,
        name = name,
        exporter = exporter
    ) {

        override fun contribute(
            compilation: Compilation,
            importerScope: Importer.Scope<Input>
        ): Export = ProgramBuilderImpl(compilation, api).use { builder ->
            build(builder, importer.run { importerScope.import() })
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val <I, O> Invocable<I, O>.impl: InvocableImpl<I, *, *, O>
            get() = when (this) {
                is InvocableImpl<I, *, *, O> -> this
            }

        private fun <V : Variable<*>> forEachVariable(
            variables: List<V>,
            block: (V) -> Unit
        ) {
            when (variables.size) {
                0 -> Unit
                1 -> block(variables.first())
                else -> variables.reversed().forEach(block)
            }
        }
    }
}