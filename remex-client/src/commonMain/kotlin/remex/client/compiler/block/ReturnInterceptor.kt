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
package remex.client.compiler.block

import remex.adapter.Adapter
import remex.adapter.SealedTwin
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.OptionalReferenceInternal
import remex.client.compiler.reference.leavesOf
import remex.client.compiler.reference.sealed
import remex.client.compiler.variable.LocalVariable
import remex.client.compiler.variable.VariableRegistry
import remex.client.dsl.literal.NullLiterals
import remex.internal.instruction.NullLiteralInstruction
import remex.internal.value.ValueType

/**
 * Emits what a Return does before it jumps to the return label.
 */
internal fun interface ReturnInterceptor<R> {

    fun intercept(block: Block<R>, value: R)
}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

/**
 * Stores the leaves of the returned value into the locals of the output, laid out like the type
 * of its [adapter].
 */
internal class ExportInterceptor<R>(
    private val adapter: Adapter<*, *>,
    private val locals: List<LocalVariable<*>>
) : ReturnInterceptor<R> {

    override fun intercept(block: Block<R>, value: R) {
        val leaves = leavesOf(value, adapter)

        check(leaves.size == locals.size) {
            "The returned value has ${leaves.size} leaves, its output has ${locals.size}"
        }

        leaves.zip(locals).forEach { [leaf, local] ->
            leaf.operand.emit(block)
            local.store(block)
        }
    }
}

/**
 * Stores the leaves of every returned value into cells, one per leaf, created in the registry of
 * the scope that awaits the task. That scope declares them before each launch, null, so a Return
 * of Null stores nothing, like Kotlin's null fits any nullable value. A value that may be null
 * gets a presence cell too, declared true, which a value that is not null leaves as it is.
 */
internal class ResultInterceptor<T>(private val registry: VariableRegistry) : ReturnInterceptor<T> {

    private val values = mutableListOf<T>()

    /**
     * The cells of the leaves of the returned values, the first Return giving one creating them.
     */
    var cells: List<LocalVariable<*>> = emptyList()
        private set

    /**
     * The cell of the presence of the returned value, when a Return gives Null or an optional.
     */
    var presence: LocalVariable<*>? = null
        private set

    /**
     * The returned value, its leaves read from the cells.
     */
    @Suppress("UNCHECKED_CAST")
    val result: T?
        get() {
            val shared = BranchValues(values)
            val presence = presence?.takeIf { shared.hasPresence }
            return shared.read(listOfNotNull(presence) + cells) as T?
        }

    override fun intercept(block: Block<T>, value: T) {
        val first = values.all { it is NullLiterals }
        values += value

        if (value is NullLiterals) {
            block.addInstruction(NullLiteralInstruction)
            presenceCell().store(block)
            return
        }

        // A value that is its own check, like a builtin, holds its absence in its leaves.
        val inner = if (value is OptionalReferenceInternal<*> && !value.checksItself) {
            value.operand.emit(block)
            presenceCell().store(block)
            value.value
        } else {
            value
        }

        val leaves = leavesOf(if (inner is SealedTwin<*, *>) inner.sealed() else inner)

        if (first) {
            cells = leaves.map { registry.createLocal("async", it.valueType, temporary = true) }
        }

        check(leaves.size == cells.size) {
            "Every Return must give a value of the same shape"
        }

        leaves.zip(cells).forEach { [leaf, cell] ->
            leaf.operand.emit(block)
            cell.store(block)
        }
    }

    private fun presenceCell(): LocalVariable<*> = presence ?: registry.createLocal(
        name = "async_presence",
        type = ValueType.nullable(BuiltinType.Boolean.valueType),
        temporary = true
    ).also { presence = it }
}

/**
 * Return takes Nothing in a Launch or a Produce body, so it can never be called.
 */
internal object NothingInterceptor : ReturnInterceptor<Nothing> {

    override fun intercept(block: Block<Nothing>, value: Nothing): Unit = value
}
