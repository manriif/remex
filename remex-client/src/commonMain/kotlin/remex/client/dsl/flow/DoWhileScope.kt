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
@file:Suppress("FunctionName")

package remex.client.dsl.flow

import remex.annotation.RemexGeneratedApi
import remex.client.dsl.BlockScope
import remex.client.dsl.reference.Condition

/**
 * The scope of the body of a `Do`, which ends with [While].
 *
 * @param R the type that `Return` gives back inside the body
 */
public interface DoWhileScope<R> : BlockScope<R> {

    /**
     * Ends the body of a `Do` with the [condition] that runs the body again while it holds.
     *
     * The body ends with it, unless the body always leaves the loop, like with `Break()`. The
     * server tests [condition] after each turn, and runs the functions it calls each time, after a
     * `Continue()` too.
     */
    public fun While(condition: Condition): DoWhileCondition

    /**
     * Ends the body of a `Do` like `While`, with the [condition] that runs after each turn.
     *
     * The compiler plugin passes the condition of every `While` this way, so the functions it calls
     * run at each test, after a `Continue()` too.
     */
    @RemexGeneratedApi
    public fun While(condition: BlockScope<R>.() -> Condition): DoWhileCondition
}
