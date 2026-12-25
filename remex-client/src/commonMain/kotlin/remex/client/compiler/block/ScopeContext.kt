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

import remex.client.compiler.reference.leavesOf
import remex.client.dsl.ExpressionScope
import remex.reference.CompositeReference
import remex.stdlib.DurationMapper
import kotlin.time.Duration

/**
 * What the parts of a scope share: the block they write into, and whether the scope is still open,
 * which it is until its block ends.
 */
internal interface ScopeContext<R : Any> : ExpressionScope<R> {

    val scopeBlock: Block<R>

    /**
     * The block a variable is read and written in when used.
     */
    val currentBlock: CurrentBlock

    fun checkOpen()
}

internal inline fun <T> ScopeContext<*>.notClosed(block: () -> T): T {
    checkOpen()
    return block()
}

/**
 * A duration as the leaves of its transfer: the seconds, then the nanoseconds.
 */
internal fun ScopeContext<*>.emitDuration(duration: CompositeReference<Duration, DurationMapper>) =
    leavesOf(duration).forEach { it.operand.emit(scopeBlock) }
