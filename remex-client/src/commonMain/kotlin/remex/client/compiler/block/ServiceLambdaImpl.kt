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
import remex.client.adapter.Shape
import remex.client.compiler.reference.ReferenceBuilder
import remex.client.compiler.reference.leavesOf
import remex.client.compiler.reference.operand.LocalsSource
import remex.client.compiler.reference.widenedTo
import remex.client.compiler.variable.LocalVariable
import remex.client.dsl.BlockScope
import remex.client.dsl.ServiceLambda
import remex.client.dsl.ServiceLambdaScope
import remex.internal.instruction.CreateLambdaInstruction
import remex.internal.instruction.EndTaskInstruction

internal class ServiceLambdaImpl(
    private val suspend: Boolean,
    private val lambda: Function<*>,
    private val body: ServiceLambdaScope.() -> Unit
) : ServiceLambda {

    /**
     * The lambda the program defined, or a new one created here.
     */
    fun emit(block: Block<*>) {
        when (val definition = block.definition(lambda)) {
            null -> create(block)
            else -> definition.emit(block, suspend, ::create)
        }
    }

    // CreateLambda, then the body as a task the server runs at each call.
    @IgnorableReturnValue
    private fun create(block: Block<*>): Task {
        val end = block.label("lambda_end")
        block.addInstruction { CreateLambdaInstruction(end.index) }

        val task = block.task("lambda", suspending = suspend)
        LambdaBody(task).body()
        task.addInstruction(EndTaskInstruction)

        end.place()
        return task.task
    }
}

internal val ServiceLambda.impl: ServiceLambdaImpl
    get() = when (this) {
        is ServiceLambdaImpl -> this
        else -> error("${this::class.simpleName} is not a lambda of the Remex client")
    }

// The body of a lambda. Its values are read like the results of a call, its result pushed like
// the arguments of one.
private class LambdaBody(private val task: Block<Nothing>) : ServiceLambdaScope {

    private val values = mutableListOf<LocalVariable<*>>()

    override fun <A> value(adapter: Adapter<*, A>): A =
        ReferenceBuilder(LocalsSource(task.variables, values)).build(adapter)

    override fun <R> returning(
        result: Adapter<*, R>?,
        shape: Shape?,
        body: BlockScope<Nothing>.() -> R
    ) {
        values.asReversed().forEach { it.store(task) }

        val given = task.scoped(body).getOrNull() ?: return
        val descriptor = result ?: return
        val value = if (shape == null) given else given.widenedTo(shape)

        leavesOf(value, descriptor).asReversed().forEach { leaf ->
            leaf.operand.emit(task)
        }
    }
}
