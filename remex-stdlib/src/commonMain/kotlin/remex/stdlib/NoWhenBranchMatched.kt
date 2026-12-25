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
package remex.stdlib

// Kotlin's NoWhenBranchMatchedException, on the platforms where Kotlin gives it. Its common
// declaration is on its way out of the standard library, and Native and Wasm keep it internal.

/**
 * Whether the throwable is Kotlin's `NoWhenBranchMatchedException`. Never where Kotlin hides it.
 */
internal expect fun kotlin.Throwable.isNoWhenBranchMatched(): Boolean

/**
 * Creates Kotlin's `NoWhenBranchMatchedException`, or a `RuntimeException` where Kotlin hides it.
 */
internal expect fun noWhenBranchMatched(
    message: String?,
    cause: kotlin.Throwable?
): kotlin.RuntimeException
