package shuttle.client.invocable

import shuttle.bytecode.DebugSymbols
import shuttle.client.compiler.Block
import shuttle.client.compiler.CompilationImpl
import shuttle.client.compiler.CompilationScope
import shuttle.client.compiler.CompilationScopeImpl
import shuttle.client.compiler.references.ImportResolvable
import shuttle.client.compiler.references.Reference.Root
import shuttle.client.compiler.references.UnitResolvable
import shuttle.client.compiler.references.VariableImpl
import shuttle.client.compiler.instruction.CallInstructionResolver
import shuttle.client.compiler.instruction.InstructionResolver
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.external.ExportDescriptor
import shuttle.client.external.Instantiator
import shuttle.client.external.ImportDescriptor
import shuttle.client.external.ImportDescriptorScope
import shuttle.client.program.Program
import shuttle.client.program.ProgramBuilder
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType

internal sealed class InvocableImpl<Imports, Exports>(
    private val invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    val name: String
) : Invocable<Imports, Exports> {

    private val program: Program<Imports, Exports> by lazy {
        CompilationImpl<Imports>(name).use { compilation ->
            compilation.toProgram(
                identifier = idGenerator.generate(),
                name = name,
                debug = invoker.debug,
                instantiator = CompilationScopeImpl(
                    compilation = compilation
                ).use { scope ->
                    contribute(
                        scope = scope,
                        reference = ImportResolvable(compilation, scope.resolver)
                    )
                }
            )
        }
    }

    abstract fun contribute(
        scope: CompilationScopeImpl<Imports>,
        reference: Root<Imports>
    ): Instantiator<Exports>

    override fun invoke(imports: Imports): Invocation<Exports> = invoker.execute(program, imports)

    override fun toString(): String = buildString {
        fun <T : Any> Iterator<T>.appendEach(
            getSymbol: DebugSymbols.(Int) -> String,
            block: (value: T) -> String
        ) {
            var index = 0

            forEach { value ->
                val symbol = program.symbols?.getSymbol(index)?.let { "@$it" }.orEmpty()
                appendLine("\t[${index++}]${symbol}: ${block(value)},")
            }
        }

        appendLine("Shuttle program\n")
        appendLine("Identifier: ${program.identifier}")
        appendLine("Name: ${program.name}")
        appendLine("Constants: [")

        program.binary.constants.iterator().appendEach(DebugSymbols::constant) { value ->
            "${value.dataType} = $value"
        }

        appendLine("]\nLocals: [")

        program.binary.locals.iterator().appendEach(DebugSymbols::local) { value ->
            "${value.dataType} = $value"
        }

        appendLine("]\nImports: [")

        program.binary.imports.iterator().appendEach(DebugSymbols::import) { value ->
            "${ValueType.from(value)}"
        }

        appendLine("]\nInstructions")

        program.binary.code.instructions().forEachIndexed { index, instruction ->
            appendLine("[$index]: $instruction")
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Variants
    ///////////////////////////////////////////////////////////////////////////

    class OfFunction<Imports, Exports>(
        invoker: Invoker,
        idGenerator: ProgramIdentifierGenerator,
        name: String,
        private val identifier: Short,
        private val importDescriptor: ImportDescriptor<Imports>,
        private val exportDescriptor: ExportDescriptor<Exports>
    ) : InvocableImpl<Imports, Exports>(invoker, idGenerator, name) {

        private fun Block.instructEachVariable(
            variables: List<VariableImpl<*, *>>,
            getResolver: (VariableImpl<*, *>) -> InstructionResolver
        ) {
            when (variables.size) {
                0 -> Unit
                1 -> addInstruction(getResolver(variables.first()))
                else -> variables.reversed().forEach { variable ->
                    addInstruction(getResolver(variable))
                }
            }
        }

        override fun contribute(
            scope: CompilationScopeImpl<Imports>,
            reference: Root<Imports>
        ): Instantiator<Exports> {
            val block = scope.compilation.currentBlock

            val importVariables: List<VariableImpl<*, *>> = when (reference) {
                is VariableImpl -> listOf(reference)

                is ImportResolvable -> buildList {
                    ImportDescriptorScope(scope.compilation, reference.getter, this).use { scope ->
                        importDescriptor.run { scope.describe() }
                    }
                }

                UnitResolvable -> emptyList()
            }

            block.instructEachVariable(importVariables, VariableInstructionResolver::Load)
            block.addInstruction(CallInstructionResolver.Function(identifier, false)) // TODO

            val exportVariables: List<VariableImpl<*, *>> = ;
        }
    }

    class OfProgram<Functions, Imports, Exports>(
        invoker: Invoker,
        idGenerator: ProgramIdentifierGenerator,
        name: String,
        private val functions: Functions,
        private val build: ProgramBuilder<Functions, Imports>.(Root<Imports>) -> Instantiator<Exports>
    ) : InvocableImpl<Imports, Exports>(invoker, idGenerator, name) {

        override fun contribute(
            scope: CompilationScopeImpl<Imports>,
            reference: Root<Imports>
        ): Instantiator<Exports> = ProgramBuilderImpl(scope).use { builder ->
            build(builder, reference)
        }

        private inner class ProgramBuilderImpl(scope: CompilationScope<Imports>) :
            ProgramBuilder<Functions, Imports>,
            CompilationScope<Imports> by scope,
            UnsafeCloseableScope() {

            override val functions: Functions
                get() = this@OfProgram.functions
        }
    }
}