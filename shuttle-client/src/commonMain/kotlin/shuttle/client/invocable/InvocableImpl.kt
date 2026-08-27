package shuttle.client.invocable

import shuttle.bytecode.DebugSymbols
import shuttle.client.compiler.Compilation
import shuttle.client.compiler.CompilationImpl
import shuttle.client.compiler.CompilationScope
import shuttle.client.compiler.CompilationScopeImpl
import shuttle.client.compiler.references.ImportResolvable
import shuttle.client.compiler.references.ExportResolvable
import shuttle.client.compiler.references.Reference
import shuttle.client.compiler.references.UnitResolvable
import shuttle.client.compiler.references.VariableImpl
import shuttle.client.compiler.resolvers.CallInstructionResolver
import shuttle.client.external.ExportDescriptor
import shuttle.client.external.Exporter
import shuttle.client.external.ImportDescriptor
import shuttle.client.external.ImportGetter
import shuttle.client.program.Program
import shuttle.client.program.ProgramBuilder
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.UnsafeCloseableScope
import shuttle.instruction.FunctionScope
import shuttle.value.DataType

internal sealed class InvocableImpl<Imports, Exports>(
    private val invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    val name: String
) : Invocable<Imports, Exports> {

    private val program: Program<Imports, Exports> by lazy {
        CompilationImpl<Imports>().use { compilation ->
            val rootGetter = ImportGetter.Root<Imports>(name)
            val reference = ImportResolvable(compilation, rootGetter)

            compilation.compile(
                identifier = idGenerator.generate(),
                name = name,
                debug = invoker.debug,
                exporter = CompilationScopeImpl(
                    compilation = compilation,
                    rootGetter = rootGetter
                ).use { scope ->
                    scope.contribute(compilation, reference)
                }
            )
        }
    }

    abstract fun CompilationScope<Imports>.contribute(
        compilation: Compilation<Imports>,
        reference: Reference<Imports>
    ): Exporter<Exports>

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

        program.binary.constants.iterator().appendEach(program.symbols?.constants) { value ->
            "${value.dataType} = $value"
        }

        appendLine("]\nLocals: [")

        program.binary.locals.iterator().appendEach(program.symbols?.locals) { value ->
            "${value.dataType} = $value"
        }

        appendLine("]\nImports: [")

        program.binary.imports.iterator().appendEach(program.symbols?.imports) { value ->
            "${DataType.from(value)}"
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
        private val scope: FunctionScope,
        private val identifier: Short,
        private val importDescriptor: ImportDescriptor<Imports>,
        private val exportDescriptor: ExportDescriptor<Exports>
    ) : InvocableImpl<Imports, Exports>(invoker, idGenerator, name) {

        override fun CompilationScope<Imports>.contribute(
            compilation: Compilation<Imports>,
            reference: Reference<Imports>
        ): Exporter<Exports> {
            val variables = when (reference) {
                is VariableImpl -> listOf(reference)
                is ImportResolvable<*, Imports> -> reference.variables(importDescriptor)
                is ExportResolvable<Exports, *> -> reference.variables
                UnitResolvable -> emptyList()
            }

                .add(CallInstructionResolver.Function(scope, identifier))

            val exportVariables = mutableListOf<ExportVariable<Exports, *>>()
        }
    }

    class OfProgram<Functions, Imports, Exports>(
        invoker: Invoker,
        idGenerator: ProgramIdentifierGenerator,
        name: String,
        private val functions: Functions,
        private val build: ProgramBuilder<Functions, Imports>.(Reference<Imports>) -> Exporter<Exports>
    ) : InvocableImpl<Imports, Exports>(invoker, idGenerator, name) {

        override fun CompilationScope<Imports>.contribute(
            compilation: Compilation<Imports>,
            reference: Reference<Imports>
        ): Exporter<Exports> = ProgramBuilderImpl(this).use { builder ->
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