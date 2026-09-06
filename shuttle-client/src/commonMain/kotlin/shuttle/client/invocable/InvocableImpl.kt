package shuttle.client.invocable

import shuttle.bytecode.DebugSymbols
import shuttle.client.compiler.Compilation
import shuttle.client.compiler.RootCompilation
import shuttle.client.compiler.instructions.CallInstructionResolver
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.exports.ExportResolver
import shuttle.client.exports.Exporter
import shuttle.client.exports.NamedExport
import shuttle.client.exports.PushExportResolver
import shuttle.client.exports.PushMap
import shuttle.client.exports.Pusher
import shuttle.client.function.FunctionExporter
import shuttle.client.imports.ImportResolver
import shuttle.client.imports.Importer
import shuttle.client.imports.ImporterScope
import shuttle.client.imports.PullImportResolver
import shuttle.client.imports.PullMap
import shuttle.client.imports.Puller
import shuttle.client.imports.RootPullResolver
import shuttle.client.program.Program
import shuttle.client.program.ProgramBuilder
import shuttle.client.program.ProgramBuilderImpl
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.descriptor.Descriptor
import shuttle.descriptor.properties

internal sealed class InvocableImpl<Input, Import, Export, Output>(
    private val invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    val name: String,
    val exporter: Exporter<Export, Output>
) : Invocable<Input, Output> {

    private val program = lazy {
        RootCompilation(name).use { compilation ->
            val pullers = mutableMapOf<Short, Puller<Input, *>>()
            val pushers = mutableMapOf<Short, Pusher<*>>()
            val pullMap = PullMap(pullers)
            val pushMap = PushMap(pushers)
            val pullResolver = PullImportResolver(pullMap, RootPullResolver())
            val pushResolver = PushExportResolver(pushMap)

            val export = contribute(
                compilation = compilation,
                importResolver = pullResolver,
                exportResolver = pushResolver
            )

            val symbols = if (!invoker.debug) null else DebugSymbols.collector()
            val binary = compilation.compile(symbols)

            Program(
                identifier = idGenerator.generate(),
                name = name,
                export = export,
                exporter = exporter,
                pullers = pullers.toMap(),
                pushers = pushers.toMap(),
                symbols = symbols?.build(),
                binary = binary
            )
        }
    }

    abstract fun contribute(
        compilation: Compilation,
        importResolver: ImportResolver<Input>,
        exportResolver: ExportResolver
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
        private val builtin: Boolean,
        private val identifier: Short,
        private val inputDescriptor: Descriptor<Input>,
        private val outputDescriptor: Descriptor<Output>,
        exporter: FunctionExporter<Output>
    ) : InvocableImpl<Input, Unit, List<NamedExport<*>>, Output>(
        invoker = invoker,
        idGenerator = idGenerator,
        name = name,
        exporter = exporter
    ) {

        override fun contribute(
            compilation: Compilation,
            importResolver: ImportResolver<Input>,
            exportResolver: ExportResolver
        ): List<NamedExport<*>> {
            val block = compilation.currentBlock

            forEachReversed(inputDescriptor.properties()) { inputProperty ->
                block.addInstruction(VariableInstructionResolver.Load(inputProperty.run {
                    importResolver
                        .import(property, type)
                        .getOrCreateVariable(compilation, property.name)
                }))
            }

            block.addInstruction(CallInstructionResolver.Function(identifier, builtin))

            val exports = buildList {
                forEachReversed(outputDescriptor.properties()) { outputProperty ->
                    add(0, outputProperty.run {
                        exportResolver.export(compilation, property.name, type)
                    })
                }
            }

            return exports.toList()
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
            importResolver: ImportResolver<Input>,
            exportResolver: ExportResolver
        ): Export = ProgramBuilderImpl(compilation, api, exportResolver).use { builder ->
            build(builder, ImporterScope(importResolver).use { scope ->
                importer.run { scope.import() }
            })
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