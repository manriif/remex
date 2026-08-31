package shuttle.client.invocable

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.CompilationImpl
import shuttle.client.compiler.instructions.CallInstructionResolver
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.ExportedVariable
import shuttle.client.compiler.references.MapperReference
import shuttle.client.compiler.references.Reference.Root
import shuttle.client.compiler.references.ResolvableReference
import shuttle.client.compiler.references.UnitResolvable
import shuttle.client.compiler.references.Variable
import shuttle.client.compiler.references.VariableGroup
import shuttle.client.export.ExportMapper
import shuttle.client.export.Exporter
import shuttle.client.export.ExporterScope
import shuttle.client.import.ImportMapper
import shuttle.client.import.Importer
import shuttle.client.import.ImporterScope
import shuttle.client.program.ProgramBuilder
import shuttle.client.program.ProgramBuilderImpl
import shuttle.client.program.ProgramIdentifierGenerator

internal sealed class InvocableImpl<Imports, Exports, Output>(
    private val invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    val name: String,
    mapper: ExportMapper<Exports, Output>
) : Invocable<Imports, Output> {

    private val program = lazy {
        CompilationImpl<Imports>(name).use { compilation ->
            compilation.compile(
                identifier = idGenerator.generate(),
                name = name,
                debug = invoker.debug,
                mapper = mapper,
                export = contribute(
                    compilation,
                    reference = MapperReference(ImportMapper.self())
                )
            )
        }
    }

    abstract fun contribute(
        compilation: Compilation<Imports>,
        reference: ResolvableReference<Imports, Imports>,
    ): Exports

    override fun invoke(imports: Imports): Invocation<Output> = invoker.execute(program, imports)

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

            val inputs: List<Variable.Loadable<*, *>> = when (reference) {
                is Variable.Loadable -> listOf(reference)

                is MapperReference -> buildList {
                    ImporterScope(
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

            val outputs = mutableListOf<Variable.Exported<*, *>>()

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

    class OfProgram<Functions, Imports, Exports, Output>(
        invoker: Invoker,
        idGenerator: ProgramIdentifierGenerator,
        name: String,
        private val functions: Functions,
        mapper: ExportMapper<Exports, Output>,
        private val build: ProgramBuilder<Functions, Imports>.(Root<Imports>) -> Exports
    ) : InvocableImpl<Imports, Exports, Output>(invoker, idGenerator, name, mapper) {

        override fun contribute(
            compilation: Compilation<Imports>,
            reference: ResolvableReference<Imports, Imports>
        ): Exports = ProgramBuilderImpl(
            functions = functions,
            compilation = compilation,
            reference = reference.toMapper()
        ).use { builder ->
            build(builder, reference)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val <I, O> Invocable<I, O>.impl: InvocableImpl<I, *, O>
            get() = when (this) {
                is InvocableImpl<I, *, O> -> this
            }

        private fun <V : Variable<*, *>> forEachVariable(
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