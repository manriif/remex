package shuttle.client.invocable

import shuttle.bytecode.Symbols
import shuttle.client.compiler.Compilation
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.block.ValueReturnException
import shuttle.client.compiler.instruction.CallInstructionResolver
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.compiler.variable.UninitializedVariable
import shuttle.client.exports.ExportAdapter
import shuttle.client.exports.ExportAdapterDescriptorScope
import shuttle.client.exports.Pusher
import shuttle.client.imports.ImportAdapter
import shuttle.client.imports.ImportAdapterScope
import shuttle.client.imports.Puller
import shuttle.client.program.Program
import shuttle.client.program.ProgramBuilder
import shuttle.client.program.ProgramBuilderImpl
import shuttle.client.program.ProgramIdentifierGenerator
import kotlin.reflect.KProperty1

internal sealed class InvocableImpl<Input, Import, Export: Any, Output>(
    private val invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    val name: String,
    importAdapter: ImportAdapter<Input, Import>,
    exportAdapter: ExportAdapter<Export, Output>
) : Invocable<Input, Import, Export, Output> {

    private val program = lazy {
        Compilation<Export>().use { compilation ->
            val registry = compilation.rootBlock.variables
            val importeds = linkedMapOf<KProperty1<Input, *>, UninitializedVariable<*>>()

            val import = ImportAdapterScope(registry, importeds).use { scope ->
                importAdapter.run { scope.convert() }
            }

            val exporteds = linkedMapOf<KProperty1<Export, *>, UninitializedVariable<*>>()

            val export = ExportAdapterDescriptorScope(registry, exporteds).use { scope ->
                exportAdapter.run { scope.describe() }
            }

            invoke(
                block = compilation.rootBlock,
                returnMarker = compilation.rootReturnMarker,
                import = import,
                importVariables = importeds.values,
                export = export,
                exportVariables = exporteds.values
            )

            val pullers = importeds.entries.associate { entry ->
                entry.value.index to Puller(entry.key, entry.value.type)
            }

            val pushers = exporteds.entries.associate { entry ->
                compilation.rootBlock.addInstruction(VariableInstructionResolver.Push(entry.value))
                entry.value.index to Pusher(entry.key, entry.value.type)
            }

            val symbolsBuilder = if (!invoker.debug) null else Symbols.builder()
            val binary = compilation.toBinary(symbolsBuilder)

            Program(
                identifier = idGenerator.generate(),
                name = name,
                export = export,
                exportAdapter = exportAdapter,
                pullers = pullers,
                pushers = pushers,
                symbols = symbolsBuilder?.build(),
                binary = binary
            )
        }
    }

    abstract operator fun invoke(
        block: Block<Export>,
        returnMarker: BlockMarker,
        import: Import,
        importVariables: Collection<UninitializedVariable<*>>,
        export: Export,
        exportVariables: Collection<UninitializedVariable<*>>
    )

    final override fun invoke(input: Input): Invocation<Output> = invoker(program, input)

    final override fun toString(): String = program.value.toString()

    ///////////////////////////////////////////////////////////////////////////
    // Function variant
    ///////////////////////////////////////////////////////////////////////////

    class Function<Input, Import, Export: Any, Output>(
        invoker: Invoker,
        idGenerator: ProgramIdentifierGenerator,
        name: String,
        private val builtin: Boolean,
        private val identifier: Short,
        private val importAdapter: ImportAdapter<Input, Import>,
        exportAdapter: ExportAdapter<Export, Output>,
    ) : InvocableImpl<Input, Import, Export, Output>(
        invoker = invoker,
        idGenerator = idGenerator,
        name = name,
        importAdapter = importAdapter,
        exportAdapter = exportAdapter
    ) {

        override fun invoke(
            block: Block<Export>,
            returnMarker: BlockMarker,
            import: Import,
            importVariables: Collection<UninitializedVariable<*>>,
            export: Export,
            exportVariables: Collection<UninitializedVariable<*>>
        ) {
            forEachReversed(importVariables) { variable ->
                variable.push(block)
            }

            block.addInstruction(CallInstructionResolver(identifier, builtin))

            forEachReversed(exportVariables) { variable ->
                variable.store(block)
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Program variant
    ///////////////////////////////////////////////////////////////////////////

    class Program<Api, Input, Import, Export: Any, Output>(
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

        override fun invoke(
            block: Block<Export>,
            returnMarker: BlockMarker,
            import: Import,
            importVariables: Collection<UninitializedVariable<*>>,
            export: Export,
            exportVariables: Collection<UninitializedVariable<*>>
        ) {
            try {
                BlockScopeImpl(block, returnMarker).use { scope ->
                    build(ProgramBuilderImpl(scope, api), import)
                }
            } catch (exception: ValueReturnException) {
                exception.intercept(block)
            } catch (cause: Exception) {
                throw IllegalStateException(
                    message = "Invocable $name (from ${block.name}) did not returned a value",
                    cause = cause
                )
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val <A, B, C : Any, D> Invocable<A, B, C, D>.impl: InvocableImpl<A, B, C, D>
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