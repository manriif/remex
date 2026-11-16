package shuttle.client.invocable

import shuttle.adapter.ExportAdapter
import shuttle.bytecode.Symbols
import shuttle.client.adapter.ExporterImpl
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.adapter.ReferenceImporterImpl
import shuttle.client.compiler.Compilation
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.ExportInterceptor
import shuttle.client.compiler.reference.operand.RootImportSource
import shuttle.client.field.ExportField
import shuttle.client.field.ExportFields
import shuttle.client.field.FieldGetter
import shuttle.client.field.ImportField
import shuttle.client.program.CompiledProgram
import shuttle.client.stream.Stream
import shuttle.client.stream.StreamCollector
import shuttle.instruction.LocalPushVariableInstruction

internal sealed class InvocableImpl<Input, Import, Export : Any, Output>(
    private val invoker: Invoker,
    val name: String,
    importAdapter: ReferenceImportAdapter<Input, Import>,
    val exportAdapter: ExportAdapter<Export, Output>
) : Invocable<Input, Import, Export, Output> {

    private val program = lazy {
        val exports = mutableListOf<ExportField<Export>>()
        val interceptor = ExportInterceptor(exports)

        Compilation(interceptor).use { compilation ->
            val block = compilation.rootBlock
            val imports = mutableListOf<ImportField<Input>>()
            val streams = mutableListOf<Stream<Input, *>>()
            val collectors = mutableListOf<StreamCollector<Input, *>>()

            val import = ReferenceImporterImpl(
                source = RootImportSource(block.variables, imports, streams, collectors),
                getter = FieldGetter.self()
            ).use { scope ->
                importAdapter.run { scope.create() }
            }

            ExporterImpl(
                getter = FieldGetter.self(),
                fields = ExportFields.locals(block.variables, exports)
            ).use { scope ->
                exportAdapter.run { scope.describe() }
            }

            expandInPlace(block, import, exports)

            val encoders = imports.associate { entry ->
                entry.variable.index to entry.encoder
            }

            compilation.rootLabel.place()

            exports.forEach { (_, variable) ->
                block.addInstruction(LocalPushVariableInstruction(variable.index))
            }

            val symbolsBuilder = Symbols.builder()
            val binary = compilation.toBinary(symbolsBuilder)

            CompiledProgram(
                identifier = invoker.generateIdentifier(),
                name = name,
                exportAdapter = exportAdapter,
                encoders = encoders,
                streams = streams,
                collectors = collectors,
                symbols = symbolsBuilder.build(),
                frames = compilation.frames(),
                binary = binary
            )
        }
    }

    abstract fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: List<ExportField<*>>
    )

    final override suspend fun invoke(input: Input): Output = invoker(program, input)

    final override fun call(input: Input): Call<Output> = invoker.call(program, input)

    final override fun toString(): String = program.value.toString()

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