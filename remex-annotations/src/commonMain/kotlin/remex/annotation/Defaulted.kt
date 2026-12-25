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
package remex.annotation

/**
 * Marks a [Model] whose fields with a default value may be left out by a program that builds it,
 * like the defaulted parameters of a function. The server then computes the default.
 *
 * ```kotlin
 * @Model
 * @Defaulted
 * class Filter(val text: String, val limit: Int = 20)
 * ```
 *
 * In a program, a field that has a default is an optional reference, since it may be left out.
 * `Null` leaves it out, and `Optional(value)` sets it:
 *
 * ```kotlin
 * // The server reads a limit of 20
 * Latest(Filter(text, Null))
 *
 * Latest(Filter(text, Optional(Literal(5))))
 * ```
 *
 * A direct call builds the class as usual, like `client.latest(Filter("kotlin"))`.
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class Defaulted
