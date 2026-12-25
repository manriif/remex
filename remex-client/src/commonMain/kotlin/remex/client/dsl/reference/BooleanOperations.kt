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

package remex.client.dsl.reference

import remex.client.compiler.reference.impl
import remex.reference.BooleanReference

/**
 * The operations of conditions in programs, like the Boolean operators of Kotlin.
 *
 * A condition is a `BooleanReference`, which `If`, `While` and `When` test on the server. `And` and
 * `Or` skip their right side when the left one decides, like Kotlin's `&&` and `||`, so a guard
 * like `(index LessThan list.Size) And (list[index] Equals target)` never reads past the end.
 *
 * ```kotlin
 * If((stock GreaterThan Literal(0)) And !discontinued) {
 *     Echo("available")
 * }
 * ```
 */
public interface BooleanOperations {

    /**
     * Tells whether this condition and [other] both hold, like Kotlin's `&&`. [other] runs only
     * when this condition holds.
     */
    public infix fun BooleanReference.And(other: BooleanReference): BooleanReference =
        impl.And(other)

    /**
     * Tells whether this condition or [other] holds, like Kotlin's `||`. [other] runs only when
     * this condition does not hold.
     */
    public infix fun BooleanReference.Or(other: BooleanReference): BooleanReference = impl.Or(other)

    /**
     * Returns the opposite of this condition, like Kotlin's `!`.
     */
    public fun BooleanReference.Not(): BooleanReference = impl.Not()

    /**
     * Returns the opposite of this condition, as in `!condition`.
     */
    public operator fun BooleanReference.not(): BooleanReference = Not()
}

///////////////////////////////////////////////////////////////////////////
// Condition
///////////////////////////////////////////////////////////////////////////

/**
 * A condition of a program, the `BooleanReference` that `If`, `While` and `When` test.
 */
public typealias Condition = BooleanReference
