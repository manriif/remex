package remex.client.invocable

import remex.adapter.ExportAdapter
import remex.client.adapter.ExporterImpl
import remex.client.adapter.ReferenceImportAdapter
import remex.client.adapter.ReferenceImporterImpl
import remex.client.compiler.Compilation
import remex.client.compiler.block.Block
import remex.client.compiler.block.ExportInterceptor
import remex.client.compiler.reference.operand.RootImportSource
import remex.client.field.ExportField
import remex.client.field.ExportFields
import remex.client.field.FieldGetter
import remex.client.field.LayoutBuilder
import remex.client.field.ImportField
import remex.client.program.CompiledProgram
import remex.client.stream.Stream
import remex.client.stream.InputCallback
import remex.client.stream.StreamCollector
import remex.internal.instruction.LocalPushVariableInstruction
import remex.internal.session.CallbackLayouts
import remex.internal.session.InputLayout
import remex.internal.session.ProgramLayouts

internal sealed class InvocableImpl<Input, Import, Export : Any, Output>(
    private val invoker: Invoker,
    val name: String,
    importAdapter: ReferenceImportAdapter<Input, Import>,
    val exportAdapter: ExportAdapter<Export, Output>
) : Invocable<Input, Import, Export, Output> {

    private val program = lazy {
        val exports = mutableListOf<ExportField<Export>>()
        val interceptor = ExportInterceptor(exports)

        Compilation(interceptor, invoker.composites).use { compilation ->
            val block = compilation.rootBlock
            val imports = mutableListOf<ImportField<Input>>()
            val streams = mutableListOf<Stream<Input, *>>()
            val collectors = mutableListOf<StreamCollector<Input, *>>()
            val callbacks = mutableListOf<InputCallback<Input, *>>()

            val import = ReferenceImporterImpl(
                source = RootImportSource(block.variables, imports, streams, collectors, callbacks),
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

            val encoders = imports.map { it.encoder }

            compilation.rootLabel.place()

            exports.forEach { (_, variable) ->
                block.addInstruction(LocalPushVariableInstruction(variable.index))
            }

            val layouts = layouts(imports, exports, streams, collectors, callbacks)
            val outputs = exports.map { layouts.exports.getValue(it.variable.index) }
            val binary = compilation.toBinary(layouts)

            CompiledProgram(
                identifier = invoker.generateIdentifier(),
                name = name,
                exportAdapter = exportAdapter,
                encoders = encoders,
                outputs = outputs,
                streams = streams,
                collectors = collectors,
                callbacks = callbacks,
                symbols = compilation.symbols(),
                frames = compilation.frames(),
                binary = binary
            )
        }
    }

    // How the inputs and the outputs cross, by local, then the elements of the flows, the
    // collectors and the callbacks of the input.
    private fun layouts(
        imports: List<ImportField<Input>>,
        exports: List<ExportField<Export>>,
        streams: List<Stream<Input, *>>,
        collectors: List<StreamCollector<Input, *>>,
        callbacks: List<InputCallback<Input, *>>
    ): ProgramLayouts {
        val layouts = LayoutBuilder()
        val outputs = layouts.leaves(exportAdapter)

        check(outputs.size == exports.size) {
            "The program exports ${exports.size} leaves, its output has ${outputs.size}"
        }

        return ProgramLayouts(
            inputs = imports.map { InputLayout(it.variable.index, it.encoder.layout(layouts)) },
            exports = exports.indices.associate { exports[it].variable.index to outputs[it] },
            streams = streams.map(layouts::stream),
            collectors = collectors.map { layouts.exported(it.adapter) },
            callbacks = callbacks.map { callback ->
                val values = callback.adapter.values.flatMap { layouts.leaves(it) }
                CallbackLayouts(layouts.element(values), layouts.element(callback.results))
            },
            table = layouts.table()
        )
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