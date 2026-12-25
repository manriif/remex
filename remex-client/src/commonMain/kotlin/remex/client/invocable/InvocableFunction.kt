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
import remex.client.compiler.block.Block
import remex.client.compiler.block.impl
import remex.client.compiler.literal.LiteralOperand
import remex.client.compiler.reference.leavesOf
import remex.client.compiler.variable.LocalVariable
import remex.client.dsl.ServiceLambda
import remex.internal.instruction.CallInstruction
import remex.internal.instruction.NullLiteralInstruction
import remex.internal.value.ValueType
import remex.utils.concurrent.SpinLock

internal class InvocableFunction<Input, Import, Export : Any, Output>(
    invoker: Invoker,
    name: String,
    private val namespace: Short,
    private val identifier: Short,
    private val suspend: Boolean,
    importAdapter: Adapter<Input, Import>,
    exportAdapter: Adapter<Output, Export>,
    private val shapes: List<Int> = emptyList()
) : InvocableImpl<Input, Import, Export, Output>(
    invoker = invoker,
    name = name,
    inputAdapter = importAdapter,
    outputAdapter = exportAdapter
) {

    private val lock = SpinLock()

    // Built by the first direct call of a resource that inherits the function.
    private var inherited: Invocable<*, *, Export, Output>? = null

    /**
     * The same function for the direct call of a resource that inherits it from a handle marker.
     * The call gives the resource where the function takes the handle, so it has an [input] of
     * its own. A function has one such input, so the first call builds the invocable of them all.
     */
    @Suppress("UNCHECKED_CAST")
    fun <Value, Reference> inherited(
        input: Adapter<Value, Reference>
    ): Invocable<Value, Reference, Export, Output> = lock.withLock {
        inherited ?: InvocableFunction(
            invoker = invoker,
            name = name,
            namespace = namespace,
            identifier = identifier,
            suspend = suspend,
            importAdapter = input,
            exportAdapter = outputAdapter,
            shapes = shapes
        ).also { inherited = it }
    } as Invocable<Value, Reference, Export, Output>

    override fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: List<LocalVariable<*>>
    ) {
        expandInPlace(block, import, exports, lambdas = emptyList())
    }

    /**
     * The lambdas go below the input, which the server reads first. Each is read in order, an
     * absent one as null. The shapes of the type arguments of a generic function go on top.
     */
    fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: List<LocalVariable<*>>,
        lambdas: List<ServiceLambda?>
    ) {
        if (suspend) {
            block.task.checkSuspending {
                "Suspend function '$name' can be called only from a suspend lambda or a program"
            }
        }

        lambdas.asReversed().forEach { lambda ->
            lambda?.impl?.emit(block) ?: block.addInstruction(NullLiteralInstruction)
        }

        leavesOf(import, inputAdapter).asReversed().forEach { leaf ->
            leaf.operand.emit(block)
        }

        shapes.asReversed().forEach { shape ->
            LiteralOperand(ValueType.OfInt.toValue(shape)).emit(block)
        }

        block.addInstruction(CallInstruction(namespace, identifier))

        exports.asReversed().forEach { variable ->
            variable.store(block)
        }
    }
}