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
package remex.adapter

import remex.annotation.Model

/**
 * Converts the values of a composite to a type that Remex transfers, a builtin or a [Model] of
 * plain data, and back. A service lists the mapper of each of its composites, in an object:
 *
 * ```kotlin
 * object ColorMapper : Mapper<Color, Int> {
 *
 *     override fun map(value: Color): Int = value.rgb
 *
 *     override fun unmap(transfer: Int): Color = Color(transfer)
 * }
 * ```
 *
 * Both sides use the mapper, so a composite crosses the wire as its transfer.
 *
 * @param T the type of the composite
 * @param Transfer the type that crosses the wire
 */
public interface Mapper<T, Transfer> {

    /**
     * Converts [value] to its transfer.
     */
    public fun map(value: T): Transfer

    /**
     * Converts [transfer] back to a value of the composite.
     */
    public fun unmap(transfer: Transfer): T
}
