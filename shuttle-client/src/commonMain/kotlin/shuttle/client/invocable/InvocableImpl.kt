package shuttle.client.invocable

import shuttle.bytecode.DebugSymbols
import shuttle.client.compiler.Block
import shuttle.client.compiler.CompilationScope
import shuttle.client.compiler.CompilationScopeImpl
import shuttle.client.compiler.RootCompilation
import shuttle.client.compiler.instruction.CallInstructionResolver
import shuttle.client.compiler.instruction.InstructionResolver
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.compiler.references.EmptyResolvable
import shuttle.client.compiler.references.Reference
import shuttle.client.compiler.references.Reference.Root
import shuttle.client.compiler.references.TransientExport
import shuttle.client.compiler.references.TransientImport
import shuttle.client.compiler.references.Variable
import shuttle.client.external.Export
import shuttle.client.external.ExportDescriptor
import shuttle.client.external.ExportDescriptorScope
import shuttle.client.external.ExportResolver
import shuttle.client.external.ImportDescriptor
import shuttle.client.external.ImportDescriptorScope
import shuttle.client.external.Instantiator
import shuttle.client.program.Program
import shuttle.client.program.ProgramBuilder
import shuttle.client.program.ProgramExport
import shuttle.client.program.ProgramExportImpl
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty1

internal sealed class InvocableImpl<Imports, Exports>(
    private val invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    val name: String
) : Invocable<Imports, Exports> {

    private val program: Program<Imports, Exports> by lazy {
        RootCompilation<Imports>(name = name).use { compilation ->
            compilation.compile(
                identifier = idGenerator.generate(),
                name = name,
                debug = invoker.debug,
                instantiator = CompilationScopeImpl(compilation).use { scope ->
                    contribute(
                        scope = scope,
                        reference = TransientImport(scope.resolver)
                    )
                }
            )
        }
    }

    abstract fun contribute(
        scope: CompilationScopeImpl<Imports>,
        reference: Root<Imports>,
    ): Instantiator<Exports>

    override fun invoke(imports: Imports): Invocation<Exports> = invoker.execute(program, imports)

    override fun toString(): String = buildString {
        fun <T : Any> Iterator<T>.appendEach(
            getSymbol: DebugSymbols.(Int) -> String,
            block: (value: T) -> String
        ) {
            var index = 0

            forEach { value ->
                val symbol = program.symbols?.getSymbol(index)?.let { "@$it" } ?: "<null>"
                appendLine("\tindex=${index++}, ${block(value)}, symbol=$symbol")
            }
        }

        appendLine("Shuttle program\n")
        appendLine("Identifier: ${program.identifier}")
        appendLine("Name: ${program.name}")
        appendLine("Constants: [")

        program.binary.constants.iterator().appendEach(DebugSymbols::constant) { value ->
            "type=${value.type}, value=$value"
        }

        appendLine("]\nLocals: [")

        program.binary.initialized.iterator().appendEach(DebugSymbols::local) { value ->
            "type=${value.type}, initValue=$value"
        }

        appendLine("]\nImports: [")

        program.binary.imports.iterator().appendEach(DebugSymbols::import) { value ->
            "type=${value}"
        }

        appendLine("]\nExports: [")

        program.binary.exports.iterator().appendEach(DebugSymbols::export) { value ->
            "type=${value}"
        }

        appendLine("]\nInstructions")

        program.binary.code.instructions().forEachIndexed { index, instruction ->
            appendLine("[$index]: $instruction")
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Function variant
    ///////////////////////////////////////////////////////////////////////////

    class OfFunction<Imports, Exports>(
        invoker: Invoker,
        idGenerator: ProgramIdentifierGenerator,
        name: String,
        private val identifier: Short,
        private val importDescriptor: ImportDescriptor<Imports>,
        private val exportDescriptor: ExportDescriptor<Exports>
    ) : InvocableImpl<Imports, Exports>(invoker, idGenerator, name) {

        private fun <V : Variable<*, *>> Block.instructEachVariable(
            variables: List<V>,
            getResolver: (V) -> InstructionResolver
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

            val inputs: List<Variable.Loadable<*, *>> = when (reference) {
                is Variable.Loadable -> listOf(reference)

                is TransientImport -> buildList {
                    ImportDescriptorScope(
                        container = scope.compilation.variables,
                        extractor = reference.extractor,
                        variables = this
                    ).use { scope ->
                        importDescriptor.run { scope.describe() }
                    }
                }

                is TransientExport -> reference.variables
                EmptyResolvable -> emptyList()
            }

            block.instructEachVariable(inputs, VariableInstructionResolver::Load)
            block.addInstruction(CallInstructionResolver.Function(identifier, false)) // TODO

            val outputs = mutableListOf<Variable.Storable<Imports, *>>()

            val instantiator = ExportDescriptorScope<Imports, Exports>(
                container = scope.compilation.variables,
                variables = outputs
            ).use { scope ->
                exportDescriptor.run { scope.describe() }
            }

            block.instructEachVariable(outputs, VariableInstructionResolver::Store)
            return instantiator
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Program variant
    ///////////////////////////////////////////////////////////////////////////

    class OfProgram<Functions, Imports, Exports>(
        invoker: Invoker,
        idGenerator: ProgramIdentifierGenerator,
        name: String,
        private val functions: Functions,
        private val build: ProgramBuilder.Exporting<Functions, Imports, Exports>.(
            Root<Imports>
        ) -> ProgramExport<Exports>
    ) : InvocableImpl<Imports, Exports>(invoker, idGenerator, name) {

        override fun contribute(
            scope: CompilationScopeImpl<Imports>,
            reference: Root<Imports>
        ): Instantiator<Exports> {
            val export = Builder(scope).use { builder ->
                build(builder, reference)
            }

            return when (export) {
                is ProgramExportImpl -> export.instantiator
            }
        }

        private inner class Builder(private val scope: CompilationScopeImpl<Imports>) :
            ProgramBuilder.Exporting<Functions, Imports, Exports>,
            CompilationScope<Imports> by scope,
            UnsafeCloseableScope() {

            override val functions: Functions
                get() = this@OfProgram.functions

            override fun export(
                block: ProgramExport.Scope<Imports>.() -> Instantiator<Exports>
            ): ProgramExport<Exports> = ExportScope().use { scope ->
                ProgramExportImpl(block(scope))
            }

            private inner class ExportScope :
                ProgramExport.Scope<Imports>,
                UnsafeCloseableScope() {

                private var nextVariableId = 0

                override fun <T> declare(
                    ref: Reference.Exportable<Imports, T>,
                    property: KProperty1<Imports, T>?
                ): Export<T> {
                    val resolver = ExportResolver(
                        type = when (ref) {
                            is Variable.Exportable -> ref.type
                        }
                    )

                    scope.compilation.variables.create(
                        name = property.name,
                        resolver =
                    )
                }
            }
        }
    }
}