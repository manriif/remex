package shuttle.client.invocable

import shuttle.bytecode.Symbols
import shuttle.client.compiler.Compilation
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.ValueReturnException
import shuttle.client.compiler.instruction.CallInstructionResolver
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.compiler.reference.PrimitiveReference.Companion.impl
import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.client.compiler.variable.UninitializedVariable
import shuttle.client.exports.ExportAdapter
import shuttle.client.exports.ExportAdapterDescriptorScope
import shuttle.client.exports.ExportEntry
import shuttle.client.exports.ExportInterceptor
import shuttle.client.exports.Pusher
import shuttle.client.imports.ImportAdapter
import shuttle.client.imports.ImportAdapterConverterScope
import shuttle.client.imports.ImportAdapterDescriptorScope
import shuttle.client.imports.ImportEntry
import shuttle.client.imports.Puller
import shuttle.client.program.Program
import shuttle.client.program.ProgramBuilder
import shuttle.client.program.ProgramIdentifierGenerator
import kotlin.reflect.KProperty1

internal sealed class InvocableImpl<Input, Import, Export : Any, Output>(
    private val invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    val name: String,
    importAdapter: ImportAdapter<Input, Import>,
    val exportAdapter: ExportAdapter<Export, Output>
) : Invocable<Input, Import, Export, Output> {

    private val program = lazy {
        val exports = linkedMapOf<KProperty1<Export, Primitive<*, *>>, ExportEntry<Export, *>>()
        val interceptor = ExportInterceptor(exports)

        Compilation(interceptor).use { compilation ->
            val block = compilation.rootBlock
            val imports = linkedMapOf<KProperty1<Input, *>, ImportEntry<Input, *>>()

            val import = ImportAdapterConverterScope(block.variables, imports).use { scope ->
                importAdapter.run { scope.convert() }
            }

            val export = ExportAdapterDescriptorScope(block.variables, exports).use { scope ->
                exportAdapter.run { scope.describe() }
            }

            invoke(
                block = block,
                import = import,
                exports = exports.values.map { it.variable }
            )

            val pullers = imports.values.associate { entry ->
                entry.run { variable.index to Puller(property, variable.type) }
            }

            val pushers = exports.values.associate { entry ->
                block.addInstruction(VariableInstructionResolver.Push(entry.variable))
                entry.run { variable.index to Pusher(reference) }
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
        import: Import,
        exports: Collection<UninitializedVariable<*>>
    )

    final override fun invoke(input: Input): Invocation<Output> = invoker(program, input)

    final override fun toString(): String = program.value.toString()

    ///////////////////////////////////////////////////////////////////////////
    // Function variant
    ///////////////////////////////////////////////////////////////////////////

    class Function<Input, Import, Export : Any, Output>(
        invoker: Invoker,
        idGenerator: ProgramIdentifierGenerator,
        name: String,
        private val scope: Short,
        private val identifier: Short,
        importAdapter: ImportAdapter<Input, Import>,
        exportAdapter: ExportAdapter<Export, Output>,
    ) : InvocableImpl<Input, Import, Export, Output>(
        invoker = invoker,
        idGenerator = idGenerator,
        name = name,
        importAdapter = importAdapter,
        exportAdapter = exportAdapter
    ) {

        val importProperties: Set<KProperty1<Import, Primitive<*, *>>> by lazy {
            buildSet {
                ImportAdapterDescriptorScope(this).use { scope ->
                    importAdapter.run { scope.describe() }
                }
            }
        }

        override fun invoke(
            block: Block<Export>,
            import: Import,
            exports: Collection<UninitializedVariable<*>>
        ) {
            forEachReversed(importProperties.map { it.get(import).impl }) { reference ->
                reference.source.push(block)
            }

            block.addInstruction(CallInstructionResolver(scope, identifier))

            forEachReversed(exports) { variable ->
                variable.store(block)
            }
        }

        companion object {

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

    ///////////////////////////////////////////////////////////////////////////
    // Program variant
    ///////////////////////////////////////////////////////////////////////////

    class Program<Api, Input, Import, Export : Any, Output>(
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
            import: Import,
            exports: Collection<UninitializedVariable<*>>
        ) {
            try {
                block.scoped {
                    build(ProgramBuilderImpl(this), import)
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

        internal inner class ProgramBuilderImpl(scope: BlockScope<Export>) :
            ProgramBuilder<Export, Api>,
            BlockScope<Export> by scope {

            override val api: Api
                get() = this@Program.api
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
    }
}