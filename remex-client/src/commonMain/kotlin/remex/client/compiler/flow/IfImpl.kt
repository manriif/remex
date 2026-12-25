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
package remex.client.compiler.flow

import remex.client.compiler.block.Block
import remex.client.dsl.BlockScope
import remex.client.dsl.Expression
import remex.client.dsl.flow.If
import remex.client.dsl.reference.Condition

internal class IfImpl<R, T>(
    block: Block<R>,
    condition: Condition,
    body: BlockScope<R>.() -> T
) : If<R, T> {

    private val flow = ConditionalFlow<R, T>(block, "If")

    init {
        flow.applyBranch(condition, body)
    }

    override fun ElseIf(
        condition: Condition,
        body: BlockScope<R>.() -> T
    ): If<R, T> = ElseIf({ condition }, body)

    override fun ElseIf(
        condition: BlockScope<R>.() -> Condition,
        body: BlockScope<R>.() -> T
    ): If<R, T> = flow.notClosed({ closedMessage(flow.name) }) {
        flow.applyBranch(condition, body = body)
        this
    }

    override fun Else(body: BlockScope<R>.() -> T): Expression<T> = flow.Else(body)
}
