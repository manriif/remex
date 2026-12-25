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
package remex.client.compiler.reference.operand

import remex.adapter.Adapter
import remex.adapter.ClientCallbackAdapter
import remex.adapter.CollectorAdapter
import remex.adapter.FlowAdapter
import remex.adapter.LeafAdapter
import remex.client.compiler.block.InstructionOperand.Companion.toOperand
import remex.client.compiler.block.Operand
import remex.client.compiler.variable.PullOperand
import remex.client.compiler.variable.VariableRegistry
import remex.client.field.ImportField
import remex.client.field.inputLayout
import remex.client.field.inputStream
import remex.client.stream.Stream
import remex.client.toShortChecking
import remex.internal.instruction.ImportCallbackLambdaInstruction
import remex.internal.instruction.ImportCollectorStreamInstruction
import remex.internal.instruction.ImportStreamInstruction

/**
 * The input of a program, which the client sends. Each leaf gets a local and its layout. A flow,
 * a flow collector and a callback are no leaf of the input: the program reads each by its place
 * among those of its kind.
 */
internal class InputSource(
    private val registry: VariableRegistry,
    private val imports: MutableList<ImportField>,
    private val streams: MutableList<Stream>,
    private val collectors: MutableList<Adapter<*, *>>,
    private val callbacks: MutableList<ClientCallbackAdapter<*>>
) : LeafSource {

    override fun leaf(
        path: String,
        adapter: LeafAdapter<*, *>,
        nullable: Boolean
    ): Operand = when (adapter) {
        is FlowAdapter<*, *> -> {
            val identifier = streams.size.toShortChecking {
                "Reached the maximum number of streams"
            }

            streams.add(inputStream(adapter.element))
            ImportStreamInstruction(identifier).toOperand()
        }

        is CollectorAdapter<*, *> -> {
            val identifier = collectors.size.toShortChecking {
                "Reached the maximum number of flow collectors"
            }

            collectors.add(adapter.element)
            ImportCollectorStreamInstruction(identifier).toOperand()
        }

        is ClientCallbackAdapter<*> -> {
            val identifier = callbacks.size.toShortChecking {
                "Reached the maximum number of callbacks"
            }

            callbacks.add(adapter)
            ImportCallbackLambdaInstruction(identifier).toOperand()
        }

        else -> {
            val variable = registry.createLocal(path, leafType(adapter, nullable))
            imports.add(ImportField(variable, inputLayout(adapter, nullable)))
            PullOperand(variable)
        }
    }

    override fun element(element: ElementHandle, firstField: Int): LeafSource =
        ElementSource(element, firstField, input = true)
}
