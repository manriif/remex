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
package remex.client.dsl.flow

import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.ExpressionScope
import remex.reference.BooleanReference

/**
 * The branches of a `When` without a subject, each a condition followed by its body.
 *
 * ```kotlin
 * When {
 *     (stock Equals Literal(0)) { Echo("sold out") }
 *     (stock LessThan Literal(10)) { Echo("running low") }
 * }
 * ```
 *
 * The scope holds expressions only, like Kotlin's `when` between its branches. A condition may
 * call a function, like one of a service, which runs only when the program tests its branch, as in
 * Kotlin.
 *
 * @param R the type that `Return` gives back inside the branches
 * @param T the type of the value of each branch
 */
public interface WhenScope<R, T> : ExpressionScope<R> {

    /**
     * Adds a branch that runs [body] when this condition holds and no branch before it ran.
     */
    @IgnorableReturnValue
    public operator fun BooleanReference.invoke(body: @BlockDsl BlockScope<R>.() -> T)
}
