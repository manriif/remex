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

import remex.annotation.RemexGeneratedApi
import remex.client.dsl.Expression

/**
 * A `When` on a subject whose values are all known: an enum, a sealed model, a sealed hierarchy of
 * objects or a `Boolean`.
 *
 * Like Kotlin's `when` on such a subject, it gives its value without an `Else` once its branches
 * cover every value, so `by` holds it as it is:
 *
 * ```kotlin
 * val label by When(level) {
 *     Is(Level.Low, Level.Medium) { Literal("calm") }
 *     Is(Level.High) { Literal("alert") }
 * }
 * ```
 *
 * Like Kotlin's too, it must cover every value or take an `Else`, as a statement as well. The
 * compiler plugin reports the values that the branches leave out as `NON_EXHAUSTIVE_WHEN`. Where
 * it cannot tell them, like for branches that a Kotlin loop writes, the `When` fails when the
 * client builds the program.
 *
 * What counts is a branch that takes values of the subject and nothing else: `Is` on entries, on
 * a case or on objects, `In` on a sealed class, `Equals` on objects, on `true` and `false` or on
 * the entries of an enum that a composite maps, and `Is(Null)` for a subject that may be null. A
 * branch with a guard, an `ElseIf`, a branch on collections or ranges and `Equals` on a reference
 * never count.
 *
 * A `When` that covers every value fails with a `NoWhenBranchMatchedException` when its subject
 * still matches no branch, like Kotlin's. A call that returns a case which the client does not know
 * fails before the `When`. So only an enum or a hierarchy of objects that a composite maps gets
 * there, when the mapper of the server gives a value that stands for none of those that the client
 * knows.
 *
 * @param R the type that `Return` gives back inside the branches
 * @param T the type of the value of each branch
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ExhaustiveWhen<R, T> : Conditional<R, T>, Expression<T>
