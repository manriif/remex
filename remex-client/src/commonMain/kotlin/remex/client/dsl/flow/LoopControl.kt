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

/**
 * The control of a loop, which its body gets, like Kotlin's `break` and `continue`.
 *
 * Each loop gives its own, so an inner loop can leave the outer one through the control of the
 * outer loop, like a labeled `break` in Kotlin.
 *
 * ```kotlin
 * For(rows) { outer, row ->
 *     For(row) { _, cell ->
 *         If(cell Equals Literal(0)) { outer.Break() }
 *     }
 * }
 * ```
 *
 * A task that the body starts, like an `Async`, cannot use it, which the compiler plugin reports
 * as `LOOP_CONTROL_IN_TASK`.
 */
public interface LoopControl {

    /**
     * Leaves the loop at once, like Kotlin's `break`. The program goes on after the loop.
     */
    public fun Break(): Nothing

    /**
     * Ends the current turn at once, like Kotlin's `continue`. The loop goes on with its next
     * element, or tests its condition.
     */
    public fun Continue(): Nothing
}
