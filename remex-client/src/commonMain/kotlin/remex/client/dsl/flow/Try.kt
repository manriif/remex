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

import remex.client.compiler.flow.ExpressionInternal
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.Expression
import remex.client.dsl.reference.FaultReference
import remex.client.fault.Catchable

/**
 * A `Try` that takes `Catch` branches, then a `Finally`.
 *
 * [BlockScope.Try] creates it. It is also the value of the whole, so `by` can hold it after any
 * branch, as in `val number by Try { ... }.Catch(...) { ... }`.
 *
 * @param R the type that `Return` gives back inside the blocks
 * @param T the type of the value of the body and of each `Catch`
 */
public abstract class Try<R, T> internal constructor() : ExpressionInternal<R, T> {

    /**
     * Adds a branch that runs [body] when the body of the `Try` throws the fault of [catchable], or
     * one of its descendants, like Kotlin's `catch`.
     *
     * The first `Catch` that matches runs, in their order. [body] gets the fault, whose `Data`
     * holds its fields, and gives the value of the whole in place of the body.
     *
     * ```kotlin
     * val number by Try {
     *     text.ToInt()
     * }.Catch(NumberFormatException) { failure ->
     *     Echo(failure.Message OrElse Literal("not a number"))
     *     Literal(0)
     * }
     * ```
     *
     * A `Catch` cannot follow the `Finally`.
     */
    @IgnorableReturnValue
    public abstract fun <U> Catch(
        catchable: Catchable<*, U>,
        body: @BlockDsl BlockScope<R>.(throwable: FaultReference<U>) -> T
    ): Try<R, T>

    /**
     * Adds a block that runs last, whatever happened, like Kotlin's `finally`.
     *
     * It runs after the body and the `Catch` that ran, whether they complete, throw, or leave with
     * `Return`, `Break` or `Continue`. Its value is ignored, so the whole keeps the value of the
     * body or of the `Catch`.
     *
     * ```kotlin
     * var pending by true
     *
     * Try {
     *     Send(report)
     * }.Finally {
     *     pending = Literal(false)
     * }
     * ```
     *
     * A `Try` takes one `Finally`, as its last branch.
     */
    @IgnorableReturnValue
    public abstract fun Finally(body: @BlockDsl BlockScope<R>.() -> Unit): Expression<T>
}
