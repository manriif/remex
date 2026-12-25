/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.client.invocable

import remex.adapter.Adapter
import remex.adapter.ClientCallbackAdapter
import remex.client.compiler.Compilation
import remex.client.compiler.block.Block
import remex.client.compiler.block.ExportInterceptor
import remex.client.compiler.reference.ReferenceBuilder
import remex.client.compiler.reference.operand.InputSource
import remex.client.compiler.reference.operand.LocalsSource
import remex.client.compiler.variable.LocalVariable
import remex.client.field.ImportField
import remex.client.field.LayoutBuilder
import remex.client.field.inputLeaves
import remex.client.program.CompiledProgram
import remex.client.stream.Stream
import remex.internal.instruction.LocalPushVariableInstruction
import remex.internal.session.CallbackLayouts
import remex.internal.session.InputLayout
import remex.internal.session.ProgramLayouts

internal sealed class InvocableImpl<Input, Import, Export : Any, Output>(
    protected val invoker: Invoker,
    val name: String,
    protected val inputAdapter: Adapter<Input, Import>,
    val outputAdapter: Adapter<Output, Export>
) : Invocable<Input, Import, Export, Output> {

    private val program = lazy {
        val exports = mutableListOf<LocalVariable<*>>()
        val interceptor = ExportInterceptor<Export>(outputAdapter, exports)

        Compilation(interceptor, invoker.composites, invoker.orderedModels).use { compilation ->
            val block = compilation.rootBlock
            val imports = mutableListOf<ImportField>()
            val streams = mutableListOf<Stream>()
            val collectors = mutableListOf<Adapter<*, *>>()
            val callbacks = mutableListOf<ClientCallbackAdapter<*>>()

            val source = InputSource(
                registry = block.variables,
                imports = imports,
                streams = streams,
                collectors = collectors,
                callbacks = callbacks
            )

            val import = ReferenceBuilder(source).build<Import>(inputAdapter)
            val locals = LocalsSource(block.variables, exports)
            val _ = ReferenceBuilder(locals).build<Export>(outputAdapter)

            expandInPlace(block, import, exports)
            compilation.rootLabel.place()

            exports.forEach { variable ->
                block.addInstruction(LocalPushVariableInstruction(variable.index))
            }

            val layouts = layouts(imports, exports, streams, collectors, callbacks)
            val outputs = exports.map { layouts.exports.getValue(it.index) }
            val binary = compilation.toBinary(layouts)

            CompiledProgram(
                identifier = invoker.generateIdentifier(),
                name = name,
                encoder = inputAdapter,
                exportAdapter = outputAdapter,
                inputs = layouts.inputs.map { it.layout },
                outputs = outputs,
                symbols = compilation.symbols(),
                frames = compilation.frames(),
                binary = binary
            )
        }
    }

    // How the inputs and the outputs cross, by local, then the elements of the flows, the
    // collectors and the callbacks of the input.
    private fun layouts(
        imports: List<ImportField>,
        exports: List<LocalVariable<*>>,
        streams: List<Stream>,
        collectors: List<Adapter<*, *>>,
        callbacks: List<ClientCallbackAdapter<*>>
    ): ProgramLayouts {
        val layouts = LayoutBuilder()
        val outputs = layouts.leaves(outputAdapter)

        check(outputs.size == exports.size) {
            "The program exports ${exports.size} leaves, its output has ${outputs.size}"
        }

        @Suppress("DestructuringDeclaration")
        return ProgramLayouts(
            inputs = imports.map { InputLayout(it.variable.index, it.layout.layout(layouts)) },
            exports = exports.indices.associate { exports[it].index to outputs[it] },
            streams = streams.map(layouts::stream),
            collectors = collectors.map(layouts::exported),

            // The values of a callback, then its result, which has no leaf for Unit.
            callbacks = callbacks.map { callback ->
                val values = callback.values.flatMap { layouts.leaves(it) }
                val result = callback.result?.let(::inputLeaves).orEmpty()

                CallbackLayouts(layouts.element(values), layouts.elementOf(result))
            },
            table = layouts.table()
        )
    }

    abstract fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: List<LocalVariable<*>>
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