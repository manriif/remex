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

import kotlinx.coroutines.flow.Flow
import remex.adapter.LeafReader
import remex.client.program.CompiledProgram
import remex.client.session.ClientSession
import remex.client.session.SessionManager
import remex.internal.session.FlowClosure
import remex.internal.session.LayoutTable
import remex.utils.flow.uncheckedFlow

/**
 * Builds the flows a decoded output holds.
 */
internal interface ReturnedFlows {

    /**
     * The flow of a [closure], whose elements, laid out at the place [element] of the [table],
     * are read with [read].
     */
    fun <T> flow(
        closure: FlowClosure,
        table: LayoutTable,
        element: Short,
        read: (elements: LeafReader) -> T
    ): Flow<T>
}

/**
 * The flows a program returned through a session. They are cold: each collection runs the closure
 * on the server. The flows and collectors of the input serve every collection, like in the
 * invocation.
 */
internal class ProgramFlows<Input>(
    private val lazyProgram: Lazy<CompiledProgram<Input, *, *>>,
    private val sessions: SessionManager,
    private val input: Input,
    private val session: ClientSession
) : ReturnedFlows {

    override fun <T> flow(
        closure: FlowClosure,
        table: LayoutTable,
        element: Short,
        read: (elements: LeafReader) -> T
    ): Flow<T> = uncheckedFlow { collector ->
        CollectExecution(
            lazyProgram = lazyProgram,
            sessions = sessions,
            input = input,
            closure = closure,
            returnedThrough = session,
            table = table,
            laidOut = element,
            read = read,
            collector = collector
        ).run()
    }
}
