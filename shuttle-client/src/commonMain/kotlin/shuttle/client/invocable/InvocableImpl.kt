package shuttle.client.invocable

import shuttle.bytecode.DebugSymbols
import shuttle.client.compiler.Compilation
import shuttle.client.compiler.RootCompilation
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.instructions.CallInstructionResolver
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.exports.ExportMapper
import shuttle.client.exports.Exporter
import shuttle.client.exports.LabelledExport
import shuttle.client.exports.PushExporter
import shuttle.client.exports.Pusher
import shuttle.client.function.FunctionExportMapper
import shuttle.client.imports.ImportMapper
import shuttle.client.imports.Importer
import shuttle.client.imports.ImporterScope
import shuttle.client.imports.PullImporter
import shuttle.client.imports.PullMap
import shuttle.client.imports.Puller
import shuttle.client.imports.RootPullResolver
import shuttle.client.program.Program
import shuttle.client.program.ProgramBuilder
import shuttle.client.program.ProgramBuilderImpl
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.closeable.UnsafeCloseableScope
import shuttle.descriptor.Descriptor
import shuttle.descriptor.properties

internal sealed class InvocableImpl<Input, Import, Export, Output>(
    private val invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    val name: String,
    val exportMapper: ExportMapper<Export, Output>
) : Invocable<Input, Output> {

    private val program = lazy {
        RootCompilation(name).use { compilation ->
            val pullers = mutableMapOf<Short, Puller<Input, *>>()
            val pushers = mutableMapOf<Short, Pusher<*>>()

            val export = contribute(
                compilation = compilation,
                block = compilation.rootBlock,
                importer = PullImporter(
                    pullMap = PullMap(pullers),
                    resolver = RootPullResolver()
                ),
                exporter = PushExporter(pushers)
            )

            val symbols = if (!invoker.debug) null else DebugSymbols.collector()
            val binary = compilation.compile(symbols)

            Program(
                identifier = idGenerator.generate(),
                name = name,
                export = export,
                exportMapper = exportMapper,
                pullers = pullers.toMap(),
                pushers = pushers.toMap(),
                symbols = symbols?.build(),
                binary = binary
            )
        }
    }

    abstract fun contribute(
        compilation: Compilation,
        block: Block,
        importer: Importer<Input>,
        exporter: Exporter
    ): Export

    final override fun invoke(input: Input): Invocation<Output> = invoker.execute(program, input)

    final override fun toString(): String = program.value.toString()

    ///////////////////////////////////////////////////////////////////////////
    // Function variant
    ///////////////////////////////////////////////////////////////////////////

    class Function<Input, Output>(
        invoker: Invoker,
        idGenerator: ProgramIdentifierGenerator,
        name: String,
        private val builtin: Boolean,
        private val identifier: Short,
        private val inputDescriptor: Descriptor<Input>,
        private val outputDescriptor: Descriptor<Output>,
        exportMapper: FunctionExportMapper<Output>
    ) : InvocableImpl<Input, Unit, List<LabelledExport<*>>, Output>(
        invoker = invoker,
        idGenerator = idGenerator,
        name = name,
        exportMapper = exportMapper
    ) {

        override fun contribute(
            compilation: Compilation,
            block: Block,
            importer: Importer<Input>,
            exporter: Exporter
        ): List<LabelledExport<*>> {
            forEachReversed(inputDescriptor.properties()) { inputProperty ->
                block.addInstruction(VariableInstructionResolver.Load(inputProperty.run {
                    importer.import(this).getOrCreateVariable(block, property.name)
                }))
            }

            block.addInstruction(CallInstructionResolver(identifier, builtin))

            val exports = buildList {
                forEachReversed(outputDescriptor.properties()) { outputProperty ->
                    add(0, outputProperty.run {
                        exporter.export(block, property.name, type)
                    })
                }
            }

            return exports.toList()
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
        private val importMapper: ImportMapper<Input, Import>,
        exportMapper: ExportMapper<Export, Output>,
        private val build: ProgramBuilder<Api>.(Import) -> Export
    ) : InvocableImpl<Input, Import, Export, Output>(
        invoker = invoker,
        idGenerator = idGenerator,
        name = name,
        exportMapper = exportMapper
    ) {

        override fun contribute(
            compilation: Compilation,
            block: Block,
            importer: Importer<Input>,
            exporter: Exporter
        ): Export = UnsafeCloseableScope().use { scope ->
            val blockScope = BlockScopeImpl(compilation, block, scope)
            val builder = ProgramBuilderImpl(block, blockScope, scope, exporter, api)

            val importer = ImporterScope(importer).use { scope ->
                importMapper.run { scope.import() }
            }

            build(builder, importer)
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

        private fun <T> forEachReversed(
            elements: List<T>,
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