package shuttle.client.invocable

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.RootCompilation
import shuttle.client.compiler.instructions.CallInstructionResolver
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.variables.ExportedVariable
import shuttle.client.compiler.variables.ImportedVariable
import shuttle.client.compiler.variables.Variable
import shuttle.client.compiler.variables.VariableBase
import shuttle.client.export.ExportMapper
import shuttle.client.export.Exporter
import shuttle.client.export.ExporterScope
import shuttle.client.export.PushMap
import shuttle.client.export.Pusher
import shuttle.client.import.ProducingImporterScope
import shuttle.client.import.Importer
import shuttle.client.import.PullMap
import shuttle.client.import.Puller
import shuttle.client.program.ProgramBuilder
import shuttle.client.program.ProgramBuilderImpl
import shuttle.client.program.ProgramIdentifierGenerator

internal sealed class InvocableImpl<Input, Import, Export, Output>(
    private val invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    val name: String,
    protected val importer: Importer<Input, Import>,
    exporter: Exporter<Export, Output>
) : Invocable<Input, Output> {

    private val program = lazy {
        RootCompilation(name).use { compilation ->
            val pullers = mutableMapOf<ImportedVariable<*>, Puller<Input, *>>()
            val pushers = mutableMapOf<ExportedVariable<*>, Pusher<*>>()
            val pullMap = PullMap(pullers)
            val pushMap = PushMap(pushers)
            val export = contribute(compilation, ProducingImporterScope(pullMap))

            compilation.compile(
                identifier = idGenerator.generate(),
                name = name,
                debug = invoker.debug,
                export = export,
                exporter = exporter,
                pullMap = pullers.toMap(),
                pushMap = pushers.toMap()
            )
        }
    }

    abstract fun contribute(
        compilation: Compilation,
        importerScope: Importer.Scope<Input>
    ): Export

    override fun invoke(input: Input): Invocation<Output> = invoker.execute(program, input)

    override fun toString(): String = program.toString()

    ///////////////////////////////////////////////////////////////////////////
    // Function variant
    ///////////////////////////////////////////////////////////////////////////

    class OfFunction<Imports, Exports, Output>(
        invoker: Invoker,
        idGenerator: ProgramIdentifierGenerator,
        name: String,
        private val identifier: Short,
        private val importer: Importer<Imports>,
        private val exporter: Exporter<Exports>,
        mapper: ExportMapper<Exports, Output>
    ) : InvocableImpl<Imports, Exports, Output>(invoker, idGenerator, name, mapper) {

        override fun contribute(
            compilation: Compilation<Imports>,
            reference: ResolvableReference<Imports, Imports>
        ): Exports {
            val block = compilation.currentBlock

            val inputs: List<VariableBase.Loadable<*, *>> = when (reference) {
                is Variable.Loadable -> listOf(reference)

                is RootReference -> buildList {
                    ProducingImporterScope(
                        compilation = compilation,
                        mapper = reference.mapper,
                        variables = this,
                    ).use { scope ->
                        importer.run { scope.import() }
                    }
                }

                is VariableGroup -> reference.variables
                UnitResolvable -> emptyList()
            }

            val outputs = mutableListOf<VariableBase.Exported<*, *>>()

            val exports = ExporterScope<Imports, Exports>(
                compilation = compilation,
                variables = outputs
            ).use { scope ->
                exporter.run { scope.export() }
            }

            forEachVariable(inputs) { variable ->
                block.addInstruction(VariableInstructionResolver.Load(variable))
            }

            block.addInstruction(CallInstructionResolver.Function(identifier, false)) // TODO

            forEachVariable(outputs) { variable ->
                block.addInstruction(VariableInstructionResolver.Store(variable))

                if (variable is ExportedVariable) {
                    block.addInstruction(VariableInstructionResolver.Push(variable))
                }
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
        importer: Importer<Input, Import>,
        exporter: Exporter<Export, Output>,
        private val build: ProgramBuilder<Api>.(Import) -> Export
    ) : InvocableImpl<Input, Import, Export, Output>(
        invoker = invoker,
        idGenerator = idGenerator,
        name = name,
        importer = importer,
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

        private fun <V : VariableBase<*>> forEachVariable(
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