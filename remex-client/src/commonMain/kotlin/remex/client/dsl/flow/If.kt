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
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.reference.Condition

/**
 * An `If` that takes more branches with [ElseIf], then its `Else`.
 *
 * [BlockScope.If] creates it. Chain its branches on it in a single statement, since an `If` kept in
 * a Kotlin variable takes no branch after the next statement.
 *
 * @param R the type that `Return` gives back inside the branches
 * @param T the type of the value of each branch
 */
public interface If<R, T> : Conditional<R, T> {

    /**
     * Adds a branch that runs [body] when [condition] holds and no branch before it ran, like
     * Kotlin's `else if`. [condition] runs only when no branch before it ran, so the functions it
     * calls do too.
     *
     * ```kotlin
     * If(score GreaterThan Literal(90)) {
     *     Echo("excellent")
     * }.ElseIf(score GreaterThan Literal(50)) {
     *     Echo("passed")
     * }
     * ```
     */
    @IgnorableReturnValue
    public fun ElseIf(
        condition: Condition,
        body: @BlockDsl BlockScope<R>.() -> T
    ): If<R, T>

    /**
     * Adds a branch like `ElseIf`, whose [condition] runs only when no branch before it ran.
     *
     * The compiler plugin passes the condition of every `ElseIf` this way, so the functions it
     * calls run only where Kotlin's `else if` would run them.
     */
    @RemexGeneratedApi
    @IgnorableReturnValue
    public fun ElseIf(
        condition: BlockScope<R>.() -> Condition,
        body: @BlockDsl BlockScope<R>.() -> T
    ): If<R, T>
}
