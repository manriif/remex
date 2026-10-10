package shuttle.client.invocable

import shuttle.bytecode.Symbols
import shuttle.client.compiler.Compilation
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.instruction.CallInstructionResolver
import shuttle.client.compiler.reference.PrimitiveReference.Companion.impl
import shuttle.client.imports.ImportReferenceDescriptorScope
import shuttle.client.compiler.variable.WritableVariable
import shuttle.client.exports.ExportAdapter
import shuttle.client.exports.ExportReferenceDescriptorScope
import shuttle.client.exports.FunctionExportAdapter
import shuttle.client.exports.FunctionExportAdapterScope
import shuttle.client.exports.Pusher
import shuttle.client.imports.FunctionImportAdapter
import shuttle.client.imports.ImportAdapter
import shuttle.client.imports.ImportAdapterScope
import shuttle.client.imports.Puller
import shuttle.client.program.Program
import shuttle.client.program.ProgramBuilder
import shuttle.client.program.ProgramBuilderImpl
import shuttle.client.program.ProgramIdentifierGenerator

internal sealed class InvocableImpl<Input, Import, Export, Output>(
    private val invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    val name: String,
    importAdapter: ImportAdapter<Input, Import>,
    exportAdapter: ExportAdapter<Export, Output>
) : Invocable<Input, Import, Export, Output> {

    private val program = lazy {
        Compilation().use { compilation ->
            val pullers = mutableMapOf<Short, Puller<Input, *>>()

            val import = ImportAdapterScope(compilation.rootBlock.variables, pullers).use { scope ->
                importAdapter.run { scope.convert() }
            }

            val export = invoke(compilation.rootBlock, import)
            val pushers = mutableMapOf<Short, Pusher<*>>()

            ExportReferenceDescriptorScope(compilation.rootBlock, pushers, export).use { scope ->
                exportAdapter.run { scope.describe() }
            }

            val symbolsBuilder = if (!invoker.debug) null else Symbols.builder()
            val binary = compilation.toBinary(symbolsBuilder)

            Program(
                identifier = idGenerator.generate(),
                name = name,
                export = export,
                exportAdapter = exportAdapter,
                pullers = pullers.toMap(),
                pushers = pushers.toMap(),
                symbols = symbolsBuilder?.build(),
                binary = binary
            )
        }
    }

    abstract operator fun invoke(block: Block, import: Import): Export

    final override fun invoke(input: Input): Invocation<Output> = invoker(program, input)

    final override fun toString(): String = program.value.toString()

    ///////////////////////////////////////////////////////////////////////////
    // Function variant
    ///////////////////////////////////////////////////////////////////////////

    class Function<Input, Import, Export, Output>(
        invoker: Invoker,
        idGenerator: ProgramIdentifierGenerator,
        name: String,
        private val builtin: Boolean,
        private val identifier: Short,
        private val importAdapter: FunctionImportAdapter<Input, Import>,
        private val exportAdapter: FunctionExportAdapter<Export, Output>,
    ) : InvocableImpl<Input, Import, Export, Output>(
        invoker = invoker,
        idGenerator = idGenerator,
        name = name,
        importAdapter = importAdapter,
        exportAdapter = exportAdapter
    ) {

        override fun invoke(block: Block, import: Import): Export {
            val importProperties = buildList {
                ImportReferenceDescriptorScope(this).use { scope ->
                    importAdapter.run { scope.describe() }
                }
            }

            forEachReversed(importProperties) { property ->
                property.get(import).impl.source.push(block)
            }

            block.addInstruction(CallInstructionResolver(identifier, builtin))

            val exportVariables = mutableListOf<WritableVariable<*>>()

            val export = FunctionExportAdapterScope<Export>(
                registry = block.variables,
                variables = exportVariables
            ).use { scope ->
                exportAdapter.run { scope.describe() }
            }

            forEachReversed(exportVariables) { variable ->
                variable.store(block)
            }

            return export
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Program variant
    ///////////////////////////////////////////////////////////////////////////

    class Program<Api, Input, Import, Export, Output>(
        invoker: Invoker,
        idGenerator: ProgramIdentifierGenerator,
        name: String,
        private val api: Api,
        importAdapter: ImportAdapter<Input, Import>,
        exportAdapter: ExportAdapter<Export, Output>,
        private val build: ProgramBuilder<Api>.(Import) -> Export
    ) : InvocableImpl<Input, Import, Export, Output>(
        invoker = invoker,
        idGenerator = idGenerator,
        name = name,
        importAdapter = importAdapter,
        exportAdapter = exportAdapter
    ) {

        override fun invoke(
            block: Block,
            import: Import
        ): Export = BlockScopeImpl(block).use { scope ->
            build(ProgramBuilderImpl(scope, api), import)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val <A, B, C, D> Invocable<A, B, C, D>.impl: InvocableImpl<A, B, C, D>
            get() = when (this) {
                is InvocableImpl -> this
            }

        private fun <T> forEachReversed(
            elements: Collection<T>,
            block: (T) -> Unit
        ) {
            when (elements.size) {
                0 -> Unit
                1 -> block(elements.first())
                else -> elements.reversed().forEach(block)
            }
        }
    }
}