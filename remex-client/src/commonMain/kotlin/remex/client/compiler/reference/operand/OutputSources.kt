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

import remex.adapter.LeafAdapter
import remex.client.compiler.block.Operand
import remex.client.compiler.variable.LocalVariable
import remex.client.compiler.variable.VariableRegistry
import remex.client.toShortChecking
import remex.internal.instruction.PullExceptionInstruction

/**
 * The output of an invocable. Each leaf gets a temporary local, which the invocable writes
 * before it returns. The [locals] are kept in the order of the leaves.
 */
internal class LocalsSource(
    private val registry: VariableRegistry,
    private val locals: MutableList<LocalVariable<*>>
) : LeafSource {

    override fun leaf(path: String, adapter: LeafAdapter<*, *>, nullable: Boolean): Operand =
        registry.createLocal(path, leafType(adapter, nullable), temporary = true).also(locals::add)
}

/**
 * The data of a fault. Each leaf is read from the [throwable] when used, as the fault of the
 * [identifier].
 */
internal class ThrowableSource(
    private val throwable: Operand,
    private val namespace: Short,
    private val identifier: Short
) : LeafSource {

    private var field = 0

    override fun leaf(path: String, adapter: LeafAdapter<*, *>, nullable: Boolean): Operand {
        val index = field++.toShortChecking { "Reached the maximum number of fault fields" }

        return Operand { block ->
            throwable.emit(block)
            block.addInstruction(PullExceptionInstruction(namespace, identifier, index))
        }
    }
}
