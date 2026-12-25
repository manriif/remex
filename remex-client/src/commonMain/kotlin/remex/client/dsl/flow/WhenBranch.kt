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
 * A branch of a `When` that waits for its guard, like `Level.High` before the `if` of Kotlin's
 * `Level.High if retries > 3 ->`.
 *
 * A branch written without a body creates it, like `Is(Level.High)`. [If] gives it its guard and
 * its body:
 *
 * ```kotlin
 * When(level) {
 *     Is(Level.High).If(retries GreaterThan Literal(3)) { Echo("giving up") }
 *     Is(Level.High) { Echo("retrying") }
 * }.Else {
 *     Echo("fine")
 * }
 * ```
 *
 * A guard may follow several conditions, as in `Is(Level.Low, Level.High).If(guard) { }`, which
 * Kotlin's `when` does not allow. The branch then runs when any of them matches and the guard
 * holds. A branch takes one `If`, and one left without it fails when the client builds the
 * program.
 *
 * @param R the type that `Return` gives back inside the body
 * @param T the type of the value of each branch
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface WhenBranch<R, T> {

    /**
     * Runs [body] when the condition of the branch matches and [guard] holds, like the `if` of a
     * Kotlin branch.
     *
     * [guard] runs only when the condition matched, so the functions it calls do too. When it does
     * not hold, the branches below are tested, as if this one did not match. So a branch with a
     * guard never counts among those that cover every value of the subject.
     */
    public fun If(guard: Condition, body: @BlockDsl BlockScope<R>.() -> T)

    /**
     * Gives the branch its guard and its body like `If`, with a [guard] that runs only when the
     * condition of the branch matched.
     *
     * The compiler plugin passes the guard of every branch this way, so the functions it calls run
     * only where Kotlin's guard would run them.
     */
    @RemexGeneratedApi
    public fun If(guard: BlockScope<R>.() -> Condition, body: @BlockDsl BlockScope<R>.() -> T)
}

/**
 * A branch on a case of a sealed value that waits for its guard, like `is Animal.Cat` before the
 * `if` of Kotlin's `is Animal.Cat if !animal.mouseHunter ->`.
 *
 * `Is(Animal.Cat)` written without a body creates it. [If] gives it its guard and its body, which
 * both get the value as that case:
 *
 * ```kotlin
 * When(animal) {
 *     Is(Animal.Dog) { dog -> Feed(dog.Name) }
 *     Is(Animal.Cat).If({ cat -> !cat.MouseHunter }) { cat -> Feed(cat.Name) }
 * }.Else {
 *     Echo("not fed")
 * }
 * ```
 *
 * A branch left without its `If` fails when the client builds the program.
 *
 * @param R the type that `Return` gives back inside the body
 * @param V the type of the value as the case, like the twin of `Animal.Cat`
 * @param T the type of the value of each branch
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface WhenCaseBranch<R, V, T> {

    /**
     * Runs [body] when the value is of the case and [guard] holds, like the `if` of a Kotlin
     * branch. Both get the value as that case, to read its fields.
     *
     * [guard] is an expression, which runs only when the value is of the case. When it does not
     * hold, the branches below are tested, as if this one did not match. So a branch with a guard
     * never counts among those that cover every case.
     */
    public fun If(
        guard: @BlockDsl ExpressionScope<R>.(value: V) -> Condition,
        body: @BlockDsl BlockScope<R>.(value: V) -> T
    )
}
