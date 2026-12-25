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
import remex.client.dsl.ExpressionScope
import remex.client.dsl.reference.Condition

/**
 * What every `When` with a subject takes among its branches, whatever its subject: a branch on a
 * condition alone, like Kotlin's `else if`.
 *
 * The scopes of the subjects extend it with their own branches, like `Is` for an enum. Each of
 * those also comes without a body, to take a guard, as [WhenBranch] tells.
 *
 * @param R the type that `Return` gives back inside the branches
 * @param T the type of the value of each branch
 */
public interface GuardedWhenScope<R, T> : ExpressionScope<R> {

    /**
     * Adds a branch that runs [body] when [condition] holds, whatever the subject, like Kotlin's
     * `else if`.
     *
     * The branch is tested in its place, so it runs only when no branch before it ran, and the
     * branches below it are tested when [condition] does not hold. [condition] runs only when the
     * program tests the branch, so the functions it calls do too.
     *
     * ```kotlin
     * When(animal) {
     *     Is(Animal.Dog) { dog -> Feed(dog.Name) }
     *     ElseIf(hungry) { Echo("still hungry") }
     * }.Else {
     *     Echo("not fed")
     * }
     * ```
     *
     * Such a branch never counts among those that cover every value of the subject.
     */
    public fun ElseIf(condition: Condition, body: @BlockDsl BlockScope<R>.() -> T)

    /**
     * Adds a branch like `ElseIf`, whose [condition] runs only when the program tests the branch.
     *
     * The compiler plugin passes the condition of every `ElseIf` this way, so the functions it
     * calls run only where Kotlin's `else if` would run them.
     */
    @RemexGeneratedApi
    public fun ElseIf(
        condition: BlockScope<R>.() -> Condition,
        body: @BlockDsl BlockScope<R>.() -> T
    )
}
